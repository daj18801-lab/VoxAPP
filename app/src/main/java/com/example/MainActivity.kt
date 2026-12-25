package com.example

import android.Manifest
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoxStageRepository
import com.example.media.ActiveRoomSessionManager
import com.example.media.FloatingVideoSourceType
import com.example.media.GlobalFloatingVideoManager
import com.example.media.LivePttSessionManager
import com.example.media.PrivateCallForegroundService
import com.example.media.PrivateVoiceCallSessionManager
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

const val ROUTE_CHATS = "chats"
const val ROUTE_REELS = "reels"
const val ROUTE_DISCOVER_USERS = "discover_users"
const val ROUTE_FRIENDS = "friends"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_SAFETY = "safety"
const val ROUTE_PROFILE = "profile"
const val ROUTE_USER_PROFILE = "user/{userId}"
const val ROUTE_DM = "dm/{threadId}?invisible={invisible}"
const val ROUTE_ROOM = "room/{roomId}"

class MainActivity : ComponentActivity() {
    private val _pendingDmThreadId = MutableStateFlow<String?>(null)
    private val pendingDmThreadId = _pendingDmThreadId.asStateFlow()
    private val _pendingUserProfileId = MutableStateFlow<String?>(null)
    private val pendingUserProfileId = _pendingUserProfileId.asStateFlow()
    private val _pendingRoomId = MutableStateFlow<String?>(null)
    private val pendingRoomId = _pendingRoomId.asStateFlow()
    private val _pendingAddUserPttThreadId = MutableStateFlow<String?>(null)
    private val pendingAddUserPttThreadId = _pendingAddUserPttThreadId.asStateFlow()
    private val _pendingAddUserVoiceCallThreadId = MutableStateFlow<String?>(null)
    private val pendingAddUserVoiceCallThreadId = _pendingAddUserVoiceCallThreadId.asStateFlow()
    private val _pendingAcceptVoiceCallThreadId = MutableStateFlow<String?>(null)
    private val pendingAcceptVoiceCallThreadId = _pendingAcceptVoiceCallThreadId.asStateFlow()
    private val _pendingAcceptLivePttInviteThreadId = MutableStateFlow<String?>(null)
    private val pendingAcceptLivePttInviteThreadId = _pendingAcceptLivePttInviteThreadId.asStateFlow()
    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode = _isInPipMode.asStateFlow()
    private var isVolumeDownPttHeld = false
    private var isActivityForeground = false
    private var lastLockScreenLaunchMs = 0L
    private var screenOffReceiverRegistered = false
    private var pipActionReceiverRegistered = false

