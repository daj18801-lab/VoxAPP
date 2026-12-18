package com.example.media

import android.Manifest
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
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
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.net.wifi.WifiManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.media.VolumeProviderCompat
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
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.MainActivity
import com.example.R
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.VoxStageNotificationState
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppLayoutPreferences
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.AppThemePreferences
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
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
import kotlinx.coroutines.flow.distinctUntilChanged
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

    private val serviceExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unhandled PrivateCallForegroundService coroutine error: ${throwable.message}", throwable)
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + serviceExceptionHandler)
    private var windowManager: WindowManager? = null
    private var floatingRootView: View? = null
    private var floatingLayoutParams: WindowManager.LayoutParams? = null
    private var floatingButtonCircle: TextView? = null
    private var floatingPulseRingView: View? = null
    private var floatingPulseAnimator: AnimatorSet? = null
    private var floatingSnapAnimator: ValueAnimator? = null
    private var floatingPeerPill: TextView? = null
    private var closeConfirmOverlayView: View? = null
    private var overlayStateJob: Job? = null
    private var overlayPolicyJob: Job? = null
    private var unlockOverlaySyncJob: Job? = null
    private var bannerRootView: View? = null
    private var bannerLayoutParams: WindowManager.LayoutParams? = null
    private var bannerCardFrame: FrameLayout? = null
    private var bannerRowView: LinearLayout? = null
    private var bannerTopAccentBar: View? = null
    private var bannerLeftAccentRail: View? = null
    private var bannerRightAccentRail: View? = null
    private var bannerCardBorderBg: GradientDrawable? = null
    private var bannerCurrentCornerPx: Float = 0f
    private var bannerLeadIcon: ImageView? = null
    private var bannerLeadBadgeBg: GradientDrawable? = null
    private var bannerLeadStatusDotBg: GradientDrawable? = null
    private var bannerTitleView: TextView? = null
    private var bannerLiveBadge: TextView? = null
    private var bannerMultiPttBadge: TextView? = null
    private var bannerSubtitleView: TextView? = null
    private var bannerOpenPttBtn: TextView? = null
    private var bannerAddUserBtn: ImageView? = null
    private var bannerVolumeBtn: TextView? = null
    private var bannerVolumePanel: LinearLayout? = null
    private var bannerVolumePanelBg: GradientDrawable? = null
    private var bannerVolumeTitleView: TextView? = null
    private var bannerVolumeCloseBtn: TextView? = null
    private var isBannerVolumePanelOpen: Boolean = false
    private var bannerSpeakerBtn: ImageView? = null
    private var bannerMuteBtn: ImageView? = null
    private var bannerCardBg: GradientDrawable? = null
    private var bannerStateJob: Job? = null
    private var bannerSavedX: Int? = null
    private var bannerSavedY: Int? = null
    private var bannerHoldRunnable: Runnable? = null
    private var isBannerHoldingTx: Boolean = false
    private var voiceBannerRootView: View? = null
    private var voiceBannerLayoutParams: WindowManager.LayoutParams? = null
    private var voiceBannerCardFrame: FrameLayout? = null
    private var voiceBannerRowView: LinearLayout? = null
    private var voiceBannerTopAccentBar: View? = null
    private var voiceBannerLeftAccentRail: View? = null
    private var voiceBannerRightAccentRail: View? = null
    private var voiceBannerCardBorderBg: GradientDrawable? = null
    private var voiceBannerCurrentCornerPx: Float = 0f
    private var voiceBannerLeadIcon: ImageView? = null
    private var voiceBannerLeadBadgeBg: GradientDrawable? = null
    private var voiceBannerLeadStatusDotBg: GradientDrawable? = null
    private var voiceBannerTitleView: TextView? = null
    private var voiceBannerTimerView: TextView? = null
    private var voiceBannerSubtitleView: TextView? = null
    private var voiceBannerSpeakerMuteBtn: ImageView? = null
    private var voiceBannerCardBg: GradientDrawable? = null
    private var voiceBannerStateJob: Job? = null
    private var voiceBannerTimerJob: Job? = null
    private var voiceBannerSavedX: Int? = null
    private var voiceBannerSavedY: Int? = null
    private var imeProbeView: View? = null
    private var imeProbeGlobalLayoutListener: ViewTreeObserver.OnGlobalLayoutListener? = null
    private val isSystemKeyboardOpenFlow = MutableStateFlow(false)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isDeviceLockedOrOffFlow = MutableStateFlow(false)
    private val isScreenOffFlow = MutableStateFlow(false)
    @Volatile
    private var screenOffByBroadcast: Boolean = false
    private var currentThreadId: String = ""
    private var currentPeerName: String = "Private Chat"
    private var overlayDismissedByUserForBackgroundCycle: Boolean = false
    private var screenOffReceiverRegistered: Boolean = false
    private var lastLockScreenLaunchMs: Long = 0L
    private var volumePttObserverJob: Job? = null
    private var volumePttReceiverRegistered: Boolean = false
    private var isForegroundBluetoothVolumeFallback: Boolean = false
    private val foregroundBtMonitoredStreams = intArrayOf(
        STREAM_BLUETOOTH_SCO,
        AudioManager.STREAM_VOICE_CALL,
        AudioManager.STREAM_MUSIC
    )
    private var volumeSettingsObserver: ContentObserver? = null
    private val baselineVolumeByStream = mutableMapOf<Int, Int>()
    private val minBumpedOriginalVolumeByStream = mutableMapOf<Int, Int>()
    private val restoringUntilMsByStream = mutableMapOf<Int, Long>()
    private var volumePttReleaseJob: Job? = null
    private var volumeLockGuardJob: Job? = null
    private var volumeStandbyWatchJob: Job? = null
    private var volumeSessionReassertJob: Job? = null
    private var volumeBaselineRefreshJob: Job? = null
    private var postReleaseRestoreJob: Job? = null
    private var lastVolumeDownPulseMs: Long = 0L
    private var observerFirstVolumeDownPulseMs: Long = 0L
    private var observerVolumeDownPulseCount: Int = 0
    private var isBackgroundVolumeDownPttHeld: Boolean = false
    private var backgroundVolumeMediaSession: MediaSessionCompat? = null
    private var bgVolumeAudioFocusRequest: AudioFocusRequest? = null
    private var bgVolumeAudioFocusLegacyListener: AudioManager.OnAudioFocusChangeListener? = null
    private var volumeSessionKeepAliveJob: Job? = null
    private var backgroundVolumeModeJob: Job? = null
    private var volumeModeGuardJob: Job? = null
    private val isBackgroundVolumeDownHeldFlow = MutableStateFlow(false)
    private var initialMonitorRingerMode: Int = AudioManager.RINGER_MODE_NORMAL
    private var modeChangedListener: Any? = null
    private var partialWakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var wakeLockRenewJob: Job? = null
    private val isPttModeFlow = MutableStateFlow(false)
    private val currentThreadIdFlow = MutableStateFlow("")

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            runCatching {
                val action = intent?.action ?: return
                if (action == Intent.ACTION_SCREEN_OFF) {
                    screenOffByBroadcast = true
                    isScreenOffFlow.value = true
                    isDeviceLockedOrOffFlow.value = true
                    LivePttSessionManager.isDeviceScreenOff = true
                    LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
                    unlockOverlaySyncJob?.cancel()
                    unlockOverlaySyncJob = null
                } else if (action == Intent.ACTION_SCREEN_ON || action == Intent.ACTION_USER_PRESENT) {
                    screenOffByBroadcast = false
                    val screenOffNow = computeIsScreenOff()
                    isScreenOffFlow.value = screenOffNow
                    LivePttSessionManager.isDeviceScreenOff = screenOffNow
                }
                val lockedNow = if (action == Intent.ACTION_SCREEN_OFF) {
                    true
                } else {
                    computeIsDeviceLockedOrScreenOff()
                }
                isDeviceLockedOrOffFlow.value = lockedNow
                if (!lockedNow && !LivePttSessionManager.isLockScreenOpen.value) {
                    LivePttSessionManager.syncBackgroundStateIfUnlockedAndNotForeground()
                }
                syncOverlaysNow()
                if (action == Intent.ACTION_SCREEN_OFF && isPttMode) {
                    ensureBackgroundVolumePttArmedForFloatingWindow()
                }
                if (action == Intent.ACTION_SCREEN_ON || action == Intent.ACTION_USER_PRESENT) {
                    scheduleUnlockOverlaySettleChecks()
                    if (isBackgroundOrScreenOffVolumeAllowedNow() &&
                        volumePttReceiverRegistered &&
                        !isForegroundBluetoothVolumeFallback
                    ) {
                        reassertBackgroundVolumeMediaSession(forcePromote = true)
                    }
                }
                if (action != Intent.ACTION_SCREEN_OFF && action != Intent.ACTION_SCREEN_ON) return
                if (!isPttMode) {
                    if (action == Intent.ACTION_SCREEN_OFF) {
                        com.example.notifications.VolVttIncomingBannerOverlayManager.dismiss()
                        LockScreenPttActivity.dismissedUntilNextScreenOff = false
                    }
                    return
                }
                LivePttSessionManager.tryLaunchLockScreenOnScreenEvent(
                    this@PrivateCallForegroundService,
                    action
                )
            }.onFailure { err ->
                Log.w(TAG, "Ignored error in screenOffReceiver", err)
            }
        }
    }

    /**
     * Android's KeyguardManager.isKeyguardLocked and LockScreenPttActivity.onPause() can lag
     * 100–900ms behind ACTION_USER_PRESENT / ACTION_SCREEN_ON during the unlock animation.
     * Re-evaluate overlay visibility across that short window so the Live Transmitting banner
     * always appears on the main phone screen immediately after unlocking without needing a
     * Volume Down press to wake it up.
     */
    private fun scheduleUnlockOverlaySettleChecks() {
        unlockOverlaySyncJob?.cancel()
        unlockOverlaySyncJob = serviceScope.launch {
            val checkDelaysMs = longArrayOf(120L, 280L, 450L, 650L, 900L)
            for (waitMs in checkDelaysMs) {
                delay(waitMs)
                if (!isRunning) return@launch
                val lockedNow = computeIsDeviceLockedOrScreenOff()
                isDeviceLockedOrOffFlow.value = lockedNow
                if (!lockedNow && !LivePttSessionManager.isLockScreenOpen.value) {
                    LivePttSessionManager.syncBackgroundStateIfUnlockedAndNotForeground()
                }
                syncOverlaysNow()
                val bannerAttached = bannerRootView?.isAttachedToWindow == true
                val floatingReady = overlayDismissedByUserForBackgroundCycle ||
                    LivePttSessionManager.isListenOnlyMode.value ||
                    floatingRootView?.isAttachedToWindow == true
                val hasActivePtt = isPttModeFlow.value &&
                    (LivePttSessionManager.activeThreadId.value?.isNotBlank() == true || currentThreadId.isNotBlank()) &&
                    (LivePttSessionManager.isConnected.value ||
                        LivePttSessionManager.isConnecting.value ||
                        LivePttSessionManager.isReconnectingAudio.value)
                if (!lockedNow &&
                    !LivePttSessionManager.isLockScreenOpen.value &&
                    (!hasActivePtt || !LivePttSessionManager.isAppInBackground.value || (bannerAttached && floatingReady))
                ) {
                    break
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            // Never restart a microphone FGS from the background with a null intent
            cleanupAndStopForTimeoutOrReset()
            return START_NOT_STICKY
        }

        val action = intent.action
        val threadId = intent.getStringExtra(EXTRA_THREAD_ID).orEmpty().ifBlank { currentThreadId }
        val peerName = intent.getStringExtra(EXTRA_PEER_NAME).orEmpty().ifBlank { currentPeerName }

        when (action) {
            ACTION_END_CALL -> {
                runCatching {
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
                }.onFailure { err ->
                    Log.w(TAG, "Non-fatal error while ending call/PTT from notification action", err)
                }
                cleanupAndStopForTimeoutOrReset()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE_PTT -> {
                runCatching {
                    LivePttSessionManager.handleNotificationTalkLive(
                        context = this,
                        threadId = threadId,
                        peerName = peerName
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Non-fatal error handling notification PTT toggle", err)
                }
                return START_NOT_STICKY
            }

            ACTION_WIDGET_PTT_TAP -> {
                val widgetId = intent.getIntExtra(
                    EXTRA_APPWIDGET_ID,
                    android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID
                )
                val hasMicPermission = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasMicPermission) {
                    Log.w(TAG, "Widget PTT tap missing RECORD_AUDIO; launching VOX cleanly")
                    com.example.widget.VoxPttWidgetActionHandler.launchVoxForMicPermission(this, threadId)
                    if (!isRunning) {
                        runCatching { stopSelf() }
                    }
                    return START_NOT_STICKY
                }
                if (!isRunning) {
                    ensureCallChannel(this)
                    val openIntent = Intent(this, MainActivity::class.java).apply {
                        this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        if (threadId.isNotBlank()) {
                            putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, threadId)
                        }
                    }
                    val openPi = PendingIntent.getActivity(
                        this,
                        NOTIFICATION_ID + 10,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val widgetNotif = NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_stat_message)
                        .setColor(0xFF0088FF.toInt())
                        .setOngoing(true)
                        .setSilent(true)
                        .setCategory(NotificationCompat.CATEGORY_CALL)
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setContentTitle("VOX PTT Widget · ${peerName.ifBlank { "Active" }}")
                        .setContentText("Microphone active for VOX home-screen capsule")
                        .setContentIntent(openPi)
                        .build()
                    val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    } else {
                        0
                    }
                    runCatching {
                        ServiceCompat.startForeground(this, NOTIFICATION_ID, widgetNotif, serviceType)
                        isRunning = true
                    }.onFailure { err ->
                        Log.w(TAG, "Failed promoting widget microphone foreground service", err)
                        runCatching { stopSelf() }
                        return START_NOT_STICKY
                    }
                }
                com.example.widget.VoxPttWidgetActionHandler.handleWidgetTap(
                    context = this,
                    appWidgetId = widgetId,
                    onWidgetIdleCleanup = {
                        val hasLiveCallOrPtt = PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
                            LivePttSessionManager.isConnected.value ||
                            LivePttSessionManager.isConnecting.value ||
                            LivePttSessionManager.isTransmitting.value ||
                            com.example.widget.VoxPttWidgetActionHandler.isWidgetVoiceNoteRecording
                        if (!hasLiveCallOrPtt && !isPttMode) {
                            cleanupAndStopForTimeoutOrReset()
                        }
                    }
                )
                return START_NOT_STICKY
            }

            ACTION_HIDE_FLOATING_PTT -> {
                runCatching {
                    overlayDismissedByUserForBackgroundCycle = false
                    removeCloseConfirmOverlay()
                    removeFloatingOverlay()
                    val hasLiveSession = !LivePttSessionManager.activeThreadId.value.isNullOrBlank() &&
                        (LivePttSessionManager.isConnected.value || LivePttSessionManager.isConnecting.value)
                    if (!hasLiveSession) {
                        removeFloatingBannerOverlay()
                    }
                    syncOverlaysNow()
                }
                return START_NOT_STICKY
            }

            ACTION_FORCE_SHOW_FLOATING_PTT -> {
                runCatching {
                    overlayDismissedByUserForBackgroundCycle = false
                    if (threadId.isNotBlank()) {
                        currentThreadId = threadId
                        currentThreadIdFlow.value = threadId
                    }
                    if (peerName.isNotBlank()) {
                        currentPeerName = peerName
                    }
                    isDeviceLockedOrOffFlow.value = computeIsDeviceLockedOrScreenOff()
                    syncOverlaysNow()
                }
                return START_NOT_STICKY
            }

            ACTION_REFRESH_OVERLAY_VISIBILITY -> {
                runCatching {
                    val lockedNow = computeIsDeviceLockedOrScreenOff()
                    isDeviceLockedOrOffFlow.value = lockedNow
                    if (!lockedNow && !LivePttSessionManager.isLockScreenOpen.value) {
                        LivePttSessionManager.syncBackgroundStateIfUnlockedAndNotForeground()
                    }
                    syncOverlaysNow()
                    if (isPttMode &&
                        !LivePttSessionManager.isLockScreenOpen.value &&
                        bannerRootView?.isAttachedToWindow != true
                    ) {
                        scheduleUnlockOverlaySettleChecks()
                    }
                }
                return START_NOT_STICKY
            }

            ACTION_REFRESH_WAKE_LOCK -> {
                runCatching { syncKeepAwakeLocks() }
                return START_NOT_STICKY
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
        currentThreadIdFlow.value = currentThreadId
        if (pttMode && currentThreadId.isBlank()) {
            // Never show a persistent "VOX Lock Screen Active" standby notification when no live
            // PTT thread is active; LockScreenPttActivity is launched by the process-wide receiver.
            cleanupAndStopForTimeoutOrReset()
            return START_NOT_STICKY
        }
        if (intent?.hasExtra(EXTRA_PEER_NAME) == true) {
            currentPeerName = intent.getStringExtra(EXTRA_PEER_NAME).orEmpty().ifBlank { "Private Chat" }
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
            if (lockScreenEnabled) {
                notificationBuilder.setContentIntent(lockScreenPendingIntent)
            }
            notificationBuilder
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentTitle(
                    when {
                        isLockScreenStandbyOnly -> "VOX Lock Screen Active"
                        pttTransmitting -> "LIVE PTT Transmitting · $currentPeerName"
                        else -> "Live Push-to-Talk Ready · $currentPeerName"
                    }
                )
                .setContentText(
                    when {
                        isLockScreenStandbyOnly -> "Lock screen ready for quick replies on recent DMs"
                        pttTransmitting -> "Streaming live audio — release button or tap Mute"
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !hasMicPermission) {
                Log.w(TAG, "Skipping microphone foreground service without RECORD_AUDIO on API 34+")
                isRunning = false
                isPttMode = false
                isPttModeFlow.value = false
                stopSelf()
                return START_NOT_STICKY
            }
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
        } catch (err: Throwable) {
            Log.w(TAG, "Unable to enter microphone foreground service", err)
            isRunning = false
            isPttMode = false
            isPttModeFlow.value = false
            runCatching { stopSelf() }
            return START_NOT_STICKY
        }

        syncKeepAwakeLocks()

        val initialScreenOff = (getSystemService(POWER_SERVICE) as? PowerManager)?.isInteractive == false
        screenOffByBroadcast = initialScreenOff
        isScreenOffFlow.value = initialScreenOff
        LivePttSessionManager.isDeviceScreenOff = initialScreenOff
        if (pttMode) {
            isDeviceLockedOrOffFlow.value = computeIsDeviceLockedOrScreenOff()
            registerScreenOffReceiver()
            startBackgroundVolumePttObserver()
            startOverlayPolicyObserver()
        } else {
            stopBackgroundVolumePttObserver()
            isDeviceLockedOrOffFlow.value = computeIsDeviceLockedOrScreenOff()
            registerScreenOffReceiver()
            startOverlayPolicyObserver()
        }

        if (pttMode) {
            removeFloatingVoiceCallBannerOverlay()
            if (!showFloatingOverlay) {
                overlayDismissedByUserForBackgroundCycle = false
                if (currentThreadId.isBlank()) {
                    removeCloseConfirmOverlay()
                    removeFloatingBannerOverlay()
                    removeFloatingOverlay()
                }
            }
            syncOverlaysNow()
        } else {
            overlayDismissedByUserForBackgroundCycle = false
            removeCloseConfirmOverlay()
            removeFloatingBannerOverlay()
            removeFloatingOverlay()
            syncOverlaysNow()
        }

        return START_NOT_STICKY
    }

    private fun cleanupAndStopForTimeoutOrReset() {
        unlockOverlaySyncJob?.cancel()
        unlockOverlaySyncJob = null
        runCatching { removeCloseConfirmOverlay() }
        runCatching { removeFloatingBannerOverlay() }
        runCatching { removeFloatingVoiceCallBannerOverlay() }
        runCatching { removeFloatingOverlay() }
        runCatching { stopOverlayPolicyObserver() }
        runCatching { stopBackgroundVolumePttObserver() }
        runCatching { unregisterScreenOffReceiver() }
        runCatching { releaseKeepAwakeLocks() }
        stopForegroundCompat()
        runCatching { stopSelf() }
    }

    override fun onTimeout(startId: Int) {
        Log.w(TAG, "PrivateCallForegroundService hit system FGS timeout (startId=$startId); stopping cleanly")
        cleanupAndStopForTimeoutOrReset()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "PrivateCallForegroundService hit system FGS timeout (startId=$startId, type=$fgsType); stopping cleanly")
        cleanupAndStopForTimeoutOrReset()
    }

    private fun shouldHoldKeepAwakeLocksNow(): Boolean {
        val hasActiveMediaSession = isRunning && (!isPttMode || currentThreadId.isNotBlank())
        return hasActiveMediaSession || DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(this)
    }

    private fun syncKeepAwakeLocks() {
        if (!shouldHoldKeepAwakeLocksNow()) {
            releaseKeepAwakeLocks()
            return
        }
        acquireOrRenewKeepAwakeLocks()
        if (wakeLockRenewJob?.isActive != true) {
            wakeLockRenewJob = serviceScope.launch {
                while (isActive) {
                    delay(WAKE_LOCK_RENEW_INTERVAL_MS)
                    if (!shouldHoldKeepAwakeLocksNow()) {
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
                addAction(Intent.ACTION_USER_PRESENT)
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

    private fun isActivePttSessionEligibleForBgVolume(): Boolean {
        if (!isPttMode) return false
        if (!DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)) return false
        if (LivePttSessionManager.isLockScreenVolumeAdjustActive.value) return false
        if (PrivateVoiceCallSessionManager.isVoiceCallActive.value) return false
        if (LivePttSessionManager.isAllPttPausedForVoiceCall.value) return false
        if (LivePttSessionManager.isListenOnlyMode.value) return false
        val tid = LivePttSessionManager.activeThreadId.value
        val pttLive = !tid.isNullOrBlank() &&
            (LivePttSessionManager.isConnected.value || LivePttSessionManager.isConnecting.value)
        if (!pttLive) return false
        val soloAlwaysPttRelease = LivePttSessionManager.isSoloInActivePttSession.value &&
            LivePttSessionManager.isThreadAlwaysPtt(tid)
        return !soloAlwaysPttRelease
    }

    private fun isBackgroundOrScreenOffVolumeAllowedNow(): Boolean {
        val screenOffNow = isScreenOffFlow.value || computeIsScreenOff()
        if (screenOffNow) {
            // While the screen is OFF, no Activity receives dispatchKeyEvent (even if
            // LockScreenPttActivity was pre-launched on ACTION_SCREEN_OFF). Keep the service's
            // MediaSessionCompat + stream guard armed so Volume Down PTT always works screen-off.
            return true
        }
        if (LivePttSessionManager.isLockScreenOpen.value) return false
        val lockedNow = isDeviceLockedOrOffFlow.value || computeIsDeviceLockedOrScreenOff()
        // Rule 3: Disable KEYCODE_VOLUME_DOWN PTT interception while the app is in the background
        // (Home screen / another app) so the volume key behaves normally.
        return lockedNow
    }

    private fun isVolumeMonitorAllowedNow(): Boolean {
        if (!isActivePttSessionEligibleForBgVolume()) return false
        if (isSystemKeyboardOpenFlow.value) return false
        if (isBackgroundOrScreenOffVolumeAllowedNow()) return true
        return isForegroundBluetoothVolumeFallback &&
            !LivePttSessionManager.isAppInBackground.value &&
            !LivePttSessionManager.isLockScreenOpen.value
    }

    private fun isForegroundKeyAlreadyHandlingVolumeDown(nowMs: Long): Boolean {
        if (isScreenOffFlow.value || computeIsScreenOff() || LivePttSessionManager.isAppInBackground.value) {
            return false
        }
        return LivePttSessionManager.isForegroundKeyVolumeDownHeld ||
            (nowMs - LivePttSessionManager.lastForegroundKeyVolumeDownMs) < 180L
    }

    private fun isMonitoredStreamForCurrentMode(stream: Int): Boolean {
        return if (isForegroundBluetoothVolumeFallback && !LivePttSessionManager.isAppInBackground.value) {
            stream == STREAM_BLUETOOTH_SCO ||
                stream == AudioManager.STREAM_VOICE_CALL ||
                stream == AudioManager.STREAM_MUSIC
        } else {
            isMonitoredStream(stream)
        }
    }

    private fun activeMonitoredStreams(): IntArray {
        return if (isForegroundBluetoothVolumeFallback && !LivePttSessionManager.isAppInBackground.value) {
            foregroundBtMonitoredStreams
        } else {
            MONITORED_VOLUME_STREAMS
        }
    }

    private val volumeChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            runCatching {
                if (intent?.action != ACTION_VOLUME_CHANGED) return
                if (!isVolumeMonitorAllowedNow()) return

                val stream = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                if (!isMonitoredStreamForCurrentMode(stream)) return

                val newVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                val prevVol = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
                if (newVol < 0) return

                handleObservedStreamVolume(stream = stream, currentVol = newVol, prevVol = prevVol)
            }.onFailure { err ->
                Log.w(TAG, "Ignored error in volumeChangedReceiver", err)
            }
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
            if (audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) return true
            // If an OEM fallback dropped STREAM_RING from 1 -> 0 (into vibrate) while monitoring,
            // allow silent restoration back to the pre-hold baseline when Notification Policy permits.
            val hadNormalRingerBaseline = initialMonitorRingerMode == AudioManager.RINGER_MODE_NORMAL &&
                (baselineVolumeByStream[stream] ?: 0) > 0
            if (!hadNormalRingerBaseline) return false
            val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
            val dndBlocking = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                nm != null &&
                nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            return !dndBlocking
        }
        return true
    }

    private fun handleObservedStreamVolume(
        stream: Int,
        currentVol: Int,
        prevVol: Int = -1
    ) {
        if (!isVolumeMonitorAllowedNow()) return
        if (!isMonitoredStreamForCurrentMode(stream)) return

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
                // If MainActivity already caught this foreground Volume Down press via dispatchKeyEvent,
                // avoid double-triggering PTT from the Bluetooth volume-drop fallback.
                if (isForegroundKeyAlreadyHandlingVolumeDown(nowMs)) {
                    return
                }
                // If the user is already inside the quick volume-adjust grace window, allow Volume Down
                // to lower the phone volume freely without restoring or re-triggering PTT.
                if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                    LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                    baselineVolumeByStream[stream] = currentVol
                    minBumpedOriginalVolumeByStream.remove(stream)
                    return
                }
                // Detect a deliberate quick double-press on the volume-observer fallback path:
                // Android's initial hardware key-repeat timeout is ~400ms, so a second drop arriving
                // 70..350ms after press #1 (before key-repeat starts) is a quick double-press.
                val elapsedSinceFirstObserverDrop = nowMs - observerFirstVolumeDownPulseMs
                val isObserverQuickDoublePress = observerVolumeDownPulseCount == 1 &&
                    elapsedSinceFirstObserverDrop in 70L..350L
                if (isObserverQuickDoublePress) {
                    observerFirstVolumeDownPulseMs = 0L
                    observerVolumeDownPulseCount = 0
                    cancelBackgroundVolumeDownPttForQuickVolume()
                    LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                    baselineVolumeByStream[stream] = currentVol
                    minBumpedOriginalVolumeByStream.remove(stream)
                    runCatching {
                        audioManager.adjustStreamVolume(
                            stream,
                            AudioManager.ADJUST_SAME,
                            AudioManager.FLAG_SHOW_UI
                        )
                    }
                    return
                }
                // Volume Down pressed while PTT is armed (background, or foreground Bluetooth/SCO
                // where Android intercepted the key before Activity.dispatchKeyEvent):
                // immediately lock & restore the phone's volume silently (flags = 0, no UI popup)
                // so the volume never drops, and trigger/hold Push-to-Talk.
                restoringUntilMsByStream[stream] = nowMs + 450L
                runCatching {
                    if (stream == AudioManager.STREAM_RING &&
                        initialMonitorRingerMode == AudioManager.RINGER_MODE_NORMAL &&
                        audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
                    ) {
                        audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    }
                    audioManager.setStreamVolume(stream, baseline, 0)
                }
                if (isBackgroundOrScreenOffVolumeAllowedNow() && !isForegroundBluetoothVolumeFallback) {
                    reassertBackgroundVolumeMediaSession(forcePromote = true)
                }
                if (nowMs - lastVolumeDownPulseMs >= 30L || !isBackgroundVolumeDownPttHeld) {
                    if (!isBackgroundVolumeDownPttHeld) {
                        observerFirstVolumeDownPulseMs = nowMs
                        observerVolumeDownPulseCount = 1
                    } else {
                        observerVolumeDownPulseCount += 1
                    }
                    lastVolumeDownPulseMs = nowMs
                    handleBackgroundVolumeDownPulse()
                }
            }

            currentVol > baseline && nowMs > restoreGuardUntil -> {
                // Allow Volume Up to work normally; a quick double-press Volume Up cancels any active
                // PTT capture and opens the temporary volume-adjust grace window for both keys.
                val quickUpTriggered = LivePttSessionManager.onVolumeUpHardwarePressCheckQuickVolume(this, nowMs)
                if (quickUpTriggered) {
                    cancelBackgroundVolumeDownPttForQuickVolume()
                }
                if (!isBackgroundVolumeDownPttHeld || quickUpTriggered) {
                    baselineVolumeByStream[stream] = currentVol
                    minBumpedOriginalVolumeByStream.remove(stream)
                }
            }
        }
    }

    private fun ensureFallbackStreamAboveFloor(audioManager: AudioManager, stream: Int, currentVol: Int): Int {
        if (stream == AudioManager.STREAM_RING || stream == AudioManager.STREAM_NOTIFICATION) {
            return currentVol
        }
        return runCatching {
            val rawMin = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { audioManager.getStreamMinVolume(stream) }.getOrDefault(0)
            } else {
                0
            }
            // On many Android 12-16 devices, STREAM_BLUETOOTH_SCO (6) and STREAM_VOICE_CALL (0)
            // clamp at 1 even when getStreamMinVolume reports 0. Keep at least 1 step above the
            // effective floor so pressing Volume Down always produces a detectable drop.
            val effectiveFloor = if (stream == STREAM_BLUETOOTH_SCO || stream == AudioManager.STREAM_VOICE_CALL) {
                rawMin.coerceAtLeast(1)
            } else {
                rawMin
            }
            val maxVol = audioManager.getStreamMaxVolume(stream)
            if (currentVol <= effectiveFloor && maxVol > effectiveFloor) {
                val bumpedVol = (effectiveFloor + 1).coerceAtMost(maxVol)
                if (!minBumpedOriginalVolumeByStream.containsKey(stream)) {
                    minBumpedOriginalVolumeByStream[stream] = currentVol
                }
                restoringUntilMsByStream[stream] = SystemClock.elapsedRealtime() + 600L
                runCatching { audioManager.setStreamVolume(stream, bumpedVol, 0) }
                bumpedVol
            } else {
                currentVol
            }
        }.getOrDefault(currentVol)
    }

    private fun refreshMonitoredStreamBaselines() {
        if (!volumePttReceiverRegistered || isBackgroundVolumeDownPttHeld) return
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        val nowMs = SystemClock.elapsedRealtime()
        val inQuickVolume = LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)
        for (stream in activeMonitoredStreams()) {
            if (!canSafelyAdjustStream(audioManager, stream)) continue
            runCatching {
                val currentVol = audioManager.getStreamVolume(stream)
                val safeVol = if (inQuickVolume) {
                    currentVol
                } else {
                    ensureFallbackStreamAboveFloor(
                        audioManager = audioManager,
                        stream = stream,
                        currentVol = currentVol
                    )
                }
                baselineVolumeByStream[stream] = safeVol
                restoringUntilMsByStream[stream] = nowMs + 350L
            }
        }
    }

    private fun syncMonitoredStreamBaselinesToCurrentWithoutFloorBump() {
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        val nowMs = SystemClock.elapsedRealtime()
        for (stream in activeMonitoredStreams()) {
            if (!canSafelyAdjustStream(audioManager, stream)) continue
            runCatching {
                val currentVol = audioManager.getStreamVolume(stream)
                baselineVolumeByStream[stream] = currentVol
                minBumpedOriginalVolumeByStream.remove(stream)
                restoringUntilMsByStream[stream] = nowMs + 300L
            }
        }
    }

    private fun scheduleMonitoredStreamBaselineResync() {
        volumeBaselineRefreshJob?.cancel()
        volumeBaselineRefreshJob = serviceScope.launch {
            for (delayMs in longArrayOf(180L, 550L, 1_100L)) {
                delay(delayMs)
                if (!volumePttReceiverRegistered) break
                if (!isBackgroundVolumeDownPttHeld) {
                    refreshMonitoredStreamBaselines()
                }
            }
        }
    }

    private fun scanMonitoredStreamsForVolumeChange() {
        if (!isVolumeMonitorAllowedNow()) return
        val nowMs = SystemClock.elapsedRealtime()
        if (isForegroundKeyAlreadyHandlingVolumeDown(nowMs)) return
        val inQuickVolume = LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        for (stream in activeMonitoredStreams()) {
            if (!canSafelyAdjustStream(audioManager, stream)) continue
            val currentVol = runCatching { audioManager.getStreamVolume(stream) }.getOrNull() ?: continue
            val baseline = baselineVolumeByStream[stream]
            if (baseline == null) {
                baselineVolumeByStream[stream] = if (inQuickVolume) {
                    currentVol
                } else {
                    ensureFallbackStreamAboveFloor(audioManager, stream, currentVol)
                }
            } else if (currentVol != baseline) {
                handleObservedStreamVolume(stream = stream, currentVol = currentVol)
            } else if (!isBackgroundVolumeDownPttHeld &&
                !inQuickVolume &&
                stream != AudioManager.STREAM_RING &&
                stream != AudioManager.STREAM_NOTIFICATION
            ) {
                val safeVol = ensureFallbackStreamAboveFloor(audioManager, stream, currentVol)
                if (safeVol != baseline) {
                    baselineVolumeByStream[stream] = safeVol
                }
            }
        }
    }

    private fun restoreAllDroppedStreamsSilently(extendHoldIfDropped: Boolean = false): Boolean {
        val nowMs = SystemClock.elapsedRealtime()
        if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) return false
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return false
        var droppedAny = false
        baselineVolumeByStream.forEach { (stream, baseline) ->
            if (!canSafelyAdjustStream(audioManager, stream)) return@forEach
            runCatching {
                val currentVol = audioManager.getStreamVolume(stream)
                if (currentVol < baseline) {
                    droppedAny = true
                    restoringUntilMsByStream[stream] = nowMs + 450L
                    if (stream == AudioManager.STREAM_RING &&
                        initialMonitorRingerMode == AudioManager.RINGER_MODE_NORMAL &&
                        audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
                    ) {
                        audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                    }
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
     * claims priority MediaSession VolumeProvider interception (preventing system volume changes
     * cleanly) AND runs a fast standby volume-drop monitor + BroadcastReceiver + ContentObserver
     * fallback for OEMs or Bluetooth/Earpiece routes where VolumeProvider is bypassed.
     */
    private fun startBackgroundVolumePttObserver() {
        if (volumePttObserverJob?.isActive == true) return
        volumePttObserverJob = serviceScope.launch {
            val activePttLiveFlow = combine(
                LivePttSessionManager.activeThreadId,
                LivePttSessionManager.isConnected,
                LivePttSessionManager.isConnecting,
                LivePttSessionManager.isAllPttPausedForVoiceCall,
                PrivateVoiceCallSessionManager.isVoiceCallActive
            ) { activeTid, pttConnected, pttConnecting, pausedForCall, callActive ->
                !activeTid.isNullOrBlank() &&
                    (pttConnected || pttConnecting) &&
                    !pausedForCall &&
                    !callActive
            }
            val soloAlwaysPttReleaseFlow = combine(
                LivePttSessionManager.isSoloInActivePttSession,
                LivePttSessionManager.activeThreadId,
                LivePttSessionManager.alwaysPttThreadIds,
                LivePttSessionManager.isListenOnlyMode
            ) { isSolo, activeTid, alwaysIds, listenOnly ->
                listenOnly || (isSolo && !activeTid.isNullOrBlank() && activeTid in alwaysIds)
            }
            val pttCaptureEligibleWithoutImeFlow = combine(
                LivePttSessionManager.isVolumeDownPttEnabled,
                activePttLiveFlow,
                soloAlwaysPttReleaseFlow,
                LivePttSessionManager.isLockScreenVolumeAdjustActive,
                isPttModeFlow
            ) { volumeDownEnabled, pttLive, blockedByMode, volumeAdjustActive, pttMode ->
                volumeDownEnabled && pttLive && !blockedByMode && !volumeAdjustActive && pttMode
            }
            val foregroundRouteFallbackNeededFlow = combine(
                AudioOutputRouteManager.currentRoute,
                AudioOutputRouteManager.isBluetoothAvailable,
                LivePttSessionManager.isLockScreenOpen
            ) { route, btAvailable, lockScreenOpen ->
                !lockScreenOpen &&
                    (route == AudioOutputRoute.BLUETOOTH || btAvailable || route == AudioOutputRoute.EARPIECE)
            }
            val lockStateFlow = combine(
                LivePttSessionManager.isLockScreenOpen,
                isDeviceLockedOrOffFlow,
                isScreenOffFlow
            ) { lockScreenOpen, deviceLockedOrOff, screenOff ->
                Triple(lockScreenOpen, deviceLockedOrOff, screenOff)
            }
            combine(
                LivePttSessionManager.isAppInBackground,
                pttCaptureEligibleWithoutImeFlow,
                isSystemKeyboardOpenFlow,
                foregroundRouteFallbackNeededFlow,
                lockStateFlow
            ) { inBackground, eligibleWithoutIme, keyboardOpen, foregroundFallbackNeeded, (lockScreenOpen, deviceLockedOrOff, screenOff) ->
                val allowBgLockScreenCapture = eligibleWithoutIme &&
                    PttOverlayPolicy.shouldAllowBackgroundVolumeDownCapture(
                        isVolumeDownPttEnabled = true,
                        isPttSessionLive = true,
                        isBlockedByMode = false,
                        isVolumeAdjustActive = false,
                        isPttMode = true,
                        isAppInBackground = inBackground,
                        isLockScreenOpen = lockScreenOpen,
                        isKeyguardOrScreenLocked = deviceLockedOrOff,
                        isSystemKeyboardOpen = keyboardOpen,
                        isScreenOff = screenOff
                    )
                // Keep overlays strictly non-focusable and avoid attaching extra resize probes
                // so Android soft keyboards in every foreground app remain completely undisturbed.
                val needImeProbe = false
                val mode = when {
                    !eligibleWithoutIme || keyboardOpen -> 0
                    allowBgLockScreenCapture -> 2
                    !inBackground && !lockScreenOpen && !deviceLockedOrOff && !screenOff && foregroundFallbackNeeded -> 1
                    else -> 0
                }
                needImeProbe to mode
            }.distinctUntilChanged().collect { (needImeProbe, mode) ->
                if (needImeProbe) {
                    ensureImeProbeAttachedIfPermitted()
                } else {
                    removeImeProbeOverlay()
                }
                when (mode) {
                    2 -> activateBackgroundVolumePttMonitor()
                    1 -> activateForegroundBluetoothVolumeFallback()
                    else -> deactivateBackgroundVolumePttMonitor()
                }
            }
        }
    }

    private fun ensureBackgroundVolumePttArmedForFloatingWindow() {
        val shouldArm = isActivePttSessionEligibleForBgVolume() &&
            isBackgroundOrScreenOffVolumeAllowedNow() &&
            !isSystemKeyboardOpenFlow.value
        if (!shouldArm) return
        if (!volumePttReceiverRegistered || isForegroundBluetoothVolumeFallback) {
            activateBackgroundVolumePttMonitor()
        } else {
            reassertBackgroundVolumeMediaSession(forcePromote = true)
        }
    }

    private fun stopBackgroundVolumePttObserver() {
        volumePttObserverJob?.cancel()
        volumePttObserverJob = null
        removeImeProbeOverlay()
        deactivateBackgroundVolumePttMonitor()
    }

    /**
     * Lightweight foreground volume-drop fallback for Bluetooth / Earpiece PTT sessions.
     * On Android 12-16, while Bluetooth SCO / MODE_IN_COMMUNICATION or Bluetooth AVRCP is active,
     * the system may route hardware Volume Down directly to STREAM_BLUETOOTH_SCO / STREAM_VOICE_CALL
     * / STREAM_MUSIC without forwarding KeyEvent to MainActivity.dispatchKeyEvent.
     * This observer watches ONLY those call/media streams without modifying AudioManager.mode,
     * AudioFocus, or MediaSession so Bluetooth SCO audio stays completely untouched.
     */
    private fun activateForegroundBluetoothVolumeFallback() {
        if (volumePttReceiverRegistered && isForegroundBluetoothVolumeFallback) return
        if (volumePttReceiverRegistered && !isForegroundBluetoothVolumeFallback) {
            deactivateBackgroundVolumePttMonitor(reapplyRoute = true)
        }
        try {
            val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
            baselineVolumeByStream.clear()
            minBumpedOriginalVolumeByStream.clear()
            restoringUntilMsByStream.clear()
            lastVolumeDownPulseMs = 0L

            if (audioManager != null) {
                initialMonitorRingerMode = audioManager.ringerMode
                for (stream in foregroundBtMonitoredStreams) {
                    runCatching {
                        val currentVol = audioManager.getStreamVolume(stream)
                        baselineVolumeByStream[stream] = ensureFallbackStreamAboveFloor(
                            audioManager = audioManager,
                            stream = stream,
                            currentVol = currentVol
                        )
                    }
                }
            }

            isForegroundBluetoothVolumeFallback = true

            val filter = IntentFilter(ACTION_VOLUME_CHANGED)
            ContextCompat.registerReceiver(
                this,
                volumeChangedReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            volumePttReceiverRegistered = true

            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    runCatching { scanMonitoredStreamsForVolumeChange() }
                        .onFailure { err -> Log.w(TAG, "Ignored error in foreground BT volumeSettingsObserver", err) }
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

            startVolumeStandbyWatchLoop()
            scheduleMonitoredStreamBaselineResync()
        } catch (err: Exception) {
            isForegroundBluetoothVolumeFallback = false
            Log.w(TAG, "Unable to activate foreground Bluetooth Volume Down PTT fallback", err)
        }
    }

    private fun activateBackgroundVolumePttMonitor() {
        if (volumePttReceiverRegistered && !isForegroundBluetoothVolumeFallback) {
            reassertBackgroundVolumeMediaSession()
            return
        }
        if (volumePttReceiverRegistered && isForegroundBluetoothVolumeFallback) {
            deactivateBackgroundVolumePttMonitor(reapplyRoute = false)
        }
        isForegroundBluetoothVolumeFallback = false
        try {
            val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
            baselineVolumeByStream.clear()
            minBumpedOriginalVolumeByStream.clear()
            restoringUntilMsByStream.clear()
            lastVolumeDownPulseMs = 0L

            if (audioManager != null) {
                initialMonitorRingerMode = audioManager.ringerMode
                for (stream in MONITORED_VOLUME_STREAMS) {
                    if (!canSafelyAdjustStream(audioManager, stream)) continue
                    runCatching {
                        val currentVol = audioManager.getStreamVolume(stream)
                        baselineVolumeByStream[stream] = ensureFallbackStreamAboveFloor(
                            audioManager = audioManager,
                            stream = stream,
                            currentVol = currentVol
                        )
                    }
                }
            }

            // Synchronously switch to MODE_NORMAL & clear any communication device BEFORE
            // activating MediaSession ONLY when using non-Bluetooth Loudspeaker MediaAudioType.
            // When Bluetooth or Earpiece is active, keep MODE_IN_COMMUNICATION clean without
            // competing USAGE_MEDIA AudioFocus/MediaSession/AudioTrack priming that can steal
            // Bluetooth SCO routing or drop hardware Volume Down key presses.
            val currentRoute = AudioOutputRouteManager.currentRoute.value
            val preferNormal = shouldPreferNormalModeForBgVolumePtt(currentRoute)
            LivePttSessionManager.suppressInCommModeForBgVolumePtt = preferNormal
            if (preferNormal) {
                enforceNormalAudioModeNow(currentRoute)
                requestBackgroundVolumeAudioFocus()
                startBackgroundVolumeMediaSession()
                primeMediaSessionStackWithSilentAudioTrack()
            } else {
                releaseBackgroundVolumeMediaSession()
                abandonBackgroundVolumeAudioFocus()
                LivePttSessionManager.reapplyAudioRouteIfConnected()
            }
            startBackgroundVolumeModeCoordinator()
            registerBackgroundAudioModeGuard()

            val filter = IntentFilter(ACTION_VOLUME_CHANGED)
            ContextCompat.registerReceiver(
                this,
                volumeChangedReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            volumePttReceiverRegistered = true

            // Register a Settings.System ContentObserver as a fallback companion
            // for OEMs where VolumeProvider is bypassed.
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    runCatching { scanMonitoredStreamsForVolumeChange() }
                        .onFailure { err -> Log.w(TAG, "Ignored error in volumeSettingsObserver", err) }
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

            // Start lightweight standby volume watcher so even on Android 12-16 OEMs or
            // Bluetooth/Earpiece routes where VolumeProvider AND VOLUME_CHANGED_ACTION are
            // suppressed, any Volume Down press is caught and restored within <=20ms.
            startVolumeStandbyWatchLoop()
            scheduleMonitoredStreamBaselineResync()

            // Re-assert MediaSession priority after audio routing settles (when in MODE_NORMAL),
            // and keep it fresh periodically while screen is interactive so switching between
            // background apps does not cause Android to drop VOX's hardware Volume Down override.
            volumeSessionReassertJob?.cancel()
            volumeSessionReassertJob = serviceScope.launch {
                for (delayMs in longArrayOf(120L, 420L, 1_000L)) {
                    delay(delayMs)
                    if (!volumePttReceiverRegistered) break
                    if (shouldPreferNormalModeForBgVolumePtt()) {
                        reassertBackgroundVolumeMediaSession(forcePromote = true)
                    }
                }
            }
            volumeSessionKeepAliveJob?.cancel()
            volumeSessionKeepAliveJob = serviceScope.launch {
                val powerManager = getSystemService(POWER_SERVICE) as? PowerManager
                while (isActive && volumePttReceiverRegistered) {
                    delay(6_000L)
                    if (!volumePttReceiverRegistered) break
                    if (!isBackgroundVolumeDownPttHeld && !isSystemKeyboardOpenFlow.value) {
                        val interactive = powerManager?.isInteractive != false
                        reassertBackgroundVolumeMediaSession(forcePromote = interactive)
                    }
                }
            }
        } catch (err: Exception) {
            Log.w(TAG, "Unable to activate background Volume Down PTT monitor", err)
        }
    }

    private fun requestBackgroundVolumeAudioFocus() {
        runCatching {
            val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return@runCatching
            val listener = AudioManager.OnAudioFocusChangeListener { focusChange ->
                if (focusChange == AudioManager.AUDIOFOCUS_GAIN && volumePttReceiverRegistered) {
                    mainHandler.post { reassertBackgroundVolumeMediaSession(forcePromote = true) }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(true)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener(listener, mainHandler)
                    .build()
                bgVolumeAudioFocusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                bgVolumeAudioFocusLegacyListener = listener
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    listener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "requestBackgroundVolumeAudioFocus skipped: ${err.message}")
        }
    }

    private fun abandonBackgroundVolumeAudioFocus() {
        runCatching {
            val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return@runCatching
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                bgVolumeAudioFocusRequest?.let { req ->
                    audioManager.abandonAudioFocusRequest(req)
                }
                bgVolumeAudioFocusRequest = null
            } else {
                bgVolumeAudioFocusLegacyListener?.let { listener ->
                    @Suppress("DEPRECATION")
                    audioManager.abandonAudioFocus(listener)
                }
                bgVolumeAudioFocusLegacyListener = null
            }
        }.onFailure { err ->
            Log.w(TAG, "abandonBackgroundVolumeAudioFocus skipped: ${err.message}")
        }
    }

    /**
     * Plays a brief (~60ms) zero-amplitude PCM silent buffer on USAGE_MEDIA so Android 10-16's
     * MediaSessionStack promotes VOX's active MediaSession to top hardware volume-key priority.
     */
    private fun primeMediaSessionStackWithSilentAudioTrack() {
        serviceScope.launch(Dispatchers.Default) {
            var track: AudioTrack? = null
            runCatching {
                val sampleRate = 8_000
                val silentSamples = ShortArray((sampleRate * 60) / 1_000) // 60ms of pure digital silence
                val byteCount = silentSamples.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(byteCount)
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track?.write(silentSamples, 0, silentSamples.size)
                track?.play()
                delay(80L)
            }.onFailure { err ->
                Log.w(TAG, "Silent MediaSession prime skipped: ${err.message}")
            }
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }

    private fun buildPlayingPlaybackState(): PlaybackStateCompat {
        return PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_STOP
            )
            .setState(
                PlaybackStateCompat.STATE_PLAYING,
                PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                1.0f,
                SystemClock.elapsedRealtime()
            )
            .build()
    }

    private fun buildPausedPlaybackState(): PlaybackStateCompat {
        return PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_STOP
            )
            .setState(
                PlaybackStateCompat.STATE_PAUSED,
                PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                0f,
                SystemClock.elapsedRealtime()
            )
            .build()
    }

    private fun startBackgroundVolumeMediaSession() {
        releaseBackgroundVolumeMediaSession()
        runCatching {
            val session = MediaSessionCompat(this, "VoxLivePttVolumeSession")
            @Suppress("DEPRECATION")
            runCatching {
                session.setFlags(
                    MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                        MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
                )
            }
            session.setMediaButtonReceiver(null)
            session.setCallback(
                object : MediaSessionCompat.Callback() {
                    override fun onPlay() {
                        runCatching { session.setPlaybackState(buildPlayingPlaybackState()) }
                    }

                    override fun onPause() {
                        // Keep session in STATE_PLAYING while background Volume Down PTT is armed.
                        if (volumePttReceiverRegistered) {
                            runCatching { session.setPlaybackState(buildPlayingPlaybackState()) }
                        }
                    }
                },
                mainHandler
            )
            session.setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, "VOX Live PTT")
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentPeerName.ifBlank { "Walkie-Talkie" })
                    .build()
            )
            val volumeProvider = object : VolumeProviderCompat(VOLUME_CONTROL_RELATIVE, 100, 50) {
                override fun onAdjustVolume(direction: Int) {
                    mainHandler.post {
                        runCatching { handleMediaSessionVolumeAdjust(direction) }
                            .onFailure { err -> Log.w(TAG, "Ignored error in MediaSessionCompat VolumeProviderCompat", err) }
                    }
                }
            }
            // Exact AOSP MediaSessionStack ordering:
            // 1) setPlaybackToRemote (VOLUME_CONTROL_RELATIVE), 2) isActive = true,
            // 3) setPlaybackState(STATE_PLAYING) so the OS routes background/screen-off
            // hardware volume presses here without adjusting system media/call volume.
            session.setPlaybackToRemote(volumeProvider)
            session.isActive = true
            session.setPlaybackState(buildPlayingPlaybackState())
            backgroundVolumeMediaSession = session
        }.onFailure { err ->
            Log.w(TAG, "Unable to start MediaSessionCompat volume override for background PTT", err)
        }
    }

    private fun shouldPreferNormalModeForBgVolumePtt(
        route: AudioOutputRoute = AudioOutputRouteManager.currentRoute.value
    ): Boolean {
        if (!isActivePttSessionEligibleForBgVolume()) return false
        if (!isBackgroundOrScreenOffVolumeAllowedNow()) return false
        if (isSystemKeyboardOpenFlow.value) return false
        if (route == AudioOutputRoute.EARPIECE || route == AudioOutputRoute.BLUETOOTH) return false
        return true
    }

    private fun reassertBackgroundVolumeMediaSession(forcePromote: Boolean = false) {
        if (!volumePttReceiverRegistered || isForegroundBluetoothVolumeFallback || !isBackgroundOrScreenOffVolumeAllowedNow()) return
        val route = AudioOutputRouteManager.currentRoute.value
        val preferNormal = shouldPreferNormalModeForBgVolumePtt(route)
        LivePttSessionManager.suppressInCommModeForBgVolumePtt = preferNormal
        if (!preferNormal) {
            releaseBackgroundVolumeMediaSession()
            abandonBackgroundVolumeAudioFocus()
            return
        }
        enforceNormalAudioModeNow(route)
        val session = backgroundVolumeMediaSession
        if (session == null) {
            requestBackgroundVolumeAudioFocus()
            startBackgroundVolumeMediaSession()
            if (forcePromote) {
                primeMediaSessionStackWithSilentAudioTrack()
            }
            return
        }
        runCatching {
            if (!session.isActive) {
                session.isActive = true
            }
            if (forcePromote) {
                // Transitioning PAUSED -> PLAYING triggers MediaSessionStack.onPlaybackStateChanged
                // to re-promote VOX's remote VolumeProviderCompat session to index 0 priority.
                session.setPlaybackState(buildPausedPlaybackState())
            }
            session.setPlaybackState(buildPlayingPlaybackState())
            if (forcePromote) {
                primeMediaSessionStackWithSilentAudioTrack()
            }
        }.onFailure {
            startBackgroundVolumeMediaSession()
            if (forcePromote) {
                primeMediaSessionStackWithSilentAudioTrack()
            }
        }
    }

    private fun releaseBackgroundVolumeMediaSession() {
        val session = backgroundVolumeMediaSession
        backgroundVolumeMediaSession = null
        if (session != null) {
            runCatching { session.isActive = false }
            runCatching { session.release() }
        }
    }

    private fun registerBackgroundAudioModeGuard() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        unregisterBackgroundAudioModeGuard()
        runCatching {
            val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
            val listener = AudioManager.OnModeChangedListener { mode ->
                if (mode != AudioManager.MODE_NORMAL &&
                    LivePttSessionManager.shouldUseNormalModeForBackgroundVolumePtt()
                ) {
                    val route = AudioOutputRouteManager.currentRoute.value
                    if (route != AudioOutputRoute.EARPIECE) {
                        mainHandler.post {
                            enforceNormalAudioModeNow(route)
                            reassertBackgroundVolumeMediaSession(forcePromote = true)
                        }
                    }
                }
            }
            audioManager.addOnModeChangedListener(mainExecutor, listener)
            modeChangedListener = listener
        }.onFailure { err ->
            Log.w(TAG, "Unable to register OnModeChangedListener", err)
        }
    }

    private fun unregisterBackgroundAudioModeGuard() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val listener = modeChangedListener as? AudioManager.OnModeChangedListener ?: return
        modeChangedListener = null
        runCatching {
            val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
            audioManager?.removeOnModeChangedListener(listener)
        }
    }

    private fun startBackgroundVolumeModeCoordinator() {
        backgroundVolumeModeJob?.cancel()
        backgroundVolumeModeJob = serviceScope.launch {
            val screenAndLockFlow = combine(
                isScreenOffFlow,
                isDeviceLockedOrOffFlow,
                LivePttSessionManager.isLockScreenOpen
            ) { screenOff, lockedOrOff, lockOpen ->
                Triple(screenOff, lockedOrOff, lockOpen)
            }
            combine(
                AudioOutputRouteManager.currentRoute,
                AudioOutputRouteManager.isBluetoothAvailable,
                LivePttSessionManager.isConnected,
                LivePttSessionManager.isConnecting,
                screenAndLockFlow
            ) { route, btAvailable, connected, _, (screenOff, lockedOrOff, lockOpen) ->
                // Hold MODE_NORMAL for Speaker so Android routes hardware Volume Down directly
                // to our MediaSession VolumeProvider without changing ringer/media volume.
                // Whenever Bluetooth or Earpiece is selected, keep MODE_IN_COMMUNICATION cleanly.
                val preferNormal = shouldPreferNormalModeForBgVolumePtt(route)
                listOf<Any>(preferNormal, route, btAvailable, connected, screenOff, lockedOrOff, lockOpen)
            }.distinctUntilChanged().collect { state ->
                val preferNormal = state[0] as Boolean
                val route = state[1] as AudioOutputRoute
                LivePttSessionManager.suppressInCommModeForBgVolumePtt = preferNormal
                if (preferNormal) {
                    enforceNormalAudioModeNow(route)
                    reassertBackgroundVolumeMediaSession(forcePromote = true)
                    for (settleDelay in longArrayOf(60L, 180L, 420L)) {
                        delay(settleDelay)
                        if (!LivePttSessionManager.shouldUseNormalModeForBackgroundVolumePtt()) break
                        enforceNormalAudioModeNow(AudioOutputRouteManager.currentRoute.value)
                        reassertBackgroundVolumeMediaSession(forcePromote = false)
                    }
                } else {
                    releaseBackgroundVolumeMediaSession()
                    abandonBackgroundVolumeAudioFocus()
                    LivePttSessionManager.reapplyAudioRouteIfConnected()
                    refreshMonitoredStreamBaselines()
                    scheduleMonitoredStreamBaselineResync()
                }
            }
        }
    }

    private fun enforceNormalAudioModeNow(route: AudioOutputRoute = AudioOutputRouteManager.currentRoute.value) = runCatching {
        if (!LivePttSessionManager.shouldUseNormalModeForBackgroundVolumePtt()) return@runCatching
        if (route == AudioOutputRoute.EARPIECE) return@runCatching
        AudioOutputRouteManager.applyRouteToAudioManager(
            context = this,
            route = route,
            forceInCommunicationMode = false
        )
    }.onFailure { err ->
        Log.w(TAG, "enforceNormalAudioModeNow handled safely: ${err.message}")
    }.let { Unit }

    private fun cancelBackgroundVolumeDownPttForQuickVolume() {
        volumePttReleaseJob?.cancel()
        volumePttReleaseJob = null
        volumeLockGuardJob?.cancel()
        volumeLockGuardJob = null
        volumeModeGuardJob?.cancel()
        volumeModeGuardJob = null
        postReleaseRestoreJob?.cancel()
        postReleaseRestoreJob = null
        isBackgroundVolumeDownHeldFlow.value = false
        isBackgroundVolumeDownPttHeld = false
        isBackgroundVolumeDownHeld = false
        observerFirstVolumeDownPulseMs = 0L
        observerVolumeDownPulseCount = 0
        LivePttSessionManager.cancelActiveHardwarePttForVolumeAdjust(this)
    }

    private fun handleMediaSessionVolumeAdjust(direction: Int) = runCatching {
        if (!isBackgroundOrScreenOffVolumeAllowedNow()) return@runCatching
        if (!isActivePttSessionEligibleForBgVolume()) return@runCatching
        if (isSystemKeyboardOpenFlow.value) return@runCatching

        val nowMs = SystemClock.elapsedRealtime()
        when {
            direction < 0 -> {
                // If already inside the quick volume-adjust grace window, OR a fresh second press
                // arrived within the double-press window (either after ADJUST_SAME release or on OEMs
                // that omit ADJUST_SAME where a second pulse arrives 70..350ms after press #1 before
                // Android's ~400ms initial key-repeat timeout), cancel press #1 and lower volume.
                val elapsedSinceFirstPulse = nowMs - observerFirstVolumeDownPulseMs
                val isQuickDoublePressWhileHeld = isBackgroundVolumeDownPttHeld &&
                    observerVolumeDownPulseCount == 1 &&
                    elapsedSinceFirstPulse in 70L..350L
                if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs) ||
                    isQuickDoublePressWhileHeld ||
                    (!isBackgroundVolumeDownPttHeld &&
                        LivePttSessionManager.onVolumeDownHardwarePressCheckQuickVolume(this, nowMs))
                ) {
                    LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                    cancelBackgroundVolumeDownPttForQuickVolume()
                    LivePttSessionManager.adjustActiveStreamVolume(this, AudioManager.ADJUST_LOWER)
                    syncMonitoredStreamBaselinesToCurrentWithoutFloorBump()
                    return@runCatching
                }
                // Override Volume Down cleanly without modifying any phone stream volume or showing volume HUD.
                if (!isBackgroundVolumeDownPttHeld) {
                    observerFirstVolumeDownPulseMs = nowMs
                    observerVolumeDownPulseCount = 1
                } else {
                    observerVolumeDownPulseCount += 1
                }
                lastVolumeDownPulseMs = nowMs
                handleBackgroundVolumeDownPulse()
            }
            direction == 0 && isBackgroundVolumeDownPttHeld -> {
                // Android sends ADJUST_SAME (0) on hardware Volume Down key release (ACTION_UP).
                releaseBackgroundVolumeDownPttIfHeld()
            }
            direction > 0 -> {
                val quickUpTriggered = LivePttSessionManager.onVolumeUpHardwarePressCheckQuickVolume(this, nowMs)
                if (quickUpTriggered) {
                    cancelBackgroundVolumeDownPttForQuickVolume()
                }
                if (!isBackgroundVolumeDownPttHeld || quickUpTriggered) {
                    // Keep hardware Volume Up functional (and unlock quick volume window on double-press).
                    LivePttSessionManager.adjustActiveStreamVolume(this, AudioManager.ADJUST_RAISE)
                    syncMonitoredStreamBaselinesToCurrentWithoutFloorBump()
                }
            }
        }
    }.onFailure { err ->
        Log.w(TAG, "handleMediaSessionVolumeAdjust error caught: ${err.message}")
    }.let { Unit }

    private fun startVolumeStandbyWatchLoop() {
        if (volumeStandbyWatchJob?.isActive == true) return
        volumeStandbyWatchJob = serviceScope.launch {
            val powerManager = getSystemService(POWER_SERVICE) as? PowerManager
            while (isActive && volumePttReceiverRegistered) {
                if (!isBackgroundVolumeDownPttHeld) {
                    scanMonitoredStreamsForVolumeChange()
                }
                val screenInteractive = powerManager?.isInteractive != false
                delay(if (screenInteractive) 20L else 60L)
            }
        }
    }

    private fun startVolumeLockGuardLoop() {
        if (volumeLockGuardJob?.isActive == true) return
        volumeLockGuardJob = serviceScope.launch {
            while (isActive && isBackgroundVolumeDownPttHeld) {
                restoreAllDroppedStreamsSilently(extendHoldIfDropped = true)
                delay(12L)
            }
        }
    }

    private fun handleBackgroundVolumeDownPulse() {
        if (isSystemKeyboardOpenFlow.value || !isVolumeMonitorAllowedNow()) {
            releaseBackgroundVolumeDownPttIfHeld()
            return
        }
        val screenOffNow = isScreenOffFlow.value || computeIsScreenOff()
        if (!screenOffNow && !LivePttSessionManager.isAppInBackground.value && LivePttSessionManager.isForegroundKeyVolumeDownHeld) return
        postReleaseRestoreJob?.cancel()
        postReleaseRestoreJob = null
        val wasHeld = isBackgroundVolumeDownPttHeld
        val inFullBackgroundMode = isBackgroundOrScreenOffVolumeAllowedNow() && !isForegroundBluetoothVolumeFallback
        if (!wasHeld) {
            isBackgroundVolumeDownHeldFlow.value = true
            isBackgroundVolumeDownHeld = true
            if (inFullBackgroundMode) {
                LivePttSessionManager.suppressInCommModeForBgVolumePtt = shouldPreferNormalModeForBgVolumePtt()
                enforceNormalAudioModeNow()
            }
            val started = LivePttSessionManager.handleHardwarePttKey(this, pressed = true)
            if (!started) {
                isBackgroundVolumeDownHeldFlow.value = false
                isBackgroundVolumeDownHeld = false
                return
            }
            isBackgroundVolumeDownPttHeld = true
            triggerShortHaptic()
            startVolumeLockGuardLoop()
            volumeModeGuardJob?.cancel()
            if (inFullBackgroundMode) {
                volumeModeGuardJob = serviceScope.launch {
                    for (guardDelay in longArrayOf(60L, 180L, 350L)) {
                        delay(guardDelay)
                        if (!isBackgroundVolumeDownPttHeld) break
                        enforceNormalAudioModeNow()
                        reassertBackgroundVolumeMediaSession()
                    }
                }
            }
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
        volumeModeGuardJob?.cancel()
        volumeModeGuardJob = null
        isBackgroundVolumeDownHeldFlow.value = false
        isBackgroundVolumeDownHeld = false
        observerFirstVolumeDownPulseMs = 0L
        observerVolumeDownPulseCount = 0
        if (isBackgroundVolumeDownPttHeld) {
            isBackgroundVolumeDownPttHeld = false
            LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
            // Ensure phone volume is locked back at the exact baseline immediately and across
            // any trailing key-repeat ticks that settle right after releasing Volume Down.
            restoreAllDroppedStreamsSilently(extendHoldIfDropped = false)
            if (isBackgroundOrScreenOffVolumeAllowedNow() && !isForegroundBluetoothVolumeFallback) {
                reassertBackgroundVolumeMediaSession()
            }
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

    private fun deactivateBackgroundVolumePttMonitor(reapplyRoute: Boolean = true) {
        val wasForegroundFallback = isForegroundBluetoothVolumeFallback
        releaseBackgroundVolumeDownPttIfHeld()
        isForegroundBluetoothVolumeFallback = false
        volumeStandbyWatchJob?.cancel()
        volumeStandbyWatchJob = null
        volumeSessionReassertJob?.cancel()
        volumeSessionReassertJob = null
        volumeBaselineRefreshJob?.cancel()
        volumeBaselineRefreshJob = null
        volumeSessionKeepAliveJob?.cancel()
        volumeSessionKeepAliveJob = null
        unregisterBackgroundAudioModeGuard()
        backgroundVolumeModeJob?.cancel()
        backgroundVolumeModeJob = null
        releaseBackgroundVolumeMediaSession()
        abandonBackgroundVolumeAudioFocus()
        LivePttSessionManager.suppressInCommModeForBgVolumePtt = false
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
                        val expectedBumped = baselineVolumeByStream[stream] ?: (originalVol + 1)
                        if (audioManager.getStreamVolume(stream) == expectedBumped) {
                            audioManager.setStreamVolume(stream, originalVol, 0)
                        }
                    }
                }
            }
        }
        minBumpedOriginalVolumeByStream.clear()
        baselineVolumeByStream.clear()
        restoringUntilMsByStream.clear()
        if (!wasForegroundFallback && reapplyRoute) {
            if (LivePttSessionManager.hasAnyActiveAudioOrVideoSession()) {
                LivePttSessionManager.reapplyAudioRouteIfConnected()
            } else {
                AudioOutputRouteManager.releaseToSystemMediaMode(this)
            }
        }
    }

    private fun launchLockScreenPttActivity() {
        if (LivePttSessionManager.isLockScreenRestrictedByAdmin) return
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

    private fun computeIsScreenOff(): Boolean {
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        return screenOffByBroadcast || (pm?.isInteractive == false)
    }

    private fun computeIsDeviceLockedOrScreenOff(): Boolean {
        val km = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        return (km?.isKeyguardLocked == true) || computeIsScreenOff()
    }

    private fun startOverlayPolicyObserver() {
        if (overlayPolicyJob?.isActive == true) return
        overlayPolicyJob = serviceScope.launch {
            val appStateFlow = combine(
                isPttModeFlow,
                LivePttSessionManager.isAppInBackground,
                LivePttSessionManager.isLockScreenOpen,
                isDeviceLockedOrOffFlow,
                combine(
                    LivePttSessionManager.isConnected,
                    LivePttSessionManager.isConnecting,
                    LivePttSessionManager.isReconnectingAudio
                ) { connected, connecting, reconnecting -> connected || connecting || reconnecting }
            ) { pttMode, inBg, lockOpen, deviceLocked, hasLive ->
                listOf(pttMode, inBg, lockOpen, deviceLocked, hasLive)
            }
            val pttControlFlow = combine(
                LivePttSessionManager.activeThreadId,
                LivePttSessionManager.isVolumeDownPttEnabled,
                combine(
                    LivePttSessionManager.isFloatingPttEnabled,
                    LivePttSessionManager.isBackgroundFloatingPttBubbleEnabled
                ) { inAppFloating, bgBubbleFloating -> inAppFloating to bgBubbleFloating },
                LivePttSessionManager.floatingButtonDockedThreadId,
                LivePttSessionManager.isListenOnlyMode
            ) { tid, volDown, floatingPair, dockedTid, listenOnly ->
                listOf(tid, volDown, floatingPair, dockedTid, listenOnly)
            }
            val voiceCallFlow = combine(
                PrivateVoiceCallSessionManager.isVoiceCallActive,
                PrivateVoiceCallSessionManager.activeThreadId
            ) { voiceActive, voiceTid -> voiceActive to voiceTid }
            combine(appStateFlow, pttControlFlow, voiceCallFlow) { a, b, c -> Triple(a, b, c) }.collect {
                syncOverlaysNow()
            }
        }
    }

    private fun stopOverlayPolicyObserver() {
        overlayPolicyJob?.cancel()
        overlayPolicyJob = null
    }

    private fun syncOverlaysNow() = runCatching {
        val screenOffNow = computeIsScreenOff()
        if (isScreenOffFlow.value != screenOffNow) {
            isScreenOffFlow.value = screenOffNow
        }
        LivePttSessionManager.isDeviceScreenOff = screenOffNow
        val deviceLockedOrOff = computeIsDeviceLockedOrScreenOff()
        if (isDeviceLockedOrOffFlow.value != deviceLockedOrOff) {
            isDeviceLockedOrOffFlow.value = deviceLockedOrOff
        }
        val isLocked = VoxStageNotificationState.isLockScreenOpen ||
            LivePttSessionManager.isLockScreenOpen.value ||
            deviceLockedOrOff
        val tid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() } ?: currentThreadId
        val hasLiveThread = tid.isNotBlank() &&
            (LivePttSessionManager.isConnected.value ||
                LivePttSessionManager.isConnecting.value ||
                LivePttSessionManager.isReconnectingAudio.value)
        val canDraw = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

        if (isLocked) {
            removeFloatingBannerOverlay()
            removeFloatingVoiceCallBannerOverlay()
            removeFloatingOverlay()
            removeCloseConfirmOverlay()
            return
        }

        // Self-heal background flag if user unlocked straight from LockScreenPttActivity to the
        // main phone screen while MainActivity was already stopped.
        if (!VoxStageNotificationState.isMainActivityForeground &&
            !VoxStageNotificationState.isAppInForeground &&
            !LivePttSessionManager.isAppInBackground.value
        ) {
            LivePttSessionManager.syncBackgroundStateIfUnlockedAndNotForeground()
        }

        // Guardrail: Ensure all PTT overlay windows are cleaned up immediately when the PTT session ends.
        if (isPttModeFlow.value && !hasLiveThread) {
            removeCloseConfirmOverlay()
            removeFloatingOverlay()
            removeFloatingBannerOverlay()
        }

        val isInBackgroundNow = LivePttSessionManager.isAppInBackground.value &&
            !VoxStageNotificationState.isMainActivityForeground
        if (!isInBackgroundNow) {
            overlayDismissedByUserForBackgroundCycle = false
            removeCloseConfirmOverlay()
        }

        val activeVoiceTid = PrivateVoiceCallSessionManager.activeThreadId.value.orEmpty()
        val showVoiceCallBanner = !isPttModeFlow.value &&
            activeVoiceTid.isNotBlank() &&
            PrivateVoiceCallSessionManager.isVoiceCallActive.value &&
            isInBackgroundNow &&
            canDraw
        if (showVoiceCallBanner) {
            showOrUpdateFloatingVoiceCallBannerOverlay()
        } else {
            removeFloatingVoiceCallBannerOverlay()
        }

        val showBanner = LivePttSessionManager.shouldShowBackgroundLivePttBanner(
            isPttMode = isPttModeFlow.value,
            threadId = tid,
            isConnectedOrConnecting = hasLiveThread,
            isAppInBackground = isInBackgroundNow,
            isLockScreenOpen = LivePttSessionManager.isLockScreenOpen.value,
            isKeyguardOrScreenLocked = isLocked,
            canDrawOverlays = canDraw
        )
        if (showBanner) {
            showOrUpdateFloatingBannerOverlay()
        } else {
            removeFloatingBannerOverlay()
        }

        val bgFloatingBubbleEnabled =
            LivePttSessionManager.isBackgroundFloatingPttBubbleEnabled.value &&
                DirectMessageNotificationPrefs.isBackgroundFloatingPttBubbleEnabled(this)
        val showCircle = LivePttSessionManager.shouldShowSystemBackgroundFloatingPttBubble(
            isBackgroundFloatingBubbleEnabled = bgFloatingBubbleEnabled,
            canDrawOverlays = canDraw,
            isPttMode = isPttModeFlow.value,
            threadId = tid,
            isConnectedOrConnecting = hasLiveThread,
            isListenOnlyMode = LivePttSessionManager.isListenOnlyMode.value,
            isAppInBackground = isInBackgroundNow,
            isLockScreenOpen = LivePttSessionManager.isLockScreenOpen.value,
            isKeyguardOrScreenLocked = isLocked,
            isDismissedForCurrentBackgroundCycle = overlayDismissedByUserForBackgroundCycle
        )
        if (showCircle) {
            showOrUpdateFloatingOverlay()
        } else {
            removeFloatingOverlay()
        }
    }.onFailure { err ->
        Log.w(TAG, "syncOverlaysNow failed safely", err)
    }.let { Unit }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOrUpdateFloatingBannerOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            return
        }
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as? WindowManager).also {
            windowManager = it
        } ?: return

        val existingBanner = bannerRootView
        if (existingBanner != null) {
            if (!existingBanner.isAttachedToWindow) {
                removeFloatingBannerOverlay()
            } else {
                val activePeer = LivePttSessionManager.activePeerName.value.ifBlank { currentPeerName }
                bannerTitleView?.text = activePeer.ifBlank { "PTT Live" }
                ensureBackgroundVolumePttArmedForFloatingWindow()
                return
            }
        }

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()
        fun dpF(value: Float): Float = value * density
        val initialTheme = AppThemePreferences.getLastResolvedTheme(this)
        val initialLayout = AppLayoutPreferences.getLastResolvedLayout(this)
        val initialVox = initialTheme.extendedColors
        val initialPopup = initialLayout.popupStyle()
        val initialSurfaceAlpha = if (initialPopup.useGlassSurface) 0.90f else 0.96f
        val initialCornerPx = dpF(initialPopup.bannerCorner.value)
        bannerCurrentCornerPx = initialCornerPx

        val screenWidthPx = resources.displayMetrics.widthPixels
        val horizPadPx = dpF(initialPopup.bannerHorizontalPadding.value).toInt()
        val bannerWidthPx = (screenWidthPx - horizPadPx * 2).coerceAtMost(dp(520)).coerceAtLeast(dp(260))

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = initialCornerPx
            setColor(initialVox.activePillStart.copy(alpha = initialSurfaceAlpha).toArgb())
        }
        bannerCardBg = cardBg

        val cardBorderBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = initialCornerPx
            setColor(Color.TRANSPARENT)
            setStroke((1.5f * density).toInt().coerceAtLeast(2), SafetyEmerald.copy(alpha = 0.72f).toArgb())
        }
        bannerCardBorderBg = cardBorderBg

        val maxCompactCardHeightPx = dp(84)
        val maxExpandedBannerRootHeightPx = dp(280)
        val root = object : LinearLayout(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val capPx = if (isBannerVolumePanelOpen) maxExpandedBannerRootHeightPx else dp(92)
                val boundedH = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) {
                    MeasureSpec.makeMeasureSpec(capPx, MeasureSpec.AT_MOST)
                } else {
                    MeasureSpec.makeMeasureSpec(
                        minOf(MeasureSpec.getSize(heightMeasureSpec), capPx),
                        MeasureSpec.AT_MOST
                    )
                }
                super.onMeasure(widthMeasureSpec, boundedH)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            // Strictly non-focusable so this overlay never steals window focus or closes
            // the on-screen keyboard (IME) in VOX or any other foreground app.
            isFocusable = false
            isFocusableInTouchMode = false
        }

        val cardFrame = CompactBannerCardFrameLayout(this, maxCompactCardHeightPx).apply {
            background = cardBg
            foreground = cardBorderBg
            elevation = dpF(initialPopup.shadowElevation.value)
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, bannerCurrentCornerPx)
                }
            }
            clipToOutline = true
        }
        bannerCardFrame = cardFrame

        val cardColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val topAccentBar = View(this).apply {
            visibility = if (initialPopup.useTopAccentBar) View.VISIBLE else View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(SafetyEmerald.toArgb(), initialVox.signatureGradientEnd.toArgb())
            )
        }
        bannerTopAccentBar = topAccentBar
        cardColumn.addView(
            topAccentBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(3).coerceAtLeast(2)
            )
        )

        val railWidthPx = dpF(3.5f).toInt().coerceAtLeast(3)
        val bannerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                dp(8) + if (initialPopup.useLeftAccentRail) railWidthPx else 0,
                dp(4),
                dp(4) + if (initialPopup.useRightAccentRail) railWidthPx else 0,
                dp(4)
            )
        }
        bannerRowView = bannerRow
        cardColumn.addView(
            bannerRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        cardFrame.addView(
            cardColumn,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val leftAccentRail = View(this).apply {
            visibility = if (initialPopup.useLeftAccentRail) View.VISIBLE else View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(SafetyEmerald.toArgb(), initialVox.signatureGradientEnd.toArgb())
            )
        }
        bannerLeftAccentRail = leftAccentRail
        cardFrame.addView(
            leftAccentRail,
            FrameLayout.LayoutParams(
                railWidthPx,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.START
            )
        )

        val rightAccentRail = View(this).apply {
            visibility = if (initialPopup.useRightAccentRail) View.VISIBLE else View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(SafetyEmerald.toArgb(), initialVox.signatureGradientEnd.toArgb())
            )
        }
        bannerRightAccentRail = rightAccentRail
        cardFrame.addView(
            rightAccentRail,
            FrameLayout.LayoutParams(
                railWidthPx,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.END
            )
        )

        root.addView(
            cardFrame,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // Draggable / tappable / hold-to-talk body container (left of action buttons)
        val bodyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(6), dp(4), dp(6))
        }

        val leadBadgeBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(SafetyEmerald.copy(alpha = 0.22f).toArgb())
        }
        bannerLeadBadgeBg = leadBadgeBg
        val leadIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_ptt_radio)
            setColorFilter(SafetyEmerald.toArgb())
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = leadBadgeBg
            contentDescription = "Live push to talk banner"
        }
        bannerLeadIcon = leadIcon
        val leadStatusDotBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(SafetyEmerald.toArgb())
        }
        bannerLeadStatusDotBg = leadStatusDotBg
        val leadStatusDot = View(this).apply {
            background = leadStatusDotBg
        }
        val leadFrame = FrameLayout(this).apply {
            addView(
                leadIcon,
                FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER)
            )
            addView(
                leadStatusDot,
                FrameLayout.LayoutParams(dp(8), dp(8), Gravity.TOP or Gravity.END).apply {
                    topMargin = dp(2)
                    marginEnd = dp(2)
                }
            )
        }
        bodyContainer.addView(leadFrame, LinearLayout.LayoutParams(dp(34), dp(34)))

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = TextView(this).apply {
            text = LivePttSessionManager.activePeerName.value.ifBlank { currentPeerName }.ifBlank { "PTT Live" }
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        bannerTitleView = titleView
        val liveBadge = TextView(this).apply {
            text = "LIVE"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(5), dp(1), dp(5), dp(1))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(COLOR_LIVE_CORAL)
            }
            visibility = View.GONE
        }
        bannerLiveBadge = liveBadge
        val multiPttBadge = TextView(this).apply {
            text = ""
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(6), dp(1), dp(6), dp(1))
            maxLines = 1
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(VoiceCyan.copy(alpha = 0.24f).toArgb())
                setStroke(dp(1), VoiceCyan.copy(alpha = 0.65f).toArgb())
            }
            visibility = View.GONE
        }
        bannerMultiPttBadge = multiPttBadge
        titleRow.addView(
            titleView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        titleRow.addView(
            liveBadge,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(5) }
        )
        titleRow.addView(
            multiPttBadge,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(5) }
        )

        val subtitleView = TextView(this).apply {
            text = "PTT Live · Tap to open"
            setTextColor(0xC7FFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        bannerSubtitleView = subtitleView

        textColumn.addView(titleRow)
        textColumn.addView(subtitleView)
        bodyContainer.addView(
            textColumn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
        )
        bannerRow.addView(
            bodyContainer,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        // 0. Open Floating PTT button (opens floating PTT & disables Volume Down)
        val openPttBtn = TextView(this).apply {
            text = "PTT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(4), dp(6), dp(4))
            contentDescription = "Open floating PTT button and disable Volume Down"
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(0x3800D2FF)
                setStroke(dp(1), 0xB800D2FF.toInt())
            }
            setOnClickListener {
                triggerShortHaptic()
                overlayDismissedByUserForBackgroundCycle = false
                if (LivePttSessionManager.isAppInBackground.value) {
                    syncOverlaysNow()
                } else {
                    LivePttSessionManager.openFloatingPttAndDisableVolumeDown(this@PrivateCallForegroundService)
                }
            }
        }
        bannerOpenPttBtn = openPttBtn
        bannerRow.addView(
            openPttBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(28)
            ).apply { marginStart = dp(3) }
        )

        // 1. Add user to PTT session (+)
        val addUserBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_add_user)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(5), dp(5), dp(5), dp(5))
            contentDescription = "Add user to PTT session"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x3810B981)
            }
            setOnClickListener {
                triggerShortHaptic()
                val tid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                    ?: currentThreadId
                val addIntent = Intent(this@PrivateCallForegroundService, MainActivity::class.java).apply {
                    this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    if (tid.isNotBlank()) {
                        putExtra(EXTRA_ADD_USER_PTT_THREAD_ID, tid)
                    }
                }
                runCatching { startActivity(addIntent) }
            }
        }
        bannerAddUserBtn = addUserBtn
        bannerRow.addView(
            addUserBtn,
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(3) }
        )

        // 1b. Phone Volume control ("V" icon)
        val volumeBtnBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0x3800D2FF)
            setStroke(dp(1), 0xB800D2FF.toInt())
        }
        val volumeBtn = TextView(this).apply {
            text = "V"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            contentDescription = "Change phone volume"
            background = volumeBtnBg
        }
        bannerVolumeBtn = volumeBtn
        bannerRow.addView(
            volumeBtn,
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(3) }
        )

        // 2. Speaker / Audio output toggle
        val speakerBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_speaker_on)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(5), dp(5), dp(5), dp(5))
            contentDescription = "Toggle speaker output"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_STANDBY_EMERALD)
            }
            setOnClickListener {
                triggerShortHaptic()
                AudioOutputRouteManager.cycleRoute(this@PrivateCallForegroundService)
            }
        }
        bannerSpeakerBtn = speakerBtn
        bannerRow.addView(
            speakerBtn,
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(3) }
        )

        // 3. Mute toggle
        val muteBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_volume_unmuted)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(5), dp(5), dp(5), dp(5))
            contentDescription = "Mute or unmute PTT audio"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x24FFFFFF)
            }
            setOnClickListener {
                triggerShortHaptic()
                val currentlyMuted = LivePttSessionManager.isPttSilentMode.value ||
                    LivePttSessionManager.threadDndActiveForMe.value
                LivePttSessionManager.setPttSilentMode(this@PrivateCallForegroundService, !currentlyMuted)
            }
        }
        bannerMuteBtn = muteBtn
        bannerRow.addView(
            muteBtn,
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(3) }
        )

        // 4. Hang Up button
        val hangUpBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_call_end)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(5), dp(5), dp(5), dp(5))
            contentDescription = "Hang up Live PTT"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_LIVE_CORAL)
            }
            setOnClickListener {
                triggerShortHaptic()
                val tid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                    ?: currentThreadId
                LivePttSessionManager.endPttSessionAndDisableInThread(
                    context = this@PrivateCallForegroundService,
                    threadId = tid.ifBlank { null },
                    disconnectAllDmThreads = false,
                    notifyDmUsers = true
                )
            }
        }
        bannerRow.addView(
            hangUpBtn,
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(3) }
        )

        // Expandable inline Phone Volume Control Panel (toggled by the "V" icon)
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        var useCallStream = true
        var updatingSeekBarFromCode = false

        fun activeStream(): Int = if (useCallStream) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
        fun streamMin(stream: Int): Int = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                audioManager?.getStreamMinVolume(stream) ?: 0
            } else {
                0
            }
        }.getOrDefault(0)
        fun streamMax(stream: Int): Int = (audioManager?.getStreamMaxVolume(stream) ?: 15).coerceAtLeast(1)

        val initialVolumePanelBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpF(initialPopup.menuCorner.value)
            setColor(initialPopup.surfaceColor(initialVox).toArgb())
            setStroke(dp(1), VoiceCyan.copy(alpha = if (initialPopup.useGlassSurface) 0.48f else 0.38f).toArgb())
        }
        bannerVolumePanelBg = initialVolumePanelBg
        val volumePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            elevation = dpF(initialPopup.shadowElevation.value)
            background = initialVolumePanelBg
            visibility = View.GONE
        }

        val volHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val initialOnSurfaceColor = initialTheme.colorScheme.onSurface.toArgb()
        val initialOnSurfaceVariantColor = initialTheme.colorScheme.onSurfaceVariant.toArgb()
        val volTitleView = TextView(this).apply {
            text = "Call & PTT Volume"
            setTextColor(initialOnSurfaceColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = Typeface.DEFAULT_BOLD
        }
        bannerVolumeTitleView = volTitleView
        val volCloseBtn = TextView(this).apply {
            text = "✕"
            setTextColor(initialOnSurfaceVariantColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            contentDescription = "Close volume controls"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(initialVox.iconCircleContainer.toArgb())
            }
        }
        bannerVolumeCloseBtn = volCloseBtn
        volHeaderRow.addView(
            volTitleView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        volHeaderRow.addView(volCloseBtn, LinearLayout.LayoutParams(dp(28), dp(28)))
        volumePanel.addView(
            volHeaderRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val streamRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun makeChipBg(selected: Boolean): GradientDrawable {
            val activeTheme = AppThemePreferences.getLastResolvedTheme(this@PrivateCallForegroundService)
            val activeVox = activeTheme.extendedColors
            return GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(if (selected) VoiceCyan.toArgb() else activeVox.iconCircleContainer.toArgb())
                setStroke(dp(1), if (selected) VoiceCyan.toArgb() else activeVox.cardBorder.toArgb())
            }
        }
        val callChip = TextView(this).apply {
            text = "Call / PTT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = makeChipBg(true)
        }
        val mediaChip = TextView(this).apply {
            text = "Media"
            setTextColor(initialOnSurfaceColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = makeChipBg(false)
        }
        val systemSlidersBtn = TextView(this).apply {
            text = "Phone Sliders"
            setTextColor(VoiceCyan.toArgb())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999).toFloat()
                setColor(VoiceCyan.copy(alpha = 0.16f).toArgb())
                setStroke(dp(1), VoiceCyan.copy(alpha = 0.55f).toArgb())
            }
            contentDescription = "Open Android phone volume sliders"
        }
        streamRow.addView(callChip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        streamRow.addView(
            mediaChip,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                .apply { marginStart = dp(6) }
        )
        streamRow.addView(
            View(this),
            LinearLayout.LayoutParams(0, 1, 1f)
        )
        streamRow.addView(systemSlidersBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        volumePanel.addView(
            streamRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        val sliderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val minusBtn = TextView(this).apply {
            text = "−"
            setTextColor(initialOnSurfaceColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            contentDescription = "Volume down"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(initialVox.iconCircleContainer.toArgb())
            }
        }
        val seekBar = SeekBar(this).apply {
            max = 15
            progress = 8
            thumbTintList = android.content.res.ColorStateList.valueOf(VoiceCyan.toArgb())
            progressTintList = android.content.res.ColorStateList.valueOf(VoiceCyan.toArgb())
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(initialVox.cardBorder.toArgb())
        }
        val plusBtn = TextView(this).apply {
            text = "+"
            setTextColor(initialOnSurfaceColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            contentDescription = "Volume up"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(initialVox.iconCircleContainer.toArgb())
            }
        }
        sliderRow.addView(minusBtn, LinearLayout.LayoutParams(dp(34), dp(34)))
        sliderRow.addView(
            seekBar,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
                marginEnd = dp(6)
            }
        )
        sliderRow.addView(plusBtn, LinearLayout.LayoutParams(dp(34), dp(34)))
        volumePanel.addView(
            sliderRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        val presetsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun makePresetButton(label: String): TextView = TextView(this).apply {
            text = label
            setTextColor(initialOnSurfaceColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(initialVox.iconCircleContainer.toArgb())
                setStroke(dp(1), initialVox.cardBorder.toArgb())
            }
        }
        val lowPresetBtn = makePresetButton("Low")
        val midPresetBtn = makePresetButton("50%")
        val maxPresetBtn = makePresetButton("Max")
        presetsRow.addView(lowPresetBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        presetsRow.addView(
            midPresetBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) }
        )
        presetsRow.addView(
            maxPresetBtn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6) }
        )
        volumePanel.addView(
            presetsRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        )

        fun refreshVolumeUiFromSystem() {
            val stream = activeStream()
            val minV = streamMin(stream)
            val maxV = streamMax(stream)
            val curV = runCatching { audioManager?.getStreamVolume(stream) }.getOrNull() ?: ((minV + maxV) / 2)
            val span = (maxV - minV).coerceAtLeast(1)
            val pct = (((curV - minV) * 100f) / span.toFloat()).toInt().coerceIn(0, 100)
            volTitleView.text = if (useCallStream) "Call & PTT Volume ($pct%)" else "Media Volume ($pct%)"
            val onSurf = AppThemePreferences.getLastResolvedTheme(this@PrivateCallForegroundService)
                .colorScheme.onSurface.toArgb()
            callChip.background = makeChipBg(useCallStream)
            callChip.setTextColor(if (useCallStream) Color.WHITE else onSurf)
            mediaChip.background = makeChipBg(!useCallStream)
            mediaChip.setTextColor(if (!useCallStream) Color.WHITE else onSurf)
            updatingSeekBarFromCode = true
            seekBar.max = span
            seekBar.progress = (curV - minV).coerceIn(0, span)
            updatingSeekBarFromCode = false
        }

        fun applyOverlayVolume(targetVol: Int) {
            val stream = activeStream()
            val minV = streamMin(stream)
            val maxV = streamMax(stream)
            val clamped = targetVol.coerceIn(minV, maxV)
            runCatching { audioManager?.setStreamVolume(stream, clamped, 0) }
            refreshVolumeUiFromSystem()
        }

        callChip.setOnClickListener {
            triggerShortHaptic()
            useCallStream = true
            refreshVolumeUiFromSystem()
        }
        mediaChip.setOnClickListener {
            triggerShortHaptic()
            useCallStream = false
            refreshVolumeUiFromSystem()
        }
        systemSlidersBtn.setOnClickListener {
            triggerShortHaptic()
            runCatching {
                audioManager?.adjustStreamVolume(
                    activeStream(),
                    AudioManager.ADJUST_SAME,
                    AudioManager.FLAG_SHOW_UI
                )
            }
        }
        minusBtn.setOnClickListener {
            triggerShortHaptic()
            val stream = activeStream()
            val cur = runCatching { audioManager?.getStreamVolume(stream) }.getOrNull() ?: streamMin(stream)
            applyOverlayVolume(cur - 1)
        }
        plusBtn.setOnClickListener {
            triggerShortHaptic()
            val stream = activeStream()
            val cur = runCatching { audioManager?.getStreamVolume(stream) }.getOrNull() ?: streamMin(stream)
            applyOverlayVolume(cur + 1)
        }
        lowPresetBtn.setOnClickListener {
            triggerShortHaptic()
            applyOverlayVolume(streamMin(activeStream()))
        }
        midPresetBtn.setOnClickListener {
            triggerShortHaptic()
            val s = activeStream()
            applyOverlayVolume((streamMin(s) + streamMax(s)) / 2)
        }
        maxPresetBtn.setOnClickListener {
            triggerShortHaptic()
            applyOverlayVolume(streamMax(activeStream()))
        }
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser || updatingSeekBarFromCode) return
                val stream = activeStream()
                val target = streamMin(stream) + progress
                runCatching { audioManager?.setStreamVolume(stream, target, 0) }
                val span = (streamMax(stream) - streamMin(stream)).coerceAtLeast(1)
                val pct = ((progress * 100f) / span.toFloat()).toInt().coerceIn(0, 100)
                volTitleView.text = if (useCallStream) "Call & PTT Volume ($pct%)" else "Media Volume ($pct%)"
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {
                refreshVolumeUiFromSystem()
            }
        })

        bannerVolumePanel = volumePanel
        root.addView(
            volumePanel,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )

        fun setBannerVolumePanelOpen(open: Boolean) {
            isBannerVolumePanelOpen = open
            volumePanel.visibility = if (open) View.VISIBLE else View.GONE
            volumeBtnBg.setColor(if (open) 0xFF00D2FF.toInt() else 0x3800D2FF)
            volumeBtnBg.setStroke(dp(1), if (open) 0xCCFFFFFF.toInt() else 0xB800D2FF.toInt())
            LivePttSessionManager.setVolumeAdjustPanelOpen("overlay_banner_volume_panel", open)
            if (open) {
                refreshVolumeUiFromSystem()
            }
            bannerLayoutParams?.let { lp ->
                runCatching { wm.updateViewLayout(root, lp) }
            }
        }

        volumeBtn.setOnClickListener {
            triggerShortHaptic()
            setBannerVolumePanelOpen(!isBannerVolumePanelOpen)
        }
        volCloseBtn.setOnClickListener {
            triggerShortHaptic()
            setBannerVolumePanelOpen(false)
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val defaultX = ((screenWidthPx - bannerWidthPx) / 2).coerceAtLeast(0)
        val params = WindowManager.LayoutParams(
            bannerWidthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            computeBannerOverlayFlags(),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (bannerSavedX ?: defaultX).coerceIn(0, (screenWidthPx - bannerWidthPx).coerceAtLeast(0))
            y = (bannerSavedY ?: dp(46)).coerceAtLeast(dp(16))
        }

        val dragThresholdPx = dp(12)
        val screenHeightPx = resources.displayMetrics.heightPixels
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        var holdStarted = false

        bodyContainer.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    holdStarted = false
                    bannerHoldRunnable?.let { mainHandler.removeCallbacks(it) }
                    val canHold = !LivePttSessionManager.isListenOnlyMode.value
                    if (canHold) {
                        val runnable = Runnable {
                            if (!isDragging && bannerRootView != null) {
                                holdStarted = true
                                isBannerHoldingTx = true
                                triggerShortHaptic()
                                val tid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                                    ?: currentThreadId
                                val peer = LivePttSessionManager.activePeerName.value.ifBlank { currentPeerName }
                                LivePttSessionManager.setTransmitting(
                                    context = this@PrivateCallForegroundService,
                                    transmitting = true,
                                    threadId = tid,
                                    peerName = peer
                                )
                            }
                        }
                        bannerHoldRunnable = runnable
                        mainHandler.postDelayed(runnable, 170L)
                    }
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (!isDragging && !holdStarted && (abs(dx) > dragThresholdPx || abs(dy) > dragThresholdPx)) {
                        isDragging = true
                        bannerHoldRunnable?.let { mainHandler.removeCallbacks(it) }
                        bannerHoldRunnable = null
                    }
                    if (isDragging) {
                        val maxX = (screenWidthPx - bannerWidthPx).coerceAtLeast(0)
                        val maxY = (screenHeightPx - dp(72)).coerceAtLeast(dp(48))
                        params.x = (initialX + dx).coerceIn(0, maxX)
                        params.y = (initialY + dy).coerceIn(dp(16), maxY)
                        bannerSavedX = params.x
                        bannerSavedY = params.y
                        runCatching { wm.updateViewLayout(root, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    bannerHoldRunnable?.let { mainHandler.removeCallbacks(it) }
                    bannerHoldRunnable = null
                    if (holdStarted) {
                        holdStarted = false
                        isBannerHoldingTx = false
                        val tid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                            ?: currentThreadId
                        val peer = LivePttSessionManager.activePeerName.value.ifBlank { currentPeerName }
                        LivePttSessionManager.setTransmitting(
                            context = this@PrivateCallForegroundService,
                            transmitting = false,
                            threadId = tid,
                            peerName = peer
                        )
                    } else if (!isDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                        val tid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                            ?: currentThreadId
                        val openIntent = Intent(this@PrivateCallForegroundService, MainActivity::class.java).apply {
                            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP
                            if (tid.isNotBlank()) {
                                putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, tid)
                            }
                        }
                        runCatching { startActivity(openIntent) }
                    }
                    isDragging = false
                    true
                }

                else -> false
            }
        }

        try {
            wm.addView(root, params)
            bannerRootView = root
            bannerLayoutParams = params
            startObservingBannerVisualState()
            ensureBackgroundVolumePttArmedForFloatingWindow()
        } catch (err: Exception) {
            Log.w(TAG, "Unable to attach background Live PTT banner overlay", err)
        }
    }

    private fun ensureImeProbeAttachedIfPermitted() {
        if (imeProbeView != null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            return
        }
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as? WindowManager).also {
            windowManager = it
        } ?: return
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        attachImeProbeOverlay(wm, overlayType)
    }

    private fun attachImeProbeOverlay(wm: WindowManager, overlayType: Int) {
        if (imeProbeView != null) return
        val density = resources.displayMetrics.density
        val minImeHeightPx = (80f * density).toInt().coerceAtLeast(120)
        val probe = View(this).apply {
            isClickable = false
            isFocusable = false
            isFocusableInTouchMode = false
        }
        val probeParams = WindowManager.LayoutParams(
            1,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            @Suppress("DEPRECATION")
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        fun evaluateImeOpen(view: View): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val rootInsets = view.rootWindowInsets
                if (rootInsets != null) {
                    val compat = WindowInsetsCompat.toWindowInsetsCompat(rootInsets, view)
                    val imeBottom = compat.getInsets(WindowInsetsCompat.Type.ime()).bottom
                    if (compat.isVisible(WindowInsetsCompat.Type.ime()) || imeBottom > minImeHeightPx) {
                        return true
                    }
                }
            }
            val visibleFrame = Rect()
            view.getWindowVisibleDisplayFrame(visibleFrame)
            val screenHeight = resources.displayMetrics.heightPixels
            val obscuredHeight = screenHeight - visibleFrame.bottom
            return obscuredHeight > (screenHeight * 0.16f).toInt().coerceAtLeast(minImeHeightPx)
        }

        ViewCompat.setOnApplyWindowInsetsListener(probe) { v, insets ->
            val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val isOpen = insets.isVisible(WindowInsetsCompat.Type.ime()) ||
                imeBottom > minImeHeightPx ||
                evaluateImeOpen(v)
            updateSystemKeyboardVisibility(isOpen)
            insets
        }
        val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
            runCatching {
                updateSystemKeyboardVisibility(evaluateImeOpen(probe))
            }
        }
        probe.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        runCatching {
            wm.addView(probe, probeParams)
            imeProbeView = probe
            imeProbeGlobalLayoutListener = layoutListener
        }.onFailure { err ->
            runCatching { probe.viewTreeObserver.removeOnGlobalLayoutListener(layoutListener) }
            Log.w(TAG, "Unable to attach IME visibility probe overlay", err)
        }
    }

    private fun removeImeProbeOverlay() {
        val probe = imeProbeView
        val listener = imeProbeGlobalLayoutListener
        imeProbeView = null
        imeProbeGlobalLayoutListener = null
        if (probe != null) {
            if (listener != null) {
                runCatching { probe.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
            }
            runCatching { ViewCompat.setOnApplyWindowInsetsListener(probe, null) }
            runCatching { windowManager?.removeView(probe) }
        }
        if (isSystemKeyboardOpenFlow.value) {
            isSystemKeyboardOpenFlow.value = false
        }
    }

    private fun updateSystemKeyboardVisibility(isOpen: Boolean) {
        if (isSystemKeyboardOpenFlow.value == isOpen) return
        isSystemKeyboardOpenFlow.value = isOpen
        if (isOpen) {
            // Soft keyboard opened in another app: immediately stop any active Volume Down hold
            // so background PTT interception releases cleanly while typing.
            if (isBackgroundVolumeDownPttHeld) {
                releaseBackgroundVolumeDownPttIfHeld()
            }
        } else {
            // Soft keyboard closed: re-arm MediaSession background Volume Down PTT if still eligible.
            ensureBackgroundVolumePttArmedForFloatingWindow()
        }
    }

    private fun computeBannerOverlayFlags(): Int {
        // Always include FLAG_NOT_FOCUSABLE so overlays never steal window focus, never clear
        // EditText focus, and never interfere with InputMethodManager / soft keyboards in other apps.
        return WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    }

    private fun startObservingBannerVisualState() {
        bannerStateJob?.cancel()
        bannerStateJob = serviceScope.launch {
            val effectiveSilentFlow = combine(
                LivePttSessionManager.isPttSilentMode,
                LivePttSessionManager.threadDndActiveForMe
            ) { silent, threadDnd -> silent || threadDnd }
            val streamA = combine(
                LivePttSessionManager.isTransmitting,
                LivePttSessionManager.remoteSpeakingName,
                effectiveSilentFlow,
                LivePttSessionManager.isVolumeDownPttEnabled
            ) { tx, speaker, silent, volDown ->
                arrayOf<Any?>(tx, speaker, silent, volDown)
            }
            val streamB = combine(
                LivePttSessionManager.isListenOnlyMode,
                LivePttSessionManager.activePeerName,
                AudioOutputRouteManager.currentRoute,
                LivePttSessionManager.activePttTheme
            ) { listenOnly, peer, route, theme ->
                arrayOf<Any?>(listenOnly, peer, route, theme)
            }
            val soloAlwaysPttFlow = combine(
                LivePttSessionManager.isSoloInActivePttSession,
                LivePttSessionManager.activeThreadId,
                LivePttSessionManager.alwaysPttThreadIds
            ) { isSolo, activeTid, alwaysIds ->
                isSolo && !activeTid.isNullOrBlank() && activeTid in alwaysIds
            }
            val extraFlagsFlow = combine(
                soloAlwaysPttFlow,
                isSystemKeyboardOpenFlow,
                LivePttSessionManager.isReconnectingAudio,
                LivePttSessionManager.activePttSessions
            ) { isSoloAlwaysPtt, keyboardOpen, reconnectingAudio, sessions ->
                val secondarySpeaker = sessions.firstOrNull {
                    !it.isPrimary && !it.remoteSpeakerName.isNullOrBlank()
                }
                val secondaryLabel = secondarySpeaker?.let {
                    "${it.remoteSpeakerName} talking (${it.peerName})"
                }
                arrayOf<Any?>(isSoloAlwaysPtt, keyboardOpen, reconnectingAudio, sessions.size, secondaryLabel)
            }
            val appearanceFlow = combine(
                AppThemePreferences.resolvedTheme,
                AppLayoutPreferences.resolvedLayout
            ) { themeOpt, layoutOpt ->
                (themeOpt ?: AppThemePreferences.getLastResolvedTheme(this@PrivateCallForegroundService)) to
                    (layoutOpt ?: AppLayoutPreferences.getLastResolvedLayout(this@PrivateCallForegroundService))
            }
            combine(streamA, streamB, extraFlagsFlow, appearanceFlow) { a, b, extra, (appTheme, appLayout) ->
                BannerVisualState(
                    transmitting = a[0] as Boolean,
                    remoteSpeaker = a[1] as String?,
                    silent = a[2] as Boolean,
                    volumeDownEnabled = a[3] as Boolean,
                    listenOnly = b[0] as Boolean,
                    peerName = b[1] as String,
                    audioRoute = b[2] as AudioOutputRoute,
                    pttTheme = b[3] as com.example.data.PttThemeStyle,
                    isSoloAlwaysPtt = extra[0] as Boolean,
                    isKeyboardOpen = extra[1] as Boolean,
                    isReconnectingAudio = extra[2] as Boolean,
                    appTheme = appTheme,
                    appLayout = appLayout,
                    multiPttCount = extra[3] as Int,
                    secondarySpeakerLabel = extra[4] as String?
                )
            }.collect { state ->
                val density = resources.displayMetrics.density
                fun dpF(v: Float): Float = v * density
                val vox = state.appTheme.extendedColors
                val scheme = state.appTheme.colorScheme
                val popup = state.appLayout.popupStyle()

                val isSpeakingOrLive = state.transmitting ||
                    !state.remoteSpeaker.isNullOrBlank() ||
                    !state.secondarySpeakerLabel.isNullOrBlank()

                // Exact 1:1 visual parity with in-app PersistentActiveSessionPill
                val accentCompose = if (isSpeakingOrLive) vox.signatureGradientEnd else SafetyEmerald
                val accentColor = accentCompose.toArgb()
                val sigEndColor = vox.signatureGradientEnd.toArgb()
                val surfaceAlpha = if (popup.useGlassSurface) 0.90f else 0.96f
                val containerCompose = if (state.transmitting) {
                    ComposeColor(0xFF281236)
                } else {
                    vox.activePillStart
                }
                val containerColor = containerCompose.copy(alpha = surfaceAlpha).toArgb()
                val borderAlpha = if (isSpeakingOrLive) 1f else 0.72f
                val borderColor = accentCompose.copy(alpha = borderAlpha).toArgb()
                val strokePx = ((if (state.transmitting) 2f else 1.5f) * density).toInt().coerceAtLeast(2)
                val cornerPx = dpF(popup.bannerCorner.value)

                if (bannerCurrentCornerPx != cornerPx) {
                    bannerCurrentCornerPx = cornerPx
                    bannerCardFrame?.invalidateOutline()
                }
                bannerCardFrame?.elevation = dpF(popup.shadowElevation.value)
                bannerCardBg?.apply {
                    cornerRadius = cornerPx
                    setColor(containerColor)
                }
                bannerCardBorderBg?.apply {
                    cornerRadius = cornerPx
                    setColor(Color.TRANSPARENT)
                    setStroke(strokePx, borderColor)
                }

                // Layout accent chrome matching VoxLayoutAccentFrame
                val railWidthPx = dpF(3.5f).toInt().coerceAtLeast(3)
                bannerTopAccentBar?.apply {
                    visibility = if (popup.useTopAccentBar) View.VISIBLE else View.GONE
                    background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(accentColor, sigEndColor)
                    )
                }
                bannerLeftAccentRail?.apply {
                    visibility = if (popup.useLeftAccentRail) View.VISIBLE else View.GONE
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(accentColor, sigEndColor)
                    )
                }
                bannerRightAccentRail?.apply {
                    visibility = if (popup.useRightAccentRail) View.VISIBLE else View.GONE
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(accentColor, sigEndColor)
                    )
                }
                bannerRowView?.setPadding(
                    dpF(8f).toInt() + if (popup.useLeftAccentRail) railWidthPx else 0,
                    dpF(4f).toInt(),
                    dpF(4f).toInt() + if (popup.useRightAccentRail) railWidthPx else 0,
                    dpF(4f).toInt()
                )

                // Keep expandable volume panel aligned with the active theme/layout
                bannerVolumePanelBg?.apply {
                    cornerRadius = dpF(popup.menuCorner.value)
                    setColor(popup.surfaceColor(vox).toArgb())
                    setStroke(
                        dpF(1f).toInt().coerceAtLeast(1),
                        VoiceCyan.copy(alpha = if (popup.useGlassSurface) 0.48f else 0.38f).toArgb()
                    )
                }
                bannerVolumePanel?.elevation = dpF(popup.shadowElevation.value)
                bannerVolumeTitleView?.setTextColor(scheme.onSurface.toArgb())
                bannerVolumeCloseBtn?.apply {
                    setTextColor(scheme.onSurfaceVariant.toArgb())
                    (background as? GradientDrawable)?.setColor(vox.iconCircleContainer.toArgb())
                }

                // Update banner width if layout horizontal padding changed
                val screenWidthPx = resources.displayMetrics.widthPixels
                val horizPadPx = dpF(popup.bannerHorizontalPadding.value).toInt()
                val desiredWidthPx = (screenWidthPx - horizPadPx * 2)
                    .coerceAtMost(dpF(520f).toInt())
                    .coerceAtLeast(dpF(260f).toInt())
                val lp = bannerLayoutParams
                val rootV = bannerRootView
                if (lp != null && rootV != null && rootV.isAttachedToWindow && lp.width != desiredWidthPx) {
                    lp.width = desiredWidthPx
                    lp.x = lp.x.coerceIn(0, (screenWidthPx - desiredWidthPx).coerceAtLeast(0))
                    runCatching { windowManager?.updateViewLayout(rootV, lp) }
                }

                bannerLeadBadgeBg?.setColor(
                    accentCompose.copy(alpha = if (state.transmitting) 0.34f else 0.22f).toArgb()
                )
                bannerLeadStatusDotBg?.setColor(accentColor)
                bannerLeadIcon?.apply {
                    setImageResource(
                        if (state.transmitting) R.drawable.ic_overlay_mic else R.drawable.ic_overlay_ptt_radio
                    )
                    setColorFilter(accentColor)
                }
                bannerTitleView?.text = state.peerName.ifBlank { currentPeerName }.ifBlank { "PTT Live" }
                bannerLiveBadge?.visibility = if (state.transmitting) View.VISIBLE else View.GONE
                bannerMultiPttBadge?.apply {
                    if (state.multiPttCount > 1) {
                        text = "${state.multiPttCount} PTT ⇄"
                        visibility = View.VISIBLE
                    } else {
                        visibility = View.GONE
                    }
                }

                bannerOpenPttBtn?.apply {
                    visibility = if (state.listenOnly) View.GONE else View.VISIBLE
                    (background as? GradientDrawable)?.apply {
                        val isFloatingOpen = !overlayDismissedByUserForBackgroundCycle &&
                            (floatingRootView != null || !state.volumeDownEnabled)
                        setColor(if (isFloatingOpen) COLOR_INCOMING_BLUE else 0x3800D2FF)
                        setStroke(
                            (1f * density).toInt().coerceAtLeast(1),
                            if (isFloatingOpen) 0x8CFFFFFF.toInt() else 0xB800D2FF.toInt()
                        )
                    }
                }

                bannerSubtitleView?.apply {
                    text = when {
                        state.isReconnectingAudio -> "Reconnecting audio…"
                        state.transmitting -> "LIVE TRANSMITTING · Release to stop"
                        !state.remoteSpeaker.isNullOrBlank() ->
                            "${state.remoteSpeaker} talking · ${if (!state.volumeDownEnabled && !state.listenOnly) "Hold to talk" else "Tap to open"}"
                        !state.secondarySpeakerLabel.isNullOrBlank() -> state.secondarySpeakerLabel
                        state.isSoloAlwaysPtt -> "Always PTT · Standby (alone) · Vol- released"
                        state.silent ->
                            "Muted · ${if (!state.volumeDownEnabled && !state.listenOnly) "Hold to talk" else "Tap to open"}"
                        state.listenOnly -> "Listening live · Tap to open"
                        state.multiPttCount > 1 -> "Multi-PTT (${state.multiPttCount} live) · Tap to open"
                        !state.volumeDownEnabled -> "PTT Live · Hold to talk · Tap to open"
                        else -> "PTT Live · Vol Down · Tap to open"
                    }
                    setTextColor(if (state.transmitting) 0xFFFFB3C1.toInt() else 0xC7FFFFFF.toInt())
                }

                bannerSpeakerBtn?.apply {
                    val stroke1Px = (1f * density).toInt().coerceAtLeast(1)
                    when (state.audioRoute) {
                        AudioOutputRoute.SPEAKER -> {
                            setImageResource(R.drawable.ic_overlay_speaker_on)
                            setColorFilter(Color.WHITE)
                            (background as? GradientDrawable)?.apply {
                                setColor(COLOR_STANDBY_EMERALD)
                                setStroke(0, Color.TRANSPARENT)
                            }
                            contentDescription = "Audio output: Loudspeaker. Tap to switch"
                        }
                        AudioOutputRoute.EARPIECE -> {
                            setImageResource(R.drawable.ic_overlay_earpiece)
                            setColorFilter(Color.WHITE)
                            (background as? GradientDrawable)?.apply {
                                setColor(0x38FFFFFF)
                                setStroke(stroke1Px, 0x73FFFFFF)
                            }
                            contentDescription = "Audio output: Earpiece. Tap to switch"
                        }
                        AudioOutputRoute.BLUETOOTH -> {
                            setImageResource(R.drawable.ic_overlay_bluetooth)
                            setColorFilter(scheme.onPrimary.toArgb())
                            (background as? GradientDrawable)?.apply {
                                setColor(scheme.primary.toArgb())
                                setStroke(0, Color.TRANSPARENT)
                            }
                            contentDescription = "Audio output: Bluetooth. Tap to switch"
                        }
                    }
                }

                bannerMuteBtn?.apply {
                    if (state.silent) {
                        setImageResource(R.drawable.ic_overlay_volume_off)
                        setColorFilter(0xFFF59E0B.toInt())
                        (background as? GradientDrawable)?.setColor(0x47F59E0B)
                        contentDescription = "Unmute PTT audio"
                    } else {
                        setImageResource(R.drawable.ic_overlay_volume_unmuted)
                        setColorFilter(Color.WHITE)
                        (background as? GradientDrawable)?.setColor(0x24FFFFFF)
                        contentDescription = "Mute PTT audio"
                    }
                }
            }
        }
    }

    private data class BannerVisualState(
        val transmitting: Boolean,
        val remoteSpeaker: String?,
        val silent: Boolean,
        val volumeDownEnabled: Boolean,
        val listenOnly: Boolean,
        val peerName: String,
        val audioRoute: AudioOutputRoute,
        val pttTheme: com.example.data.PttThemeStyle,
        val isSoloAlwaysPtt: Boolean = false,
        val isKeyboardOpen: Boolean = false,
        val isReconnectingAudio: Boolean = false,
        val appTheme: AppThemeOption = AppThemeOption.PURE_WHITE_BLUE,
        val appLayout: AppLayoutOption = AppLayoutOption.FLOATING_PILL,
        val multiPttCount: Int = 1,
        val secondarySpeakerLabel: String? = null
    )

    private fun removeFloatingBannerOverlay() {
        bannerHoldRunnable?.let { mainHandler.removeCallbacks(it) }
        bannerHoldRunnable = null
        if (isBannerHoldingTx) {
            isBannerHoldingTx = false
            LivePttSessionManager.setTransmitting(this, false)
        }
        if (isBannerVolumePanelOpen) {
            isBannerVolumePanelOpen = false
            LivePttSessionManager.setVolumeAdjustPanelOpen("overlay_banner_volume_panel", false)
        }
        bannerStateJob?.cancel()
        bannerStateJob = null
        val root = bannerRootView
        bannerRootView = null
        bannerLayoutParams = null
        bannerCardFrame = null
        bannerRowView = null
        bannerTopAccentBar = null
        bannerLeftAccentRail = null
        bannerRightAccentRail = null
        bannerCardBorderBg = null
        bannerLeadIcon = null
        bannerLeadBadgeBg = null
        bannerLeadStatusDotBg = null
        bannerTitleView = null
        bannerLiveBadge = null
        bannerMultiPttBadge = null
        bannerSubtitleView = null
        bannerOpenPttBtn = null
        bannerAddUserBtn = null
        bannerVolumeBtn = null
        bannerVolumePanel = null
        bannerVolumePanelBg = null
        bannerVolumeTitleView = null
        bannerVolumeCloseBtn = null
        bannerSpeakerBtn = null
        bannerMuteBtn = null
        bannerCardBg = null
        if (root != null) {
            runCatching { windowManager?.removeView(root) }
        }
    }

    /**
     * Bounded compact FrameLayout for WindowManager overlay banners.
     * Prevents Android's FrameLayout + View(MATCH_PARENT) + WindowManager(WRAP_CONTENT) layout
     * inflation bug where decorative children (accent rails/borders) receive AT_MOST(screenHeight)
     * and measure to full screen height via View.getDefaultSize(), causing the banner overlay to
     * expand across the entire screen and block touches.
     */
    private class CompactBannerCardFrameLayout(
        context: Context,
        private val maxHeightPx: Int
    ) : FrameLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val contentChild = if (childCount > 0) getChildAt(0) else null
            if (contentChild == null) {
                setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), 0)
                return
            }
            val availWidth = MeasureSpec.getSize(widthMeasureSpec)
            val rawHeightMode = MeasureSpec.getMode(heightMeasureSpec)
            val rawHeightSize = MeasureSpec.getSize(heightMeasureSpec)
            val boundedMaxHeight = if (rawHeightMode == MeasureSpec.UNSPECIFIED) {
                maxHeightPx
            } else {
                minOf(rawHeightSize, maxHeightPx)
            }
            val contentHeightSpec = MeasureSpec.makeMeasureSpec(boundedMaxHeight, MeasureSpec.AT_MOST)
            measureChildWithMargins(contentChild, widthMeasureSpec, 0, contentHeightSpec, 0)
            val finalHeight = (contentChild.measuredHeight + paddingTop + paddingBottom)
                .coerceAtMost(boundedMaxHeight)
            val finalWidth = when (MeasureSpec.getMode(widthMeasureSpec)) {
                MeasureSpec.EXACTLY -> availWidth
                MeasureSpec.AT_MOST -> minOf(
                    (contentChild.measuredWidth + paddingLeft + paddingRight).coerceAtLeast(suggestedMinimumWidth),
                    availWidth
                )
                else -> (contentChild.measuredWidth + paddingLeft + paddingRight).coerceAtLeast(suggestedMinimumWidth)
            }
            val exactWidthSpec = MeasureSpec.makeMeasureSpec(finalWidth, MeasureSpec.EXACTLY)
            val exactHeightSpec = MeasureSpec.makeMeasureSpec(finalHeight, MeasureSpec.EXACTLY)
            for (i in 1 until childCount) {
                val child = getChildAt(i)
                if (child.visibility == View.GONE) continue
                val lp = child.layoutParams as LayoutParams
                val childWSpec = when (lp.width) {
                    LayoutParams.MATCH_PARENT -> exactWidthSpec
                    LayoutParams.WRAP_CONTENT -> MeasureSpec.makeMeasureSpec(finalWidth, MeasureSpec.AT_MOST)
                    else -> MeasureSpec.makeMeasureSpec(lp.width.coerceAtLeast(0), MeasureSpec.EXACTLY)
                }
                val childHSpec = when (lp.height) {
                    LayoutParams.MATCH_PARENT -> exactHeightSpec
                    LayoutParams.WRAP_CONTENT -> MeasureSpec.makeMeasureSpec(finalHeight, MeasureSpec.AT_MOST)
                    else -> MeasureSpec.makeMeasureSpec(lp.height.coerceIn(0, finalHeight), MeasureSpec.EXACTLY)
                }
                child.measure(childWSpec, childHSpec)
            }
            setMeasuredDimension(finalWidth, finalHeight)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOrUpdateFloatingVoiceCallBannerOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            return
        }
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as? WindowManager).also {
            windowManager = it
        } ?: return

        if (voiceBannerRootView != null) {
            val activePeer = PrivateVoiceCallSessionManager.activePeerName.value.ifBlank { currentPeerName }
            voiceBannerTitleView?.text = activePeer.ifBlank { "Voice Call" }
            return
        }

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()
        fun dpF(value: Float): Float = value * density
        val initialTheme = AppThemePreferences.getLastResolvedTheme(this)
        val initialLayout = AppLayoutPreferences.getLastResolvedLayout(this)
        val initialVox = initialTheme.extendedColors
        val initialPopup = initialLayout.popupStyle()
        val initialSurfaceAlpha = if (initialPopup.useGlassSurface) 0.90f else 0.96f
        val initialCornerPx = dpF(initialPopup.bannerCorner.value)
        voiceBannerCurrentCornerPx = initialCornerPx

        val screenWidthPx = resources.displayMetrics.widthPixels
        val horizPadPx = dpF(initialPopup.bannerHorizontalPadding.value).toInt()
        val bannerWidthPx = (screenWidthPx - horizPadPx * 2).coerceAtMost(dp(520)).coerceAtLeast(dp(260))

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = initialCornerPx
            setColor(initialVox.activePillStart.copy(alpha = initialSurfaceAlpha).toArgb())
        }
        voiceBannerCardBg = cardBg

        val cardBorderBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = initialCornerPx
            setColor(Color.TRANSPARENT)
            setStroke((1.5f * density).toInt().coerceAtLeast(2), SafetyEmerald.copy(alpha = 0.72f).toArgb())
        }
        voiceBannerCardBorderBg = cardBorderBg

        val root = CompactBannerCardFrameLayout(this, dp(84)).apply {
            background = cardBg
            foreground = cardBorderBg
            elevation = dpF(initialPopup.shadowElevation.value)
            isFocusable = false
            isFocusableInTouchMode = false
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, voiceBannerCurrentCornerPx)
                }
            }
            clipToOutline = true
        }
        voiceBannerCardFrame = root

        val cardColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val topAccentBar = View(this).apply {
            visibility = if (initialPopup.useTopAccentBar) View.VISIBLE else View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(SafetyEmerald.toArgb(), initialVox.signatureGradientEnd.toArgb())
            )
        }
        voiceBannerTopAccentBar = topAccentBar
        cardColumn.addView(
            topAccentBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(3).coerceAtLeast(2)
            )
        )

        val railWidthPx = dpF(3.5f).toInt().coerceAtLeast(3)
        val rowView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                dp(8) + if (initialPopup.useLeftAccentRail) railWidthPx else 0,
                dp(4),
                dp(4) + if (initialPopup.useRightAccentRail) railWidthPx else 0,
                dp(4)
            )
        }
        voiceBannerRowView = rowView
        cardColumn.addView(
            rowView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(
            cardColumn,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val leftAccentRail = View(this).apply {
            visibility = if (initialPopup.useLeftAccentRail) View.VISIBLE else View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(SafetyEmerald.toArgb(), initialVox.signatureGradientEnd.toArgb())
            )
        }
        voiceBannerLeftAccentRail = leftAccentRail
        root.addView(
            leftAccentRail,
            FrameLayout.LayoutParams(railWidthPx, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.START)
        )

        val rightAccentRail = View(this).apply {
            visibility = if (initialPopup.useRightAccentRail) View.VISIBLE else View.GONE
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(SafetyEmerald.toArgb(), initialVox.signatureGradientEnd.toArgb())
            )
        }
        voiceBannerRightAccentRail = rightAccentRail
        root.addView(
            rightAccentRail,
            FrameLayout.LayoutParams(railWidthPx, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.END)
        )

        val bodyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(6), dp(4), dp(6))
        }

        val leadBadgeBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(SafetyEmerald.copy(alpha = 0.22f).toArgb())
        }
        voiceBannerLeadBadgeBg = leadBadgeBg
        val leadIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_phone_call)
            setColorFilter(SafetyEmerald.toArgb())
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = leadBadgeBg
            contentDescription = "Active voice call banner"
        }
        voiceBannerLeadIcon = leadIcon
        val leadStatusDotBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(SafetyEmerald.toArgb())
        }
        voiceBannerLeadStatusDotBg = leadStatusDotBg
        val leadFrame = FrameLayout(this).apply {
            addView(leadIcon, FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER))
            addView(
                View(this@PrivateCallForegroundService).apply { background = leadStatusDotBg },
                FrameLayout.LayoutParams(dp(8), dp(8), Gravity.TOP or Gravity.END).apply {
                    topMargin = dp(2)
                    marginEnd = dp(2)
                }
            )
        }
        bodyContainer.addView(leadFrame, LinearLayout.LayoutParams(dp(34), dp(34)))

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = TextView(this).apply {
            text = PrivateVoiceCallSessionManager.activePeerName.value
                .ifBlank { currentPeerName }
                .ifBlank { "Voice Call" }
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        voiceBannerTitleView = titleView
        val timerView = TextView(this).apply {
            text = ""
            setTextColor(COLOR_STANDBY_EMERALD)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
        }
        voiceBannerTimerView = timerView
        titleRow.addView(
            titleView,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        titleRow.addView(
            timerView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(6) }
        )

        val subtitleView = TextView(this).apply {
            text = "Voice call · Tap to return"
            setTextColor(0xC7FFFFFF.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        voiceBannerSubtitleView = subtitleView

        textColumn.addView(titleRow)
        textColumn.addView(subtitleView)
        bodyContainer.addView(
            textColumn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
        )
        rowView.addView(
            bodyContainer,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        // 1. Add person to voice call (+)
        val addUserBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_add_user)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(6), dp(6), dp(6), dp(6))
            contentDescription = "Add person to voice call"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x3810B981)
            }
            setOnClickListener {
                triggerShortHaptic()
                val tid = PrivateVoiceCallSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                    ?: currentThreadId
                val addIntent = Intent(this@PrivateCallForegroundService, MainActivity::class.java).apply {
                    this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                    if (tid.isNotBlank()) {
                        putExtra(EXTRA_ADD_USER_VOICE_CALL_THREAD_ID, tid)
                    }
                }
                runCatching { startActivity(addIntent) }
            }
        }
        rowView.addView(
            addUserBtn,
            LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginStart = dp(4) }
        )

        // 2. Speaker icon with Mute toggle (tap = mute/unmute & notify users; long-press = cycle audio route)
        val speakerMuteBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_speaker_on)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(6), dp(6), dp(6), dp(6))
            contentDescription = "Mute or unmute call audio"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_STANDBY_EMERALD)
            }
            setOnClickListener {
                triggerShortHaptic()
                PrivateVoiceCallSessionManager.toggleCallSpeakerMute(this@PrivateCallForegroundService)
            }
            setOnLongClickListener {
                triggerShortHaptic()
                AudioOutputRouteManager.cycleRoute(this@PrivateCallForegroundService)
                true
            }
        }
        voiceBannerSpeakerMuteBtn = speakerMuteBtn
        rowView.addView(
            speakerMuteBtn,
            LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginStart = dp(4) }
        )

        // 3. Hang Up button
        val hangUpBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_overlay_call_end)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(6), dp(6), dp(6), dp(6))
            contentDescription = "End voice call"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(COLOR_LIVE_CORAL)
            }
            setOnClickListener {
                triggerShortHaptic()
                val tid = PrivateVoiceCallSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                    ?: currentThreadId
                if (tid.isNotBlank()) {
                    _endCallEvents.tryEmit(tid)
                }
                PrivateVoiceCallSessionManager.endAnyActiveCall(this@PrivateCallForegroundService)
                removeFloatingVoiceCallBannerOverlay()
            }
        }
        rowView.addView(
            hangUpBtn,
            LinearLayout.LayoutParams(dp(32), dp(32)).apply { marginStart = dp(4) }
        )

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val defaultX = ((screenWidthPx - bannerWidthPx) / 2).coerceAtLeast(0)
        val params = WindowManager.LayoutParams(
            bannerWidthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            computeBannerOverlayFlags(),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (voiceBannerSavedX ?: defaultX).coerceIn(0, (screenWidthPx - bannerWidthPx).coerceAtLeast(0))
            y = (voiceBannerSavedY ?: dp(46)).coerceAtLeast(dp(16))
        }

        val dragThresholdPx = dp(12)
        val screenHeightPx = resources.displayMetrics.heightPixels
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        bodyContainer.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (!isDragging && (abs(dx) > dragThresholdPx || abs(dy) > dragThresholdPx)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val maxX = (screenWidthPx - bannerWidthPx).coerceAtLeast(0)
                        val maxY = (screenHeightPx - dp(72)).coerceAtLeast(dp(48))
                        params.x = (initialX + dx).coerceIn(0, maxX)
                        params.y = (initialY + dy).coerceIn(dp(16), maxY)
                        voiceBannerSavedX = params.x
                        voiceBannerSavedY = params.y
                        runCatching { wm.updateViewLayout(root, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!isDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                        val tid = PrivateVoiceCallSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
                            ?: currentThreadId
                        val openIntent = Intent(this@PrivateCallForegroundService, MainActivity::class.java).apply {
                            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP
                            if (tid.isNotBlank()) {
                                putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, tid)
                            }
                        }
                        runCatching { startActivity(openIntent) }
                    }
                    isDragging = false
                    true
                }

                else -> false
            }
        }

        try {
            wm.addView(root, params)
            voiceBannerRootView = root
            voiceBannerLayoutParams = params
            startObservingVoiceCallBannerState()
        } catch (err: Exception) {
            Log.w(TAG, "Unable to attach background floating voice call banner", err)
        }
    }

    private fun startObservingVoiceCallBannerState() {
        voiceBannerStateJob?.cancel()
        voiceBannerTimerJob?.cancel()

        voiceBannerTimerJob = serviceScope.launch {
            while (isActive && voiceBannerRootView != null) {
                val startedAt = PrivateVoiceCallSessionManager.sessionStartedAtMillis.value
                if (startedAt > 0L) {
                    val sec = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
                    voiceBannerTimerView?.text = "%d:%02d".format(sec / 60L, sec % 60L)
                } else {
                    voiceBannerTimerView?.text = ""
                }
                delay(1_000L)
            }
        }

        voiceBannerStateJob = serviceScope.launch {
            val streamA = combine(
                PrivateVoiceCallSessionManager.activePeerName,
                PrivateVoiceCallSessionManager.isSpeakerMuted,
                PrivateVoiceCallSessionManager.isMicActive,
                PrivateVoiceCallSessionManager.remoteActiveSpeakerName
            ) { peer, speakerMuted, micOn, remoteSpeaker ->
                arrayOf<Any?>(peer, speakerMuted, micOn, remoteSpeaker)
            }
            val streamB = combine(
                PrivateVoiceCallSessionManager.remoteMutedParticipantNames,
                AudioOutputRouteManager.currentRoute,
                AppThemePreferences.resolvedTheme,
                AppLayoutPreferences.resolvedLayout
            ) { remoteMuted, route, themeOpt, layoutOpt ->
                arrayOf<Any?>(
                    remoteMuted,
                    route,
                    themeOpt ?: AppThemePreferences.getLastResolvedTheme(this@PrivateCallForegroundService),
                    layoutOpt ?: AppLayoutPreferences.getLastResolvedLayout(this@PrivateCallForegroundService)
                )
            }
            combine(streamA, streamB) { a, b -> a to b }.collect { (a, b) ->
                val peer = a[0] as String
                val speakerMuted = a[1] as Boolean
                val micOn = a[2] as Boolean
                val remoteSpeaker = a[3] as String?
                @Suppress("UNCHECKED_CAST")
                val remoteMutedNames = b[0] as Set<String>
                val audioRoute = b[1] as AudioOutputRoute
                val appTheme = b[2] as AppThemeOption
                val appLayout = b[3] as AppLayoutOption

                val vox = appTheme.extendedColors
                val scheme = appTheme.colorScheme
                val popup = appLayout.popupStyle()
                val isLocallyMuted = speakerMuted || !micOn
                val accentColor = when {
                    isLocallyMuted -> 0xFFF59E0B.toInt()
                    remoteMutedNames.isNotEmpty() -> 0xFFF59E0B.toInt()
                    else -> COLOR_STANDBY_EMERALD
                }
                val sigEndColor = vox.signatureGradientEnd.toArgb()
                val density = resources.displayMetrics.density
                fun dpF(v: Float): Float = v * density
                val strokePx = (1.5f * density).toInt().coerceAtLeast(2)
                val cornerPx = dpF(popup.bannerCorner.value)
                val surfaceAlpha = if (popup.useGlassSurface) 0.90f else 0.96f
                val borderColor = (accentColor and 0x00FFFFFF) or (if (!remoteSpeaker.isNullOrBlank()) 0xFF000000.toInt() else 0xB8000000.toInt())

                if (voiceBannerCurrentCornerPx != cornerPx) {
                    voiceBannerCurrentCornerPx = cornerPx
                    voiceBannerCardFrame?.invalidateOutline()
                }
                voiceBannerCardFrame?.elevation = dpF(popup.shadowElevation.value)
                voiceBannerCardBg?.apply {
                    cornerRadius = cornerPx
                    setColor(vox.activePillStart.copy(alpha = surfaceAlpha).toArgb())
                }
                voiceBannerCardBorderBg?.apply {
                    cornerRadius = cornerPx
                    setColor(Color.TRANSPARENT)
                    setStroke(strokePx, borderColor)
                }

                val railWidthPx = dpF(3.5f).toInt().coerceAtLeast(3)
                voiceBannerTopAccentBar?.apply {
                    visibility = if (popup.useTopAccentBar) View.VISIBLE else View.GONE
                    background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(accentColor, sigEndColor)
                    )
                }
                voiceBannerLeftAccentRail?.apply {
                    visibility = if (popup.useLeftAccentRail) View.VISIBLE else View.GONE
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(accentColor, sigEndColor)
                    )
                }
                voiceBannerRightAccentRail?.apply {
                    visibility = if (popup.useRightAccentRail) View.VISIBLE else View.GONE
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(accentColor, sigEndColor)
                    )
                }
                voiceBannerRowView?.setPadding(
                    dpF(8f).toInt() + if (popup.useLeftAccentRail) railWidthPx else 0,
                    dpF(4f).toInt(),
                    dpF(4f).toInt() + if (popup.useRightAccentRail) railWidthPx else 0,
                    dpF(4f).toInt()
                )

                voiceBannerLeadBadgeBg?.setColor((accentColor and 0x00FFFFFF) or 0x38000000)
                voiceBannerLeadStatusDotBg?.setColor(accentColor)
                voiceBannerLeadIcon?.setColorFilter(accentColor)
                voiceBannerTimerView?.setTextColor(accentColor)
                voiceBannerTitleView?.text = peer.ifBlank { currentPeerName }.ifBlank { "Voice Call" }

                voiceBannerSubtitleView?.apply {
                    text = when {
                        speakerMuted -> "Muted · Others notified · Tap speaker"
                        !micOn -> "Mic muted · Others notified"
                        remoteMutedNames.isNotEmpty() -> "🔇 ${remoteMutedNames.joinToString(", ")} muted"
                        !remoteSpeaker.isNullOrBlank() -> "$remoteSpeaker talking · Tap to return"
                        else -> "Voice call · Tap to return"
                    }
                    setTextColor(
                        if (isLocallyMuted || remoteMutedNames.isNotEmpty()) 0xFFFCD34D.toInt()
                        else 0xC7FFFFFF.toInt()
                    )
                }

                voiceBannerSpeakerMuteBtn?.apply {
                    val stroke1Px = (1f * density).toInt().coerceAtLeast(1)
                    if (speakerMuted) {
                        setImageResource(R.drawable.ic_overlay_volume_off)
                        setColorFilter(0xFFF59E0B.toInt())
                        (background as? GradientDrawable)?.apply {
                            setColor(0x47F59E0B)
                            setStroke(0, Color.TRANSPARENT)
                        }
                        contentDescription = "Unmute voice call"
                    } else {
                        when (audioRoute) {
                            AudioOutputRoute.SPEAKER -> {
                                setImageResource(R.drawable.ic_overlay_speaker_on)
                                setColorFilter(Color.WHITE)
                                (background as? GradientDrawable)?.apply {
                                    setColor(COLOR_STANDBY_EMERALD)
                                    setStroke(0, Color.TRANSPARENT)
                                }
                                contentDescription = "Mute voice call (long-press to switch audio output)"
                            }
                            AudioOutputRoute.EARPIECE -> {
                                setImageResource(R.drawable.ic_overlay_earpiece)
                                setColorFilter(Color.WHITE)
                                (background as? GradientDrawable)?.apply {
                                    setColor(0x38FFFFFF)
                                    setStroke(stroke1Px, 0x73FFFFFF)
                                }
                                contentDescription = "Mute voice call (long-press to switch audio output)"
                            }
                            AudioOutputRoute.BLUETOOTH -> {
                                setImageResource(R.drawable.ic_overlay_bluetooth)
                                setColorFilter(scheme.onPrimary.toArgb())
                                (background as? GradientDrawable)?.apply {
                                    setColor(scheme.primary.toArgb())
                                    setStroke(0, Color.TRANSPARENT)
                                }
                                contentDescription = "Mute voice call (long-press to switch audio output)"
                            }
                        }
                    }
                }
            }
        }
    }

    private fun removeFloatingVoiceCallBannerOverlay() {
        voiceBannerStateJob?.cancel()
        voiceBannerStateJob = null
        voiceBannerTimerJob?.cancel()
        voiceBannerTimerJob = null
        val root = voiceBannerRootView
        voiceBannerRootView = null
        voiceBannerLayoutParams = null
        voiceBannerCardFrame = null
        voiceBannerRowView = null
        voiceBannerTopAccentBar = null
        voiceBannerLeftAccentRail = null
        voiceBannerRightAccentRail = null
        voiceBannerCardBorderBg = null
        voiceBannerLeadIcon = null
        voiceBannerLeadBadgeBg = null
        voiceBannerLeadStatusDotBg = null
        voiceBannerTitleView = null
        voiceBannerTimerView = null
        voiceBannerSubtitleView = null
        voiceBannerSpeakerMuteBtn = null
        voiceBannerCardBg = null
        if (root != null) {
            runCatching { windowManager?.removeView(root) }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOrUpdateFloatingOverlay() {
        val canDraw = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
        val isInBackgroundNow = LivePttSessionManager.isAppInBackground.value &&
            !VoxStageNotificationState.isMainActivityForeground
        val tid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() } ?: currentThreadId
        val hasLiveSession = tid.isNotBlank() &&
            (LivePttSessionManager.isConnected.value ||
                LivePttSessionManager.isConnecting.value ||
                LivePttSessionManager.isReconnectingAudio.value)
        if (!canDraw || !isInBackgroundNow || !hasLiveSession || !isPttModeFlow.value || LivePttSessionManager.isListenOnlyMode.value) {
            removeFloatingOverlay()
            return
        }
        val wm = windowManager ?: (getSystemService(WINDOW_SERVICE) as? WindowManager).also {
            windowManager = it
        } ?: return

        val existingRoot = floatingRootView
        if (existingRoot != null) {
            if (!existingRoot.isAttachedToWindow) {
                removeFloatingOverlay()
            } else {
                floatingPeerPill?.text = currentPeerName.take(14)
                ensureBackgroundVolumePttArmedForFloatingWindow()
                return
            }
        }

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        fun openVoxToActiveThread() {
            val openIntent = Intent(this@PrivateCallForegroundService, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (currentThreadId.isNotBlank()) {
                    putExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID, currentThreadId)
                }
            }
            runCatching { startActivity(openIntent) }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            clipToPadding = false
            setPadding(dp(4), dp(4), dp(4), dp(4))
            isFocusable = false
            isFocusableInTouchMode = false
        }

        val circleSize = dp(68)
        val haloContainerSize = dp(82)
        val circleFrame = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }

        val pulseRing = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(dp(3).coerceAtLeast(3), COLOR_LIVE_CORAL)
            }
            visibility = View.INVISIBLE
            alpha = 0f
            isClickable = false
            isFocusable = false
        }
        val pulseParams = FrameLayout.LayoutParams(circleSize, circleSize, Gravity.CENTER)
        circleFrame.addView(pulseRing, pulseParams)

        val circleView = TextView(this).apply {
            text = "PTT"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            elevation = dp(8).toFloat()
            contentDescription = "Hold to stream live push to talk audio to $currentPeerName. Double-tap to return to VOX."
            background = createCircleBackground(COLOR_STANDBY_EMERALD, COLOR_WHITE_BORDER)
        }
        val circleParams = FrameLayout.LayoutParams(circleSize, circleSize, Gravity.CENTER)
        circleFrame.addView(circleView, circleParams)

        root.addView(circleFrame, LinearLayout.LayoutParams(haloContainerSize, haloContainerSize))

        // Compact companion pill: peer name (tap to return to VOX) + close (X) to dismiss for this session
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
            contentDescription = "Return to VOX chat with $currentPeerName"
            setOnClickListener { openVoxToActiveThread() }
        }
        val closeLabel = TextView(this).apply {
            text = "✕"
            setTextColor(0xFFD1D5DB.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), 0, dp(2), 0)
            contentDescription = "Dismiss floating push to talk bubble for this session"
            setOnClickListener {
                triggerShortHaptic()
                overlayDismissedByUserForBackgroundCycle = true
                if (LivePttSessionManager.isTransmitting.value) {
                    LivePttSessionManager.setTransmitting(this@PrivateCallForegroundService, false)
                }
                removeFloatingOverlay()
                syncOverlaysNow()
            }
        }
        pillRow.addView(peerLabel)
        pillRow.addView(closeLabel)

        val pillParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(2)
        }
        root.addView(pillRow, pillParams)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val edgeMarginPx = dp(8)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = edgeMarginPx
            y = dp(180)
        }

        val dragThresholdPx = dp(14)
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        var startedTxOnDown = false
        var downTimeMs = 0L
        var lastQuickTapUpMs = 0L

        fun snapBubbleToNearestEdge() {
            val screenWidth = resources.displayMetrics.widthPixels
            val screenHeight = resources.displayMetrics.heightPixels
            val bubbleWidth = root.width.takeIf { it > 0 } ?: haloContainerSize
            val bubbleHeight = root.height.takeIf { it > 0 } ?: (haloContainerSize + dp(28))
            val maxX = (screenWidth - bubbleWidth - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val minY = dp(48)
            val maxY = (screenHeight - bubbleHeight - dp(96)).coerceAtLeast(minY)
            params.y = params.y.coerceIn(minY, maxY)
            val bubbleCenterFromRight = params.x + (bubbleWidth / 2)
            val targetX = if (bubbleCenterFromRight < screenWidth / 2) {
                edgeMarginPx
            } else {
                maxX
            }
            floatingSnapAnimator?.cancel()
            val startX = params.x
            if (startX == targetX) {
                runCatching { wm.updateViewLayout(root, params) }
                return
            }
            floatingSnapAnimator = ValueAnimator.ofInt(startX, targetX).apply {
                duration = 200L
                interpolator = DecelerateInterpolator()
                addUpdateListener { anim ->
                    if (floatingRootView === root && root.isAttachedToWindow) {
                        params.x = anim.animatedValue as Int
                        runCatching { wm.updateViewLayout(root, params) }
                    }
                }
                start()
            }
        }

        circleView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    floatingSnapAnimator?.cancel()
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    downTimeMs = SystemClock.elapsedRealtime()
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
                        lastQuickTapUpMs = 0L
                        if (startedTxOnDown) {
                            startedTxOnDown = false
                            LivePttSessionManager.setTransmitting(this@PrivateCallForegroundService, false)
                        }
                    }
                    if (isDragging) {
                        val screenWidth = resources.displayMetrics.widthPixels
                        val screenHeight = resources.displayMetrics.heightPixels
                        val bubbleWidth = root.width.takeIf { it > 0 } ?: haloContainerSize
                        val bubbleHeight = root.height.takeIf { it > 0 } ?: (haloContainerSize + dp(28))
                        val maxX = (screenWidth - bubbleWidth).coerceAtLeast(0)
                        val minY = dp(40)
                        val maxY = (screenHeight - bubbleHeight - dp(64)).coerceAtLeast(minY)
                        params.x = (initialX + dx).coerceIn(0, maxX)
                        params.y = (initialY + dy).coerceIn(minY, maxY)
                        runCatching { wm.updateViewLayout(root, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (startedTxOnDown) {
                        startedTxOnDown = false
                        LivePttSessionManager.setTransmitting(this@PrivateCallForegroundService, false)
                    }
                    val wasDragging = isDragging
                    isDragging = false
                    if (wasDragging) {
                        snapBubbleToNearestEdge()
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        val nowMs = SystemClock.elapsedRealtime()
                        val pressDurationMs = nowMs - downTimeMs
                        if (pressDurationMs in 0L..260L) {
                            val gapSinceLastTap = nowMs - lastQuickTapUpMs
                            if (gapSinceLastTap in 40L..340L) {
                                lastQuickTapUpMs = 0L
                                triggerShortHaptic()
                                openVoxToActiveThread()
                            } else {
                                lastQuickTapUpMs = nowMs
                            }
                        } else {
                            lastQuickTapUpMs = 0L
                        }
                    }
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
            floatingPulseRingView = pulseRing
            floatingPeerPill = peerLabel
            startObservingOverlayVisualState()
            ensureBackgroundVolumePttArmedForFloatingWindow()
        } catch (err: Exception) {
            Log.w(TAG, "Unable to attach floating PTT button overlay", err)
        }
    }

    private fun startFloatingPulseAnimation(glowColor: Int) {
        val ring = floatingPulseRingView ?: return
        val circle = floatingButtonCircle
        val strokePx = (3f * resources.displayMetrics.density).toInt().coerceAtLeast(3)
        ring.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(64, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor)))
            setStroke(strokePx, glowColor)
        }
        ring.visibility = View.VISIBLE
        circle?.animate()?.scaleX(1.06f)?.scaleY(1.06f)?.setDuration(110L)?.start()
        if (floatingPulseAnimator?.isRunning == true) return
        val scaleX = ObjectAnimator.ofFloat(ring, View.SCALE_X, 0.96f, 1.24f).apply {
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
        }
        val scaleY = ObjectAnimator.ofFloat(ring, View.SCALE_Y, 0.96f, 1.24f).apply {
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
        }
        val alpha = ObjectAnimator.ofFloat(ring, View.ALPHA, 0.85f, 0f).apply {
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
        }
        floatingPulseAnimator = AnimatorSet().apply {
            duration = 880L
            interpolator = DecelerateInterpolator()
            playTogether(scaleX, scaleY, alpha)
            start()
        }
    }

    private fun stopFloatingPulseAnimation() {
        floatingPulseAnimator?.cancel()
        floatingPulseAnimator = null
        floatingPulseRingView?.apply {
            visibility = View.INVISIBLE
            scaleX = 1f
            scaleY = 1f
            alpha = 0f
        }
        floatingButtonCircle?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(110L)?.start()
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
                        startFloatingPulseAnimation(liveColor)
                    }
                    !remoteSpeaker.isNullOrBlank() -> {
                        stopFloatingPulseAnimation()
                        circle.text = "HEAR"
                        circle.background = createCircleBackground(COLOR_INCOMING_BLUE, glowStroke)
                    }
                    connected -> {
                        stopFloatingPulseAnimation()
                        circle.text = "PTT"
                        circle.background = createCircleBackground(standbyColor, glowStroke)
                    }
                    else -> {
                        stopFloatingPulseAnimation()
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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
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
        floatingSnapAnimator?.cancel()
        floatingSnapAnimator = null
        stopFloatingPulseAnimation()
        val root = floatingRootView
        floatingRootView = null
        floatingButtonCircle = null
        floatingPulseRingView = null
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
        removeFloatingBannerOverlay()
        removeFloatingOverlay()
        stopOverlayPolicyObserver()
        stopBackgroundVolumePttObserver()
        unregisterScreenOffReceiver()
        releaseKeepAwakeLocks()
        stopForegroundCompat()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopOverlayPolicyObserver()
        stopBackgroundVolumePttObserver()
        unregisterScreenOffReceiver()
        releaseKeepAwakeLocks()
        removeCloseConfirmOverlay()
        removeFloatingBannerOverlay()
        removeFloatingVoiceCallBannerOverlay()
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
        const val ACTION_WIDGET_PTT_TAP = "com.example.media.ACTION_WIDGET_PTT_TAP"
        private const val ACTION_HIDE_FLOATING_PTT = "com.example.media.ACTION_HIDE_FLOATING_PTT"
        private const val ACTION_FORCE_SHOW_FLOATING_PTT = "com.example.media.ACTION_FORCE_SHOW_FLOATING_PTT"
        private const val ACTION_REFRESH_OVERLAY_VISIBILITY = "com.example.media.ACTION_REFRESH_OVERLAY_VISIBILITY"
        private const val ACTION_REFRESH_WAKE_LOCK = "com.example.media.ACTION_REFRESH_WAKE_LOCK"
        private const val ACTION_END_CALL = "com.example.media.ACTION_END_PRIVATE_CALL"
        private const val EXTRA_THREAD_ID = "extra_call_thread_id"
        private const val EXTRA_PEER_NAME = "extra_call_peer_name"
        const val EXTRA_APPWIDGET_ID = "extra_vox_ptt_appwidget_id"
        private const val EXTRA_IS_PTT_MODE = "extra_is_ptt_mode"
        private const val EXTRA_PTT_TRANSMITTING = "extra_ptt_transmitting"
        private const val EXTRA_SHOW_FLOATING_OVERLAY = "extra_show_floating_overlay"
        const val EXTRA_ADD_USER_PTT_THREAD_ID = "extra_add_user_ptt_thread_id"
        const val EXTRA_ADD_USER_VOICE_CALL_THREAD_ID = "extra_add_user_voice_call_thread_id"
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

        @Volatile
        var isBackgroundVolumeDownHeld: Boolean = false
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

        private fun hasMicrophonePermission(appContext: Context): Boolean =
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

        private fun canLaunchNewForegroundService(appContext: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                !hasMicrophonePermission(appContext)
            ) {
                return false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val isForegroundSurface =
                    VoxStageNotificationState.isAppInForeground || VoxStageNotificationState.isLockScreenOpen
                if (!isForegroundSurface) {
                    return false
                }
            }
            return true
        }

        private fun canStartForegroundNow(appContext: Context): Boolean {
            if (isRunning) return true
            return canLaunchNewForegroundService(appContext)
        }

        private fun dispatchServiceIntent(appContext: Context, intent: Intent) {
            if (isRunning) {
                runCatching { appContext.startService(intent) }
                    .onFailure { err ->
                        Log.w(TAG, "startService failed while isRunning=true; clearing stale running state", err)
                        isRunning = false
                        if (canLaunchNewForegroundService(appContext)) {
                            runCatching {
                                ContextCompat.startForegroundService(appContext, intent)
                            }.onFailure { fgsErr ->
                                Log.w(TAG, "Fallback startForegroundService failed", fgsErr)
                            }
                        }
                    }
            } else if (canLaunchNewForegroundService(appContext)) {
                runCatching {
                    ContextCompat.startForegroundService(appContext, intent)
                }.onFailure { err ->
                    Log.w(TAG, "startForegroundService failed", err)
                }
            } else {
                Log.w(TAG, "Deferred microphone FGS start (missing RECORD_AUDIO or not in foreground)")
            }
        }

        fun start(context: Context, threadId: String, peerName: String) {
            try {
                val appContext = context.applicationContext
                if (!canStartForegroundNow(appContext)) {
                    Log.w(TAG, "Skipping call foreground service start (ineligible state or missing mic permission)")
                    return
                }
                ensureCallChannel(appContext)
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_START_CALL
                    putExtra(EXTRA_THREAD_ID, threadId)
                    putExtra(EXTRA_PEER_NAME, peerName)
                    putExtra(EXTRA_IS_PTT_MODE, false)
                    putExtra(EXTRA_SHOW_FLOATING_OVERLAY, false)
                }
                dispatchServiceIntent(appContext, intent)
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
                if (threadId.isBlank()) {
                    // Never start a foreground service ("VOX Lock Screen Active") without an active PTT thread.
                    if (isRunning && isPttMode && activeThreadId.isNullOrBlank()) {
                        stop(appContext)
                    }
                    return
                }
                if (!canStartForegroundNow(appContext)) {
                    Log.w(TAG, "Skipping PTT foreground service start (ineligible state or missing mic permission)")
                    return
                }
                ensureCallChannel(appContext)
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_START_PTT
                    putExtra(EXTRA_THREAD_ID, threadId)
                    putExtra(EXTRA_PEER_NAME, peerName)
                    putExtra(EXTRA_IS_PTT_MODE, true)
                    putExtra(EXTRA_PTT_TRANSMITTING, isTransmitting)
                    putExtra(EXTRA_SHOW_FLOATING_OVERLAY, showFloatingOverlay)
                }
                dispatchServiceIntent(appContext, intent)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to start Live PTT foreground service", err)
            }
        }

        fun forceShowFloatingPttOverlay(
            context: Context,
            threadId: String,
            peerName: String,
            isTransmitting: Boolean
        ) {
            val appContext = context.applicationContext
            if (!isRunning) {
                startPtt(
                    context = appContext,
                    threadId = threadId,
                    peerName = peerName,
                    isTransmitting = isTransmitting,
                    showFloatingOverlay = true
                )
                return
            }
            try {
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_FORCE_SHOW_FLOATING_PTT
                    putExtra(EXTRA_THREAD_ID, threadId)
                    putExtra(EXTRA_PEER_NAME, peerName)
                }
                appContext.startService(intent)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to force-show floating PTT overlay", err)
                if (err is IllegalStateException) isRunning = false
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
                if (err is IllegalStateException) isRunning = false
            }
        }

        fun refreshOverlayVisibility(context: Context) {
            if (!isRunning) return
            try {
                val appContext = context.applicationContext
                val intent = Intent(appContext, PrivateCallForegroundService::class.java).apply {
                    action = ACTION_REFRESH_OVERLAY_VISIBILITY
                }
                appContext.startService(intent)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to refresh overlay visibility", err)
                if (err is IllegalStateException) isRunning = false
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
                if (err is IllegalStateException) isRunning = false
            }
        }

        fun buildWidgetPttTapIntent(
            context: Context,
            appWidgetId: Int,
            threadId: String,
            peerName: String
        ): Intent = Intent(context.applicationContext, PrivateCallForegroundService::class.java).apply {
            action = ACTION_WIDGET_PTT_TAP
            data = android.net.Uri.parse("vox://widget/$appWidgetId/ptt_tap")
            putExtra(EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(EXTRA_THREAD_ID, threadId)
            putExtra(EXTRA_PEER_NAME, peerName)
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
