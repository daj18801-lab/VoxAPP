package com.example.media

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Microphone Foreground Service that:
 * 1. Keeps active Private Message voice calls running uninterrupted when the app is minimized.
 * 2. Keeps Mutual Live Push-to-Talk walkie-talkie audio streaming alive in the background AND
 *    displays a draggable floating Push-to-Talk button overlay when the app is minimized
 *    (if `Settings.canDrawOverlays` is granted, with a notification Talk/Mute fallback otherwise).
 */
class PrivateCallForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var floatingRootView: View? = null
    private var floatingLayoutParams: WindowManager.LayoutParams? = null
    private var floatingButtonCircle: TextView? = null
    private var floatingPeerPill: TextView? = null
    private var closeConfirmOverlayView: View? = null
    private var overlayStateJob: Job? = null
    private var currentThreadId: String = ""
    private var currentPeerName: String = "Private Chat"
    private var overlayDismissedByUserForBackgroundCycle: Boolean = false
    private var screenOffReceiverRegistered: Boolean = false
    private var lastLockScreenLaunchMs: Long = 0L
    private var volumePttObserverJob: Job? = null
    private var volumePttReceiverRegistered: Boolean = false
    private var volumeSettingsObserver: ContentObserver? = null
    private val baselineVolumeByStream = mutableMapOf<Int, Int>()
    private val minBumpedOriginalVolumeByStream = mutableMapOf<Int, Int>()
    private val restoringUntilMsByStream = mutableMapOf<Int, Long>()
    private var volumePttReleaseJob: Job? = null
    private var volumeLockGuardJob: Job? = null
    private var postReleaseRestoreJob: Job? = null
    private var lastVolumeDownPulseMs: Long = 0L
    private var isBackgroundVolumeDownPttHeld: Boolean = false
    private var partialWakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var wakeLockRenewJob: Job? = null
    private val isPttModeFlow = MutableStateFlow(false)

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action != Intent.ACTION_SCREEN_OFF && action != Intent.ACTION_SCREEN_ON) return
            if (action == Intent.ACTION_SCREEN_OFF) {
                // User turned screen off again — re-arm lock screen PTT for this lock cycle
                LockScreenPttActivity.dismissedUntilNextScreenOff = false
            }
            if (!isPttMode) return
            if (!DirectMessageNotificationPrefs.isLockScreenPttEnabled(this@PrivateCallForegroundService)) return
            if (action == Intent.ACTION_SCREEN_ON) {
                if (LockScreenPttActivity.dismissedUntilNextScreenOff) return
                val km = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
                if (km != null && !km.isKeyguardLocked) return
            }
            if (LockScreenPttActivity.dismissedUntilNextScreenOff) return
            val now = SystemClock.elapsedRealtime()
            if (now - lastLockScreenLaunchMs < 1_500L) return
            lastLockScreenLaunchMs = now
            launchLockScreenPttActivity()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val threadId = intent?.getStringExtra(EXTRA_THREAD_ID).orEmpty().ifBlank { currentThreadId }
        val peerName = intent?.getStringExtra(EXTRA_PEER_NAME).orEmpty().ifBlank { currentPeerName }

        when (action) {
            ACTION_END_CALL -> {
                if (isPttMode) {
                    LivePttSessionManager.endPttSessionAndDisableInThread(
                        context = this,
                        threadId = threadId.ifBlank { null },
                        disconnectAllDmThreads = true,
                        notifyDmUsers = true
                    )
                } else if (threadId.isNotBlank()) {
                    _endCallEvents.tryEmit(threadId)
                }
                removeCloseConfirmOverlay()
                removeFloatingOverlay()
                stopBackgroundVolumePttObserver()
                unregisterScreenOffReceiver()
                releaseKeepAwakeLocks()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_PTT -> {
                LivePttSessionManager.handleNotificationTalkLive(
                    context = this,
                    threadId = threadId,
                    peerName = peerName
                )
                return START_STICKY
            }

            ACTION_HIDE_FLOATING_PTT -> {
                overlayDismissedByUserForBackgroundCycle = false
                removeCloseConfirmOverlay()
                removeFloatingOverlay()
                return START_STICKY
            }

            ACTION_REFRESH_WAKE_LOCK -> {
                syncKeepAwakeLocks()
                return START_STICKY
            }
        }

        val pttMode = intent?.getBooleanExtra(EXTRA_IS_PTT_MODE, false) == true
        val pttTransmitting = intent?.getBooleanExtra(EXTRA_PTT_TRANSMITTING, false) == true
        val showFloatingOverlay = intent?.getBooleanExtra(EXTRA_SHOW_FLOATING_OVERLAY, false) == true

        if (intent?.hasExtra(EXTRA_THREAD_ID) == true) {
            val explicitTid = intent.getStringExtra(EXTRA_THREAD_ID).orEmpty()
            if (explicitTid != currentThreadId) {
                overlayDismissedByUserForBackgroundCycle = false
                currentThreadId = explicitTid
            }
        } else if (threadId.isNotBlank() && threadId != currentThreadId) {
            overlayDismissedByUserForBackgroundCycle = false
            currentThreadId = threadId
        }
        if (intent?.hasExtra(EXTRA_PEER_NAME) == true) {
            currentPeerName = intent.getStringExtra(EXTRA_PEER_NAME).orEmpty().ifBlank { "VOX Lock Screen" }
        } else if (peerName.isNotBlank()) {
            currentPeerName = peerName
        }

        ensureCallChannel(this)

        val openIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            if (currentThreadId.isNotBlank()) {
                putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, currentThreadId)
            }
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endIntent = Intent(this, PrivateCallForegroundService::class.java).apply {
            this.action = ACTION_END_CALL
            putExtra(EXTRA_THREAD_ID, currentThreadId)
        }
        val endPendingIntent = PendingIntent.getService(
            this,
            NOTIFICATION_ID + 1,
            endIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val lockScreenEnabled = DirectMessageNotificationPrefs.isLockScreenPttEnabled(this)
        val effectiveChannelId = if (pttMode && lockScreenEnabled) LOCK_SCREEN_CHANNEL_ID else CHANNEL_ID

        val notificationBuilder = NotificationCompat.Builder(this, effectiveChannelId)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setColor(if (pttTransmitting) 0xFFFF4D6D.toInt() else 0xFF0088FF.toInt())
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(if (pttMode && lockScreenEnabled) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setContentIntent(openPendingIntent)

        if (pttMode) {
            val toggleIntent = Intent(this, PrivateCallForegroundService::class.java).apply {
                this.action = ACTION_TOGGLE_PTT
                putExtra(EXTRA_THREAD_ID, currentThreadId)
                putExtra(EXTRA_PEER_NAME, currentPeerName)
            }
            val togglePendingIntent = PendingIntent.getService(
                this,
                NOTIFICATION_ID + 2,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val lockScreenIntent = Intent(this, LockScreenPttActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                putExtra(LockScreenPttActivity.EXTRA_MANUAL_LAUNCH, true)
            }
            val lockScreenPendingIntent = PendingIntent.getActivity(
                this,
                NOTIFICATION_ID + 3,
                lockScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val isLockScreenStandbyOnly = currentThreadId.isBlank()
            val isVttStandby = isLockScreenStandbyOnly ||
                !LivePttSessionManager.activeThreadHasLiveListener.value ||
                LivePttSessionManager.activeThreadSenderSelfVttOn.value ||
                LivePttSessionManager.isPttVoiceToTextEnabled.value ||
                LivePttSessionManager.isPttSilentMode.value
            if (lockScreenEnabled) {
                notificationBuilder.setContentIntent(lockScreenPendingIntent)
            }
            notificationBuilder
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentTitle(
                    when {
                        isLockScreenStandbyOnly -> "VOX Lock Screen Active"
                        pttTransmitting && isVttStandby -> "PTT Voice-to-Text Listening · $currentPeerName"
                        pttTransmitting -> "LIVE PTT Transmitting · $currentPeerName"
                        isVttStandby -> "Lock-Screen PTT (Voice-to-Text) · $currentPeerName"
                        else -> "Live Push-to-Talk Ready · $currentPeerName"
                    }
                )
                .setContentText(
                    when {
                        isLockScreenStandbyOnly -> "Lock screen ready for quick Voice-to-Text on recent DMs"
                        pttTransmitting && isVttStandby -> "Transcribing Voice-to-Text — no live audio sent"
                        pttTransmitting -> "Streaming live audio — release button or tap Mute"
                        isVttStandby && lockScreenEnabled -> "Peer PTT off or VTT mode — tap to open Lock-Screen PTT"
                        lockScreenEnabled -> "Tap to open Lock-Screen PTT or hold floating button"
                        else -> "Hold floating button or tap Talk Live to stream live audio"
                    }
                )
            if (!isLockScreenStandbyOnly) {
                notificationBuilder.addAction(
                    0,
                    if (pttTransmitting) "Stop PTT" else "Talk Live",
                    togglePendingIntent
                )
            }
            if (lockScreenEnabled) {
                notificationBuilder.addAction(
                    0,
                    "Lock-Screen PTT",
                    lockScreenPendingIntent
                )
            }
            notificationBuilder.addAction(
                0,
                if (isLockScreenStandbyOnly) "Dismiss" else "End PTT",
                endPendingIntent
            )
        } else {
            notificationBuilder
                .setContentTitle("Private Voice Call · $currentPeerName")
                .setContentText("Microphone active in background — tap to return")
                .addAction(
                    0,
                    getString(R.string.action_end_call),
                    endPendingIntent
                )
        }

        try {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasMicPermission) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notificationBuilder.build(), serviceType)
            isRunning = true
            isPttMode = pttMode
            isPttModeFlow.value = pttMode
            activeThreadId = currentThreadId
        } catch (err: Exception) {
            Log.w(TAG, "Unable to enter microphone foreground service", err)
            stopSelf()
            return START_NOT_STICKY
        }

        syncKeepAwakeLocks()

        if (pttMode) {
            registerScreenOffReceiver()
            startBackgroundVolumePttObserver()
        } else {
            stopBackgroundVolumePttObserver()
            unregisterScreenOffReceiver()
        }

        if (pttMode && showFloatingOverlay) {
            if (!overlayDismissedByUserForBackgroundCycle) {
                showOrUpdateFloatingOverlay()
            }
        } else if (!showFloatingOverlay) {
            overlayDismissedByUserForBackgroundCycle = false
            removeFloatingOverlay()
        }

        return START_STICKY
    }

    private fun syncKeepAwakeLocks() {
        if (!DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(this)) {
            releaseKeepAwakeLocks()
            return
        }
        acquireOrRenewKeepAwakeLocks()
        if (wakeLockRenewJob?.isActive != true) {
            wakeLockRenewJob = serviceScope.launch {
                while (isActive) {
                    delay(WAKE_LOCK_RENEW_INTERVAL_MS)
                    if (!DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(this@PrivateCallForegroundService)) {
                        releaseKeepAwakeLocks()
                        break
                    }
                    acquireOrRenewKeepAwakeLocks()
                }
            }
        }
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireOrRenewKeepAwakeLocks() {
        runCatching {
            val pm = getSystemService(POWER_SERVICE) as? PowerManager
            if (pm != null) {
                val lock = partialWakeLock ?: pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "VOX:LivePttWakeLock"
                ).apply {
                    setReferenceCounted(false)
                    partialWakeLock = this
                }
                // Bounded 30-minute timeout renewed every 20 minutes while foreground service is active
                lock.acquire(WAKE_LOCK_TIMEOUT_MS)
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to acquire partial wake lock", err)
        }

        runCatching {
            val wm = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager
            if (wm != null) {
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                val lock = wifiLock ?: wm.createWifiLock(mode, "VOX:LivePttWifiLock").apply {
                    setReferenceCounted(false)
                    wifiLock = this
                }
                if (!lock.isHeld) {
                    lock.acquire()
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to acquire Wi-Fi lock", err)
        }
    }

    private fun releaseKeepAwakeLocks() {
        wakeLockRenewJob?.cancel()
        wakeLockRenewJob = null
        runCatching {
            partialWakeLock?.let { if (it.isHeld) it.release() }
        }
        partialWakeLock = null
        runCatching {
            wifiLock?.let { if (it.isHeld) it.release() }
        }
        wifiLock = null
    }

    private fun registerScreenOffReceiver() {
        if (screenOffReceiverRegistered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            ContextCompat.registerReceiver(
                this,
                screenOffReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenOffReceiverRegistered = true
        } catch (err: Exception) {
            Log.w(TAG, "Unable to register screen-off receiver for lock-screen PTT", err)
        }
    }

    private fun unregisterScreenOffReceiver() {
        if (!screenOffReceiverRegistered) return
        screenOffReceiverRegistered = false
        runCatching { unregisterReceiver(screenOffReceiver) }
    }

    private val volumeChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_VOLUME_CHANGED) return
            if (!isPttMode || !LivePttSessionManager.isAppInBackground.value) return
            if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this@PrivateCallForegroundService)) return

            val stream = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
            if (!isMonitoredStream(stream)) return

            val newVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
            val prevVol = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
            if (newVol < 0) return

            handleObservedStreamVolume(stream = stream, currentVol = newVol, prevVol = prevVol)
        }
    }

    private fun isMonitoredStream(stream: Int): Boolean {
        return stream == AudioManager.STREAM_VOICE_CALL ||
            stream == AudioManager.STREAM_MUSIC ||
            stream == STREAM_BLUETOOTH_SCO ||
            stream == AudioManager.STREAM_RING ||
            stream == AudioManager.STREAM_NOTIFICATION
    }

    private fun canSafelyAdjustStream(audioManager: AudioManager, stream: Int): Boolean {
        if (stream == AudioManager.STREAM_RING || stream == AudioManager.STREAM_NOTIFICATION) {
            return audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
        }
        return true
    }

    private fun handleObservedStreamVolume(
        stream: Int,
        currentVol: Int,
        prevVol: Int = -1
    ) {
        if (!isPttMode || !LivePttSessionManager.isAppInBackground.value) return
        if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)) return

        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        if (!canSafelyAdjustStream(audioManager, stream)) return

        val baseline = baselineVolumeByStream[stream]
            ?: prevVol.takeIf { it >= 0 }
            ?: currentVol
        if (!baselineVolumeByStream.containsKey(stream)) {
            baselineVolumeByStream[stream] = baseline
        }

        val nowMs = SystemClock.elapsedRealtime()
        val restoreGuardUntil = restoringUntilMsByStream[stream] ?: 0L
        if (nowMs <= restoreGuardUntil && currentVol == baseline) {
            return
        }

        when {
            currentVol < baseline -> {
                // Volume Down pressed while app is in background with PTT armed:
                // immediately lock & restore the phone's volume silently (flags = 0, no UI popup)
                // so the volume never drops, and trigger/hold Push-to-Talk.
                restoringUntilMsByStream[stream] = nowMs + 450L
                runCatching {
                    audioManager.setStreamVolume(stream, baseline, 0)
                }
                if (nowMs - lastVolumeDownPulseMs >= 30L || !isBackgroundVolumeDownPttHeld) {
                    lastVolumeDownPulseMs = nowMs
                    handleBackgroundVolumeDownPulse()
                }
            }

            currentVol > baseline && !isBackgroundVolumeDownPttHeld -> {
                // Allow Volume Up to work normally when not holding Volume Down PTT.
                baselineVolumeByStream[stream] = currentVol
                minBumpedOriginalVolumeByStream.remove(stream)
            }
        }
    }

    private fun scanMonitoredStreamsForVolumeChange() {
        if (!isPttMode || !LivePttSessionManager.isAppInBackground.value) return
        if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)) return
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        for (stream in MONITORED_VOLUME_STREAMS) {
            if (!canSafelyAdjustStream(audioManager, stream)) continue
            val currentVol = runCatching { audioManager.getStreamVolume(stream) }.getOrNull() ?: continue
            val baseline = baselineVolumeByStream[stream]
            if (baseline == null) {
                baselineVolumeByStream[stream] = currentVol
            } else if (currentVol != baseline) {
                handleObservedStreamVolume(stream = stream, currentVol = currentVol)
            }
        }
    }

    private fun restoreAllDroppedStreamsSilently(extendHoldIfDropped: Boolean = false): Boolean {
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return false
        val nowMs = SystemClock.elapsedRealtime()
        var droppedAny = false
        baselineVolumeByStream.forEach { (stream, baseline) ->
            if (!canSafelyAdjustStream(audioManager, stream)) return@forEach
            runCatching {
                val currentVol = audioManager.getStreamVolume(stream)
                if (currentVol < baseline) {
                    droppedAny = true
                    restoringUntilMsByStream[stream] = nowMs + 450L
                    audioManager.setStreamVolume(stream, baseline, 0)
                }
            }
        }
        if (droppedAny && extendHoldIfDropped && isBackgroundVolumeDownPttHeld) {
            lastVolumeDownPulseMs = nowMs
            handleBackgroundVolumeDownPulse()
        }
        return droppedAny
    }

    /**
     * Observes background/foreground transitions and Volume Down PTT preference while this
     * PTT foreground service is alive. When the app is minimized and Volume Down PTT is enabled,
     * listens for system volume changes via BOTH BroadcastReceiver and Settings.System ContentObserver
     * across voice call, media, Bluetooth SCO, and ring streams, immediately locks/restores any
     * Volume Down drop silently (without remote MediaSession/Cast which causes Android's TV icon
     * and without AccessibilityService), and triggers Push-to-Talk.
     */
    private fun startBackgroundVolumePttObserver() {
        if (volumePttObserverJob?.isActive == true) return
        volumePttObserverJob = serviceScope.launch {
            combine(
                LivePttSessionManager.isAppInBackground,
                LivePttSessionManager.isVolumeDownPttEnabled,
                LivePttSessionManager.activeThreadId,
                LivePttSessionManager.isLockScreenVolumeAdjustActive,
                isPttModeFlow
            ) { inBackground, volumeDownEnabled, threadId, volumeAdjustActive, pttActive ->
                inBackground && volumeDownEnabled && !threadId.isNullOrBlank() && !volumeAdjustActive && pttActive
            }.collect { shouldCaptureVolumeDown ->
                if (shouldCaptureVolumeDown) {
                    activateBackgroundVolumePttMonitor()
                } else {
                    deactivateBackgroundVolumePttMonitor()
                }
            }
        }
    }

    private fun stopBackgroundVolumePttObserver() {
        volumePttObserverJob?.cancel()
        volumePttObserverJob = null
        deactivateBackgroundVolumePttMonitor()
    }

    private fun activateBackgroundVolumePttMonitor() {
        if (volumePttReceiverRegistered) return
        try {
            val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
            baselineVolumeByStream.clear()
            minBumpedOriginalVolumeByStream.clear()
            restoringUntilMsByStream.clear()
            lastVolumeDownPulseMs = 0L

            if (audioManager != null) {
                val nowMs = SystemClock.elapsedRealtime()
                for (stream in MONITORED_VOLUME_STREAMS) {
                    if (!canSafelyAdjustStream(audioManager, stream)) continue
                    runCatching {
                        val currentVol = audioManager.getStreamVolume(stream)
                        val minVol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            audioManager.getStreamMinVolume(stream)
                        } else {
                            0
                        }
                        val maxVol = audioManager.getStreamMaxVolume(stream)
                        if (currentVol <= minVol && maxVol > minVol &&
                            stream != AudioManager.STREAM_RING &&
                            stream != AudioManager.STREAM_NOTIFICATION
                        ) {
                            // Nudge 1 step above floor only while background Volume Down PTT is armed
                            // so pressing Volume Down always produces a detectable drop; restored on stop.
                            val bumpedVol = minVol + 1
                            minBumpedOriginalVolumeByStream[stream] = currentVol
                            restoringUntilMsByStream[stream] = nowMs + 600L
                            audioManager.setStreamVolume(stream, bumpedVol, 0)
                            baselineVolumeByStream[stream] = bumpedVol
                        } else {
                            baselineVolumeByStream[stream] = currentVol
                        }
                    }
                }
            }

            val filter = IntentFilter(ACTION_VOLUME_CHANGED)
            ContextCompat.registerReceiver(
                this,
                volumeChangedReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            volumePttReceiverRegistered = true

            // Register a Settings.System ContentObserver as a reliable low-latency companion
            // for Android 13/14/15 OEMs that throttle or delay VOLUME_CHANGED_ACTION broadcasts.
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    scanMonitoredStreamsForVolumeChange()
                }
            }
            runCatching {
                contentResolver.registerContentObserver(
                    Settings.System.CONTENT_URI,
                    true,
                    observer
                )
                volumeSettingsObserver = observer
            }
        } catch (err: Exception) {
            Log.w(TAG, "Unable to activate background Volume Down PTT monitor", err)
        }
    }

    private fun startVolumeLockGuardLoop() {
        if (volumeLockGuardJob?.isActive == true) return
        volumeLockGuardJob = serviceScope.launch {
            while (isActive && isBackgroundVolumeDownPttHeld) {
                restoreAllDroppedStreamsSilently(extendHoldIfDropped = true)
                delay(10L)
            }
        }
    }

    private fun handleBackgroundVolumeDownPulse() {
        if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)) {
            releaseBackgroundVolumeDownPttIfHeld()
            return
        }
        postReleaseRestoreJob?.cancel()
        postReleaseRestoreJob = null
        val wasHeld = isBackgroundVolumeDownPttHeld
        if (!wasHeld) {
            val started = LivePttSessionManager.handleHardwarePttKey(this, pressed = true)
            if (!started) return
            isBackgroundVolumeDownPttHeld = true
            triggerShortHaptic()
            startVolumeLockGuardLoop()
        }
        // Reset hold-to-talk release watchdog:
        // Android's initial hardware key repeat delay is ~400-500ms, followed by ~50-150ms repeats
        // while the user holds Volume Down. Use a generous 850ms initial window and 380ms on repeats
        // so holding Volume Down streams continuously and releasing stops cleanly.
        val timeoutMs = if (wasHeld) 380L else 850L
        volumePttReleaseJob?.cancel()
        volumePttReleaseJob = serviceScope.launch {
            delay(timeoutMs)
            releaseBackgroundVolumeDownPttIfHeld()
        }
    }

    private fun releaseBackgroundVolumeDownPttIfHeld() {
        volumePttReleaseJob?.cancel()
        volumePttReleaseJob = null
        volumeLockGuardJob?.cancel()
        volumeLockGuardJob = null
        if (isBackgroundVolumeDownPttHeld) {
            isBackgroundVolumeDownPttHeld = false
            LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
            // Ensure phone volume is locked back at the exact baseline immediately and across
            // any trailing key-repeat ticks that settle right after releasing Volume Down.
            restoreAllDroppedStreamsSilently(extendHoldIfDropped = false)
            postReleaseRestoreJob?.cancel()
            postReleaseRestoreJob = serviceScope.launch {
                for (stepDelay in longArrayOf(40L, 80L, 120L, 160L)) {
                    delay(stepDelay)
                    if (isBackgroundVolumeDownPttHeld) break
                    restoreAllDroppedStreamsSilently(extendHoldIfDropped = false)
                }
            }
        }
    }

    private fun deactivateBackgroundVolumePttMonitor() {
        releaseBackgroundVolumeDownPttIfHeld()
        postReleaseRestoreJob?.cancel()
        postReleaseRestoreJob = null
        volumeSettingsObserver?.let { observer ->
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
        volumeSettingsObserver = null
        if (volumePttReceiverRegistered) {
            volumePttReceiverRegistered = false
            runCatching { unregisterReceiver(volumeChangedReceiver) }
        }
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        if (audioManager != null) {
            restoreAllDroppedStreamsSilently()
            if (minBumpedOriginalVolumeByStream.isNotEmpty()) {
                minBumpedOriginalVolumeByStream.forEach { (stream, originalVol) ->
                    runCatching {
                        if (audioManager.getStreamVolume(stream) == originalVol + 1) {
                            audioManager.setStreamVolume(stream, originalVol, 0)
                        }
                    }
                }
            }
        }
        minBumpedOriginalVolumeByStream.clear()
        baselineVolumeByStream.clear()
        restoringUntilMsByStream.clear()
    }

    private fun launchLockScreenPttActivity() {
        try {
            val intent = Intent(this, LockScreenPttActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                    .toBundle()
                val pi = PendingIntent.getActivity(
                    this,
                    NOTIFICATION_ID + 4,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching { pi.send(this, 0, null, null, null, null, options) }
                    .onFailure { startActivity(intent) }
            } else {
                startActivity(intent)
            }
        } catch (err: Exception) {
            Log.w(TAG, "Unable to launch LockScreenPttActivity on screen lock", err)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOrUpdateFloatingOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            return
        }
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as? WindowManager).also {
            windowManager = it
        } ?: return

        if (floatingRootView != null) {
            floatingPeerPill?.text = currentPeerName.take(14)
            return
        }

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        val circleSize = dp(68)
        val circleView = TextView(this).apply {
            text = "PTT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            elevation = dp(8).toFloat()
            contentDescription = "Hold to stream live push to talk audio to $currentPeerName"
            background = createCircleBackground(COLOR_STANDBY_EMERALD, COLOR_WHITE_BORDER)
        }
        val circleParams = LinearLayout.LayoutParams(circleSize, circleSize)
        root.addView(circleView, circleParams)

        // Compact companion bar: peer name (tap to open chat) + tiny close X
        val pillRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(3), dp(6), dp(3))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(0xDD111827.toInt())
                setStroke(dp(1), 0x44FFFFFF)
            }
        }

        val peerLabel = TextView(this).apply {
            text = currentPeerName.take(14)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(6), 0)
            setOnClickListener {
                val openIntent = Intent(this@PrivateCallForegroundService, MainActivity::class.java).apply {
                    this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    if (currentThreadId.isNotBlank()) {
                        putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, currentThreadId)
                    }
                }
                startActivity(openIntent)
            }
        }
        val closeLabel = TextView(this).apply {
            text = "✕"
            setTextColor(0xFFD1D5DB.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), 0, dp(2), 0)
            contentDescription = "Close floating push to talk button"
            setOnClickListener {
                LivePttSessionManager.setTransmitting(this@PrivateCallForegroundService, false)
                if (!LivePttSessionManager.isAppInBackground.value) {
                    LivePttSessionManager.requestFloatingPttClosePrompt(currentThreadId, currentPeerName)
                } else {
                    showCloseConfirmOverlay()
                }
            }
        }
        pillRow.addView(peerLabel)
        pillRow.addView(closeLabel)

        val pillParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(4)
        }
        root.addView(pillRow, pillParams)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(12)
            y = dp(180)
        }

        val dragThresholdPx = dp(16)
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        var startedTxOnDown = false

        circleView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    startedTxOnDown = true
                    triggerShortHaptic()
                    LivePttSessionManager.setTransmitting(this@PrivateCallForegroundService, true)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (initialTouchX - event.rawX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (!isDragging && (abs(dx) > dragThresholdPx || abs(dy) > dragThresholdPx)) {
                        isDragging = true
                        if (startedTxOnDown) {
                            startedTxOnDown = false
                            LivePttSessionManager.setTransmitting(this@PrivateCallForegroundService, false)
                        }
                    }
                    if (isDragging) {
                        params.x = (initialX + dx).coerceAtLeast(0)
                        params.y = (initialY + dy).coerceAtLeast(dp(32))
                        runCatching { wm.updateViewLayout(root, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (startedTxOnDown) {
                        startedTxOnDown = false
                        LivePttSessionManager.setTransmitting(this@PrivateCallForegroundService, false)
                    }
                    isDragging = false
                    true
                }

                else -> false
            }
        }

        try {
            wm.addView(root, params)
            floatingRootView = root
            floatingLayoutParams = params
            floatingButtonCircle = circleView
            floatingPeerPill = peerLabel
            startObservingOverlayVisualState()
        } catch (err: Exception) {
            Log.w(TAG, "Unable to attach floating PTT button overlay", err)
        }
    }

    private fun startObservingOverlayVisualState() {
        overlayStateJob?.cancel()
        overlayStateJob = serviceScope.launch {
            combine(
                LivePttSessionManager.isTransmitting,
                LivePttSessionManager.remoteSpeakingName,
                LivePttSessionManager.isConnected,
                LivePttSessionManager.activePttTheme
            ) { transmitting, remoteSpeaker, connected, pttTheme ->
                OverlayVisualState(transmitting, remoteSpeaker, connected, pttTheme)
            }.collect { (transmitting, remoteSpeaker, connected, pttTheme) ->
                val circle = floatingButtonCircle ?: return@collect
                val standbyColor = runCatching { Color.parseColor(pttTheme.standbyColorHex) }
                    .getOrDefault(COLOR_STANDBY_EMERALD)
                val liveColor = runCatching { Color.parseColor(pttTheme.liveColorHex) }
                    .getOrDefault(COLOR_LIVE_CORAL)
                val glowStroke = if (pttTheme.hasPulseRing) {
                    runCatching { Color.parseColor(pttTheme.ringGlowHex) }.getOrDefault(COLOR_WHITE_BORDER)
                } else {
                    COLOR_WHITE_BORDER
                }
                when {
                    transmitting -> {
                        circle.text = "LIVE"
                        circle.background = createCircleBackground(liveColor, glowStroke)
                    }
                    !remoteSpeaker.isNullOrBlank() -> {
                        circle.text = "HEAR"
                        circle.background = createCircleBackground(COLOR_INCOMING_BLUE, glowStroke)
                    }
                    connected -> {
                        circle.text = "PTT"
                        circle.background = createCircleBackground(standbyColor, glowStroke)
                    }
                    else -> {
                        circle.text = "..."
                        circle.background = createCircleBackground(COLOR_CONNECTING_SLATE, glowStroke)
                    }
                }
            }
        }
    }

    private data class OverlayVisualState(
        val transmitting: Boolean,
        val remoteSpeaker: String?,
        val connected: Boolean,
        val pttTheme: com.example.data.PttThemeStyle
    )

    private fun createCircleBackground(fillColor: Int, strokeColor: Int): GradientDrawable {
        val strokePx = (2.5f * resources.displayMetrics.density).toInt().coerceAtLeast(2)
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fillColor)
            setStroke(strokePx, strokeColor)
        }
    }

    private fun triggerShortHaptic() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(32L)
            }
        } catch (_: Exception) {
            // Ignored
        }
    }

    private fun showCloseConfirmOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            LivePttSessionManager.requestFloatingPttClosePrompt(currentThreadId, currentPeerName)
            return
        }
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as? WindowManager).also {
            windowManager = it
        } ?: return

        removeCloseConfirmOverlay()

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(18).toFloat()
                setColor(0xF5111827.toInt())
                setStroke(dp(1), 0x55FFFFFF)
            }
            elevation = dp(14).toFloat()
        }

        val titleView = TextView(this).apply {
            text = "Close PTT Stream?"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val messageView = TextView(this).apply {
            text = "Do you want to end the Push-to-Talk stream with $currentPeerName, or keep it open with a circle PTT button inside the Private DM?"
            setTextColor(0xFFD1D5DB.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(8), 0, dp(14))
        }

        val buttonsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }

        val keepBtn = TextView(this).apply {
            text = "No, Keep Open"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(COLOR_INCOMING_BLUE)
            }
            setOnClickListener {
                removeCloseConfirmOverlay()
                LivePttSessionManager.dockFloatingPttToDm(this@PrivateCallForegroundService, currentThreadId)
            }
        }

        val endBtn = TextView(this).apply {
            text = "Yes, End PTT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(COLOR_LIVE_CORAL)
            }
            setOnClickListener {
                removeCloseConfirmOverlay()
                LivePttSessionManager.endPttSessionAndDisableInThread(
                    context = this@PrivateCallForegroundService,
                    threadId = currentThreadId,
                    disconnectAllDmThreads = true,
                    notifyDmUsers = true
                )
            }
        }

        val cancelBtn = TextView(this).apply {
            text = "Cancel"
            setTextColor(0xFF9CA3AF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(4))
            setOnClickListener {
                removeCloseConfirmOverlay()
            }
        }

        val keepParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = dp(8) }
        val endParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        buttonsRow.addView(keepBtn, keepParams)
        buttonsRow.addView(endBtn, endParams)

        card.addView(titleView)
        card.addView(messageView)
        card.addView(buttonsRow)
        card.addView(
            cancelBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        )

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val cardWidthPx = (resources.displayMetrics.widthPixels - dp(40)).coerceAtMost(dp(330))
        val params = WindowManager.LayoutParams(
            cardWidthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_DIM_BEHIND,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            dimAmount = 0.45f
        }

        try {
            wm.addView(card, params)
            closeConfirmOverlayView = card
        } catch (err: Exception) {
            Log.w(TAG, "Unable to show floating PTT close confirm overlay", err)
            LivePttSessionManager.requestFloatingPttClosePrompt(currentThreadId, currentPeerName)
        }
    }

    private fun removeCloseConfirmOverlay() {
        val view = closeConfirmOverlayView
        closeConfirmOverlayView = null
        if (view != null) {
            runCatching { windowManager?.removeView(view) }
        }
    }

    private fun removeFloatingOverlay() {
        overlayStateJob?.cancel()
        overlayStateJob = null
        val root = floatingRootView
        floatingRootView = null
        floatingButtonCircle = null
        floatingPeerPill = null
        floatingLayoutParams = null
        if (root != null) {
            runCatching { windowManager?.removeView(root) }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        AppConnectionShutdownManager.disconnectAllOnAppClose(
            context = applicationContext,
            reason = "fg_service_task_removed",
            waitForCloudCleanup = true
        )
        removeCloseConfirmOverlay()
        removeFloatingOverlay()
        stopBackgroundVolumePttObserver()
        unregisterScreenOffReceiver()
        releaseKeepAwakeLocks()
        stopForegroundCompat()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopBackgroundVolumePttObserver()
        unregisterScreenOffReceiver()
        releaseKeepAwakeLocks()
        removeCloseConfirmOverlay()
        removeFloatingOverlay()
        serviceScope.cancel()
        isRunning = false
        isPttMode = false
        isPttModeFlow.value = false
        activeThreadId = null
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
            // Ignored
        }
        isRunning = false
        isPttMode = false
        isPttModeFlow.value = false
        activeThreadId = null
    }

    companion object {
        private const val TAG = "PrivateCallFgService"
        private const val CHANNEL_ID = "voxstage_private_call"
        private const val LOCK_SCREEN_CHANNEL_ID = "voxstage_lock_screen_ptt_v2"
        private const val NOTIFICATION_ID = 49_201
        private const val WAKE_LOCK_TIMEOUT_MS = 30L * 60L * 1000L // 30 minutes
        private const val WAKE_LOCK_RENEW_INTERVAL_MS = 20L * 60L * 1000L // 20 minutes
        private const val ACTION_START_CALL = "com.example.media.ACTION_START_PRIVATE_CALL"
        private const val ACTION_START_PTT = "com.example.media.ACTION_START_LIVE_PTT"
        private const val ACTION_TOGGLE_PTT = "com.example.media.ACTION_TOGGLE_LIVE_PTT"
        private const val ACTION_HIDE_FLOATING_PTT = "com.example.media.ACTION_HIDE_FLOATING_PTT"
        private const val ACTION_REFRESH_WAKE_LOCK = "com.example.media.ACTION_REFRESH_WAKE_LOCK"
        private const val ACTION_END_CALL = "com.example.media.ACTION_END_PRIVATE_CALL"
        private const val EXTRA_THREAD_ID = "extra_call_thread_id"
        private const val EXTRA_PEER_NAME = "extra_call_peer_name"
        private const val EXTRA_IS_PTT_MODE = "extra_is_ptt_mode"
        private const val EXTRA_PTT_TRANSMITTING = "extra_ptt_transmitting"
        private const val EXTRA_SHOW_FLOATING_OVERLAY = "extra_show_floating_overlay"
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        private const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"
        private const val STREAM_BLUETOOTH_SCO = 6
        private val MONITORED_VOLUME_STREAMS = intArrayOf(
            AudioManager.STREAM_VOICE_CALL,
            AudioManager.STREAM_MUSIC,
            STREAM_BLUETOOTH_SCO,
            AudioManager.STREAM_RING,
            AudioManager.STREAM_NOTIFICATION
        )

        private const val COLOR_STANDBY_EMERALD = 0xFF10B981.toInt()
        private const val COLOR_LIVE_CORAL = 0xFFFF4D6D.toInt()
        private const val COLOR_INCOMING_BLUE = 0xFF0088FF.toInt()
        private const val COLOR_CONNECTING_SLATE = 0xFF475569.toInt()
        private const val COLOR_WHITE_BORDER = 0xCCFFFFFF.toInt()

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        var isPttMode: Boolean = false
            private set

        @Volatile
        var activeThreadId: String? = null
            private set

        private val _endCallEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
        val endCallEvents: SharedFlow<String> = _endCallEvents.asSharedFlow()

        fun ensureCallChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notif_channel_call_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = context.getString(R.string.notif_channel_call_desc)
                        setShowBadge(false)
                    }
                    manager.createNotificationChannel(channel)
                }
                if (manager.getNotificationChannel(LOCK_SCREEN_CHANNEL_ID) == null) {
                    val lockChannel = NotificationChannel(
                        LOCK_SCREEN_CHANNEL_ID,
                        "Lock-Screen Push-to-Talk",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Shows quick Push-to-Talk controls on your lock screen."
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        setSound(null, null)
                        enableVibration(false)
                        setShowBadge(false)
                    }
                    manager.createNotificationChannel(lockChannel)
                }
            }
        }

        fun start(context: Context, threadId: String, peerName: String) {
            try {
                val appContext = context.applicationContext
                ensureCallChannel(appContext)
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_START_CALL
                    putExtra(EXTRA_THREAD_ID, threadId)
                    putExtra(EXTRA_PEER_NAME, peerName)
                    putExtra(EXTRA_IS_PTT_MODE, false)
                    putExtra(EXTRA_SHOW_FLOATING_OVERLAY, false)
                }
                ContextCompat.startForegroundService(appContext, intent)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to start PrivateCallForegroundService", err)
            }
        }

        fun startPtt(
            context: Context,
            threadId: String,
            peerName: String,
            isTransmitting: Boolean,
            showFloatingOverlay: Boolean
        ) {
            try {
                val appContext = context.applicationContext
                ensureCallChannel(appContext)
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_START_PTT
                    putExtra(EXTRA_THREAD_ID, threadId)
                    putExtra(EXTRA_PEER_NAME, peerName)
                    putExtra(EXTRA_IS_PTT_MODE, true)
                    putExtra(EXTRA_PTT_TRANSMITTING, isTransmitting)
                    putExtra(EXTRA_SHOW_FLOATING_OVERLAY, showFloatingOverlay)
                }
                ContextCompat.startForegroundService(appContext, intent)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to start Live PTT foreground service", err)
            }
        }

        fun hideFloatingPttOverlay(context: Context) {
            if (!isRunning) return
            try {
                val appContext = context.applicationContext
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_HIDE_FLOATING_PTT
                }
                appContext.startService(intent)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to hide floating PTT overlay", err)
            }
        }

        fun refreshWakeLock(context: Context) {
            if (!isRunning) return
            try {
                val appContext = context.applicationContext
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_REFRESH_WAKE_LOCK
                }
                appContext.startService(intent)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to refresh keep-awake lock", err)
            }
        }

        fun stop(context: Context) {
            try {
                val appContext = context.applicationContext
                appContext.stopService(Intent(appContext, PrivateCallForegroundService::class.java))
            } catch (err: Exception) {
                Log.w(TAG, "Failed to stop PrivateCallForegroundService", err)
            }
            isRunning = false
            isPttMode = false
            activeThreadId = null
        }
    }
}