    private val widgetMicPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        runCatching { com.example.widget.VoxPttWidgetProvider.requestUpdate(this) }
    }

    companion object {
        private const val ACTION_PIP_FLIP_CAMERA = "com.example.ACTION_PIP_FLIP_CAMERA"
        private const val ACTION_PIP_CLOSE_VIDEO = "com.example.ACTION_PIP_CLOSE_VIDEO"
        const val EXTRA_REQUEST_MIC_PERMISSION = "com.example.EXTRA_REQUEST_MIC_PERMISSION"
    }

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_FLIP_CAMERA -> {
                    GlobalFloatingVideoManager.flipCamera(this@MainActivity)
                }
                ACTION_PIP_CLOSE_VIDEO -> {
                    val repo = runCatching {
                        val dbId = getString(R.string.firestore_database_id)
                        VoxStageRepository(FirebaseFirestore.getInstance(dbId))
                    }.getOrNull()
                    GlobalFloatingVideoManager.closeFloatingAndEndFeed(
                        context = this@MainActivity,
                        repository = repo,
                        currentlyVisibleRoute = null
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPictureInPictureMode) {
                        runCatching { moveTaskToBack(false) }
                    }
                }
            }
        }
    }

    fun syncFloatingVideoPipParams(
        hasActiveFloatingVideo: Boolean,
        showFlipAction: Boolean
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        runCatching {
            setPictureInPictureParams(
                buildFloatingVideoPipParams(
                    hasActiveFloatingVideo = hasActiveFloatingVideo,
                    showFlipAction = showFlipAction
                )
            )
        }
    }

    fun enterFloatingVideoPipMode(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return false
        val session = GlobalFloatingVideoManager.activeSession.value ?: return false
        val canFlip = session.includesSelf ||
            (session.sourceType == FloatingVideoSourceType.DM && PrivateVoiceCallSessionManager.isCamActive.value) ||
            (session.sourceType == FloatingVideoSourceType.ROOM && ActiveRoomSessionManager.isForegroundRoomCamActive.value)
        return runCatching {
            enterPictureInPictureMode(
                buildFloatingVideoPipParams(
                    hasActiveFloatingVideo = true,
                    showFlipAction = canFlip,
                    isMultiCamera = session.isMultiCamera
                )
            )
        }.getOrDefault(false)
    }

    private fun buildFloatingVideoPipParams(
        hasActiveFloatingVideo: Boolean,
        showFlipAction: Boolean,
        isMultiCamera: Boolean = GlobalFloatingVideoManager.activeSession.value?.isMultiCamera == true
    ): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(if (isMultiCamera) Rational(1, 1) else Rational(3, 4))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(hasActiveFloatingVideo)
            builder.setSeamlessResizeEnabled(true)
        }
        val actions = mutableListOf<RemoteAction>()
        if (hasActiveFloatingVideo) {
            if (showFlipAction) {
                val flipIntent = Intent(ACTION_PIP_FLIP_CAMERA).setPackage(packageName)
                val flipPi = PendingIntent.getBroadcast(
                    this,
                    4431,
                    flipIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                actions.add(
                    RemoteAction(
                        AndroidIcon.createWithResource(this, android.R.drawable.ic_menu_rotate),
                        "Flip Camera",
                        "Flip camera",
                        flipPi
                    )
                )
            }
            val closeIntent = Intent(ACTION_PIP_CLOSE_VIDEO).setPackage(packageName)
            val closePi = PendingIntent.getBroadcast(
                this,
                4432,
                closeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            actions.add(
                RemoteAction(
                    AndroidIcon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    "Close Video",
                    "Close floating video",
                    closePi
                )
            )
        }
        builder.setActions(actions)
        return builder.build()
    }

    private val foregroundScreenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action != Intent.ACTION_SCREEN_OFF && action != Intent.ACTION_SCREEN_ON) return
            if (action == Intent.ACTION_SCREEN_OFF) {
                com.example.media.LockScreenPttActivity.dismissedUntilNextScreenOff = false
            }
            if (!DirectMessageNotificationPrefs.isLockScreenPttEnabled(this@MainActivity)) return
            if (action == Intent.ACTION_SCREEN_ON) {
                if (com.example.media.LockScreenPttActivity.dismissedUntilNextScreenOff) return
                val km = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
                if (km != null && !km.isKeyguardLocked) return
            }
            if (com.example.media.LockScreenPttActivity.dismissedUntilNextScreenOff) return
            if (!isActivityForeground && com.example.media.PrivateCallForegroundService.isPttMode) return
            maybeLaunchLockScreenPttFromForeground()
        }
    }

    private fun maybeLaunchLockScreenPttFromForeground() {
        if (LivePttSessionManager.isLockScreenRestrictedByAdmin) return
        if (!DirectMessageNotificationPrefs.isLockScreenPttEnabled(this)) return
        if (Firebase.auth.currentUser == null) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastLockScreenLaunchMs < 1_500L) return
        lastLockScreenLaunchMs = now
        val lockIntent = Intent(this, com.example.media.LockScreenPttActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        runCatching {
            if (!isActivityForeground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic().apply {
                    setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                }
                val pendingIntent = PendingIntent.getActivity(
                    this,
                    4410,
                    lockIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    options.toBundle()
                )
                pendingIntent.send()
            } else {
                startActivity(lockIntent)
            }
        }.onFailure {
            runCatching { startActivity(lockIntent) }.onFailure { fallbackErr ->
                Log.w("MainActivity", "Unable to launch LockScreenPttActivity on screen lock", fallbackErr)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val trace = android.util.Log.getStackTraceString(throwable).take(1800)
                getSharedPreferences("vox_crash_diagnostics", Context.MODE_PRIVATE)
                    .edit()
                    .putString("last_crash_trace", "${throwable.javaClass.simpleName}: ${throwable.message}\n\n$trace")
                    .commit()
            }
            prevHandler?.uncaughtException(thread, throwable)
        }
        runCatching {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        runCatching {
            com.example.ui.theme.AppThemePreferences.ensureLoaded(this)
            com.example.ui.theme.AppLayoutPreferences.ensureLoaded(this)
            com.example.ui.theme.DisplayScalePreferences.ensureLoaded(this)
            LivePttSessionManager.syncAudioPrefs(this)
        }.onFailure { err ->
            Log.e("MainActivity", "syncAudioPrefs failed in onCreate", err)
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (GlobalFloatingVideoManager.activeSession.value != null && enterFloatingVideoPipMode()) {
                    return
                }
                val keepAliveInBackground =
                    DirectMessageNotificationPrefs.isLockScreenPttEnabled(this@MainActivity) ||
                        LivePttSessionManager.isConnected.value ||
                        PrivateVoiceCallSessionManager.isVoiceCallActive.value
                if (keepAliveInBackground) {
                    moveTaskToBack(true)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
        if (!screenOffReceiverRegistered) {
            runCatching {
                val screenFilter = IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                }
                ContextCompat.registerReceiver(
                    this,
                    foregroundScreenOffReceiver,
                    screenFilter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                screenOffReceiverRegistered = true
            }
        }
        if (!pipActionReceiverRegistered) {
            runCatching {
                val pipFilter = IntentFilter().apply {
                    addAction(ACTION_PIP_FLIP_CAMERA)
                    addAction(ACTION_PIP_CLOSE_VIDEO)
                }
                ContextCompat.registerReceiver(
                    this,
                    pipActionReceiver,
                    pipFilter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                pipActionReceiverRegistered = true
            }
        }
        runCatching {
            handleNotificationIntent(intent)
        }.onFailure { err ->
            Log.w("MainActivity", "handleNotificationIntent failed safely", err)
        }
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                ),
                navigationBarStyle = SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            )
        }
        runCatching {
            getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                .edit()
                .remove("last_trace")
                .apply()
        }
        setContent {
            val targetDmThreadId by pendingDmThreadId.collectAsStateWithLifecycle()
            val targetUserProfileId by pendingUserProfileId.collectAsStateWithLifecycle()
            val targetRoomId by pendingRoomId.collectAsStateWithLifecycle()
            val targetAddUserPttThreadId by pendingAddUserPttThreadId.collectAsStateWithLifecycle()
            val targetAddUserVoiceCallThreadId by pendingAddUserVoiceCallThreadId.collectAsStateWithLifecycle()
            val targetAcceptVoiceCallThreadId by pendingAcceptVoiceCallThreadId.collectAsStateWithLifecycle()
            val targetAcceptLivePttInviteThreadId by pendingAcceptLivePttInviteThreadId.collectAsStateWithLifecycle()
            val pipMode by isInPipMode.collectAsStateWithLifecycle()
            VoxStageRoot(
                pendingDmThreadId = targetDmThreadId,
                onConsumePendingDmThread = { _pendingDmThreadId.value = null },
                pendingUserProfileId = targetUserProfileId,
                onConsumePendingUserProfile = { _pendingUserProfileId.value = null },
                pendingRoomId = targetRoomId,
                onConsumePendingRoom = { _pendingRoomId.value = null },
                pendingAddUserPttThreadId = targetAddUserPttThreadId,
                onConsumePendingAddUserPttThread = { _pendingAddUserPttThreadId.value = null },
                pendingAddUserVoiceCallThreadId = targetAddUserVoiceCallThreadId,
                onConsumePendingAddUserVoiceCallThread = { _pendingAddUserVoiceCallThreadId.value = null },
                pendingAcceptVoiceCallThreadId = targetAcceptVoiceCallThreadId,
                onConsumePendingAcceptVoiceCallThread = { _pendingAcceptVoiceCallThreadId.value = null },
                pendingAcceptLivePttInviteThreadId = targetAcceptLivePttInviteThreadId,
                onConsumePendingAcceptLivePttInviteThread = { _pendingAcceptLivePttInviteThreadId.value = null },
                isInPipMode = pipMode,
                onEnterPipMode = { enterFloatingVideoPipMode() }
            )
            val crashPrefs = androidx.compose.runtime.remember {
                getSharedPreferences("vox_crash_diagnostics", Context.MODE_PRIVATE)
            }
            var lastCrashText by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf<String?>(null)
            }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                val stored = runCatching {
                    crashPrefs.getString("last_crash_trace", null)
                        ?: crashPrefs.getString("last_crash", null)
                }.getOrNull()
                if (!stored.isNullOrBlank()) {
                    lastCrashText = stored.take(1800)
                    runCatching {
                        crashPrefs.edit()
                            .remove("last_crash_trace")
                            .remove("last_crash")
                            .apply()
                    }
                }
            }
            lastCrashText?.let { crash ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { lastCrashText = null },
                    title = { androidx.compose.material3.Text("Last Crash Report") },
                    text = {
                        androidx.compose.foundation.text.BasicText(
                            text = crash,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = { lastCrashText = null }) {
                            androidx.compose.material3.Text("Dismiss")
                        }
                    }
                )
            }

        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !isInPictureInPictureMode &&
            GlobalFloatingVideoManager.activeSession.value != null
        ) {
            enterFloatingVideoPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        _isInPipMode.value = isInPictureInPictureMode
        if (!isInPictureInPictureMode &&
            lifecycle.currentState == Lifecycle.State.CREATED &&
            GlobalFloatingVideoManager.activeSession.value != null
        ) {
            val repo = runCatching {
                val dbId = getString(R.string.firestore_database_id)
                VoxStageRepository(FirebaseFirestore.getInstance(dbId))
            }.getOrNull()
            GlobalFloatingVideoManager.closeFloatingAndEndFeed(
                context = this,
                repository = repo,
                currentlyVisibleRoute = null
            )
        }
    }

    override fun onDestroy() {
        if (screenOffReceiverRegistered) {
            screenOffReceiverRegistered = false
            runCatching { unregisterReceiver(foregroundScreenOffReceiver) }
        }
        if (pipActionReceiverRegistered) {
            pipActionReceiverRegistered = false
            runCatching { unregisterReceiver(pipActionReceiver) }
        }
        if (isFinishing && !isChangingConfigurations) {
            com.example.media.AppConnectionShutdownManager.disconnectAllOnAppClose(
                context = applicationContext,
                reason = "main_activity_finished",
                waitForCloudCleanup = false
            )
        }
        super.onDestroy()
    }

    private fun isSoftKeyboardVisible(): Boolean {
        val decor = window?.decorView ?: return false
        val insets = androidx.core.view.ViewCompat.getRootWindowInsets(decor) ?: return false
        return insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val volumeDownPttOn = DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)
        val hasActiveLivePtt = LivePttSessionManager.hasActiveOrConnectingLivePttSession()
        val canHandleQuickVolume = volumeDownPttOn &&
            isActivityForeground &&
            !LivePttSessionManager.isAppInBackground.value &&
            !LivePttSessionManager.isLockScreenVolumeAdjustActive.value &&
            (!isSoftKeyboardVisible() || hasActiveLivePtt)
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && canHandleQuickVolume) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    val nowMs = SystemClock.elapsedRealtime()
                    LivePttSessionManager.lastForegroundKeyVolumeDownMs = nowMs
                    if (isVolumeDownPttHeld) {
                        return true
                    }
                    if (event.repeatCount == 0) {
                        if (LivePttSessionManager.onVolumeDownHardwarePressCheckQuickVolume(this, nowMs)) {
                            isVolumeDownPttHeld = false
                            LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
                            LivePttSessionManager.adjustActiveStreamVolume(
                                this,
                                android.media.AudioManager.ADJUST_LOWER
                            )
                            return true
                        }
                        LivePttSessionManager.isForegroundKeyVolumeDownHeld = true
                        if (LivePttSessionManager.handleHardwarePttKey(this, pressed = true)) {
                            isVolumeDownPttHeld = true
                            LivePttSessionManager.triggerPttHaptic(this)
                            return true
                        } else {
                            LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
                        }
                    } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                        LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                        LivePttSessionManager.adjustActiveStreamVolume(
                            this,
                            android.media.AudioManager.ADJUST_LOWER
                        )
                        return true
                    } else if (hasActiveLivePtt ||
                        LivePttSessionManager.isHardwarePttTargetActive() ||
                        LivePttSessionManager.isTransmitting.value
                    ) {
                        return true
                    }
                }
                KeyEvent.ACTION_UP -> {
                    val nowMs = SystemClock.elapsedRealtime()
                    LivePttSessionManager.lastForegroundKeyVolumeDownMs = nowMs
                    if (isVolumeDownPttHeld) {
                        isVolumeDownPttHeld = false
                        LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
                        LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
                        return true
                    } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                        return true
                    } else if (LivePttSessionManager.isHardwarePttTargetActive() ||
                        (hasActiveLivePtt && LivePttSessionManager.isTransmitting.value)
                    ) {
                        LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
                        LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
                        return true
                    }
                }
            }
        } else if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP && canHandleQuickVolume) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    val nowMs = SystemClock.elapsedRealtime()
                    if (event.repeatCount == 0) {
                        if (LivePttSessionManager.onVolumeUpHardwarePressCheckQuickVolume(this, nowMs)) {
                            isVolumeDownPttHeld = false
                            LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
                            LivePttSessionManager.adjustActiveStreamVolume(
                                this,
                                android.media.AudioManager.ADJUST_RAISE
                            )
                            return true
                        }
                    } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                        LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                        LivePttSessionManager.adjustActiveStreamVolume(
                            this,
                            android.media.AudioManager.ADJUST_RAISE
                        )
                        return true
                    }
                }
                KeyEvent.ACTION_UP -> {
                    if (LivePttSessionManager.isQuickVolumeAdjustWindowActive()) {
                        return true
                    }
                }
            }
        } else if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && isVolumeDownPttHeld) {
            releaseVolumeDownPttIfHeld()
            if (event.action == KeyEvent.ACTION_UP) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun releaseVolumeDownPttIfHeld() {
        if (isVolumeDownPttHeld) {
            isVolumeDownPttHeld = false
            LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
            LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
        }
    }

    override fun onStart() {
        super.onStart()
        isActivityForeground = true
        com.example.notifications.VoxStageNotificationState.isMainActivityForeground = true
        com.example.notifications.VoxStageNotificationState.isAppInForeground = true
        runCatching { com.example.notifications.VolVttIncomingBannerOverlayManager.dismiss() }
        runCatching { com.example.media.AppConnectionShutdownManager.onAppOpened(this) }
            .onFailure { Log.e("MainActivity", "onAppOpened failed", it) }
        runCatching { LivePttSessionManager.onAppForegrounded(applicationContext) }
            .onFailure { Log.e("MainActivity", "onAppForegrounded failed", it) }
        if (PrivateCallForegroundService.isRunning) {
            runCatching { PrivateCallForegroundService.hideFloatingPttOverlay(applicationContext) }
            runCatching { PrivateCallForegroundService.refreshOverlayVisibility(applicationContext) }
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityForeground = true
        com.example.notifications.VoxStageNotificationState.isMainActivityForeground = true
        com.example.notifications.VoxStageNotificationState.isAppInForeground = true
        if (LivePttSessionManager.isLockScreenOpen.value || com.example.notifications.VoxStageNotificationState.isLockScreenOpen) {
            runCatching { LivePttSessionManager.setLockScreenOpen(applicationContext, false) }
        }
        if (LivePttSessionManager.isAppInBackground.value) {
            runCatching { LivePttSessionManager.onAppForegrounded(applicationContext) }
        }
        if (PrivateCallForegroundService.isRunning) {
            runCatching { PrivateCallForegroundService.refreshOverlayVisibility(applicationContext) }
        }
    }

    override fun onPause() {
        releaseVolumeDownPttIfHeld()
        val pm = getSystemService(POWER_SERVICE) as? PowerManager
        val km = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        if (pm?.isInteractive == false || km?.isKeyguardLocked == true) {
            runCatching { com.example.notifications.VolVttIncomingBannerOverlayManager.dismiss() }
            maybeLaunchLockScreenPttFromForeground()
        }
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            releaseVolumeDownPttIfHeld()
        }
    }

    override fun onStop() {
        isActivityForeground = false
        com.example.notifications.VoxStageNotificationState.isMainActivityForeground = false
        runCatching { releaseVolumeDownPttIfHeld() }
        super.onStop()
        // Background transition is driven cleanly by ProcessLifecycleOwner.onStop in
        // VoxStageApplication so in-app activity transitions and pauses do not flicker overlays.
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val threadId = intent?.getStringExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID)
        if (!threadId.isNullOrBlank()) {
            _pendingDmThreadId.value = threadId
            intent.removeExtra(DirectMessageNotificationHelper.EXTRA_DM_THREAD_ID)
        }
        val profileUserId = intent?.getStringExtra(DirectMessageNotificationHelper.EXTRA_OPEN_USER_PROFILE_ID)
        if (!profileUserId.isNullOrBlank()) {
            _pendingUserProfileId.value = profileUserId
            intent.removeExtra(DirectMessageNotificationHelper.EXTRA_OPEN_USER_PROFILE_ID)
        }
        val roomId = intent?.getStringExtra(DirectMessageNotificationHelper.EXTRA_OPEN_ROOM_ID)
        if (!roomId.isNullOrBlank()) {
            _pendingRoomId.value = roomId
            intent.removeExtra(DirectMessageNotificationHelper.EXTRA_OPEN_ROOM_ID)
        }
        val addUserPttThreadId = intent?.getStringExtra(PrivateCallForegroundService.EXTRA_ADD_USER_PTT_THREAD_ID)
        if (!addUserPttThreadId.isNullOrBlank()) {
            _pendingAddUserPttThreadId.value = addUserPttThreadId
            intent.removeExtra(PrivateCallForegroundService.EXTRA_ADD_USER_PTT_THREAD_ID)
        }
        val addUserVoiceCallThreadId = intent?.getStringExtra(PrivateCallForegroundService.EXTRA_ADD_USER_VOICE_CALL_THREAD_ID)
        if (!addUserVoiceCallThreadId.isNullOrBlank()) {
            _pendingAddUserVoiceCallThreadId.value = addUserVoiceCallThreadId
            intent.removeExtra(PrivateCallForegroundService.EXTRA_ADD_USER_VOICE_CALL_THREAD_ID)
        }
        val acceptVoiceCallThreadId = intent?.getStringExtra(DirectMessageNotificationHelper.EXTRA_ACCEPT_VOICE_CALL_THREAD_ID)
        if (!acceptVoiceCallThreadId.isNullOrBlank()) {
            _pendingAcceptVoiceCallThreadId.value = acceptVoiceCallThreadId
            intent.removeExtra(DirectMessageNotificationHelper.EXTRA_ACCEPT_VOICE_CALL_THREAD_ID)
        }
        val acceptLivePttInviteThreadId = intent?.getStringExtra(DirectMessageNotificationHelper.EXTRA_ACCEPT_LIVE_PTT_INVITE_THREAD_ID)
        if (!acceptLivePttInviteThreadId.isNullOrBlank()) {
            _pendingAcceptLivePttInviteThreadId.value = acceptLivePttInviteThreadId
            intent.removeExtra(DirectMessageNotificationHelper.EXTRA_ACCEPT_LIVE_PTT_INVITE_THREAD_ID)
            intent.removeExtra(DirectMessageNotificationHelper.EXTRA_LIVE_PTT_INVITE_ID)
        }
        val inviteUri = intent?.data
        if (inviteUri != null &&
            inviteUri.scheme.equals("vox", ignoreCase = true) &&
            inviteUri.host.equals("invite", ignoreCase = true)
        ) {
            val codeParam = inviteUri.getQueryParameter("code")
                ?: inviteUri.lastPathSegment
            if (!codeParam.isNullOrBlank()) {
                com.example.security.DeviceIdHelper.savePendingInviteCode(this, codeParam)
            }
            intent.data = null
        }
        val requestMicFromWidget = intent?.getBooleanExtra(EXTRA_REQUEST_MIC_PERMISSION, false) == true
        if (requestMicFromWidget) {
            intent?.removeExtra(EXTRA_REQUEST_MIC_PERMISSION)
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMic) {
                runCatching { widgetMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            } else {
                runCatching { com.example.widget.VoxPttWidgetProvider.requestUpdate(this) }
            }
        }
    }
}
