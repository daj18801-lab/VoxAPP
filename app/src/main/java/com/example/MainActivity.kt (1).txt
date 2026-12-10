package com.example

import android.Manifest
import android.app.Activity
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
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.speech.RecognizerIntent
import android.util.Log
import android.util.Rational
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhonelinkRing
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import com.example.ui.theme.ModAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.SubAccountLoginPrefs
import com.example.auth.TrialSession
import com.example.auth.TrialSessionManager
import com.example.auth.authStateFlow
import com.example.auth.signOutFromVoxStage
import com.example.billing.PlayBillingEvent
import com.example.billing.PlayBillingManager
import com.example.data.AdminPreviewMode
import com.example.data.AlertSeverity
import com.example.data.AppBroadcast
import com.example.data.AppConfig
import com.example.data.ChatRoom
import com.example.data.CreatorSubscription
import com.example.data.DirectoryEntry
import com.example.data.DmAccessPass
import com.example.data.Friendship
import com.example.data.StaffTier
import com.example.data.DmPolicy
import com.example.data.MinutePackType
import com.example.data.PointTransaction
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.RoomCategory
import com.example.data.RoomCoverKey
import com.example.data.RoomVisibility
import com.example.data.ProfilePost
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.Reel
import com.example.data.ReferralRecord
import com.example.data.SpotlightFrameColor
import com.example.data.UserSex
import com.example.data.ReportStatus
import com.example.data.RestrictableFeature
import com.example.data.SuspensionRequestStatus
import com.example.data.UiState
import com.example.data.UserAlert
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.data.DirectThread
import com.example.data.WorkOrderStatus
import com.example.media.ActiveRoomSessionManager
import com.example.media.CallRingtoneEngine
import com.example.media.FloatingVideoSourceType
import com.example.media.GlobalFloatingVideoManager
import com.example.media.LivePttSessionManager
import com.example.media.PreparedReelVideo
import com.example.media.PrivateCallForegroundService
import com.example.media.PrivateVoiceCallSessionManager
import com.example.media.ReelVideoHelper
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.DirectMessageSyncWorker
import com.example.notifications.IncomingInvitePopupEvent
import com.example.notifications.PresenceCoordinator
import com.example.security.DeviceBanManager
import com.example.ui.components.SuspendedAccountLoginPopup
import com.example.security.MessageSpamTracker
import com.example.ui.components.ActiveSessionPillKind
import com.example.ui.components.AddUserToDirectThreadDialog
import com.example.ui.components.CreateReelChooserDialog
import com.example.ui.components.FeatureRestrictedPlaceholder
import com.example.ui.components.FloatingPttOverlayBubble
import com.example.ui.components.FloatingResizableCameraWindow
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.NotificationPostViewerDialog
import com.example.ui.components.OwnerInvisiblePttListenBar
import com.example.ui.components.PersistentActiveSessionPill
import com.example.ui.components.PersistentSessionPillState
import com.example.ui.components.PipFullBleedFloatingVideoOverlay
import com.example.ui.components.RoomVideoStreamEntry
import com.example.ui.components.UserStoryGroup
import com.example.ui.components.GiftMinutePackDialog
import com.example.ui.components.GlobalChatNoticeState
import com.example.ui.components.LocalBusinessUserIds
import com.example.ui.components.LocalCustomNameColors
import com.example.ui.components.LocalGlobalChatNotice
import com.example.ui.components.LocalMiniUserPostsController
import com.example.ui.components.LocalMinutePackGiftController
import com.example.ui.components.LocalOpenReportedUserIds
import com.example.ui.components.LocalVipBadgeUserIds
import com.example.ui.components.MiniUserPostsController
import com.example.ui.components.MiniUserPostsDialog
import com.example.ui.components.MiniUserPostsTarget
import com.example.ui.components.MinutePackGiftController
import com.example.ui.components.MinutePackGiftTarget
import com.example.ui.components.LocalOpenSafetyReportsByUserId
import com.example.ui.components.LocalProUserIds
import com.example.ui.components.LocalProfileViewRecorder
import com.example.ui.components.LocalSpotlightFrameByUserId
import com.example.ui.components.LocalStaffUserQuickActions
import com.example.ui.components.LocalViewerIsStaff
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.ProfileViewRecorder
import com.example.ui.components.ReelCameraRecorderDialog
import com.example.ui.components.ReelStudioEditorDialog
import com.example.ui.components.StaffUserQuickControlsDialogHost
import com.example.ui.components.ThemedInAppNotificationDialog
import com.example.ui.components.TopSnackbarOverlay
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.rememberStaffUserQuickController
import com.example.ui.components.showTopMessage
import com.example.ui.navigation.NavOriginIcon
import com.example.ui.navigation.NavigationBreadcrumbManager
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.CompanyTeamConsoleScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.DiscoverUsersScreen
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppLayoutPreferences
import com.example.ui.theme.AppThemePreferences
import com.example.ui.screens.EmployeeWorkHubScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.RoomScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.TrialVoxStageApp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxStageTheme
import com.example.viewmodel.DirectChatViewModel
import com.example.viewmodel.DmVideoJoinMode
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.PendingDmVideoJoinRequest
import com.example.viewmodel.PendingDmVideoJoinStore
import com.example.viewmodel.PendingDmVoiceCallStore
import com.example.viewmodel.RoomViewModel
import com.example.viewmodel.UserProfileViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val ROUTE_CHATS = "chats"
const val ROUTE_REELS = "reels"
const val ROUTE_DISCOVER_USERS = "discover_users"
const val ROUTE_FRIENDS = "friends"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_SAFETY = "safety"
const val ROUTE_PROFILE = "profile"
const val ROUTE_WORK_HUB = "work_hub"
const val ROUTE_COMPANY_TEAM = "company_team"
const val ROUTE_USER_PROFILE = "user/{userId}"
const val ROUTE_DM = "dm/{threadId}?invisible={invisible}"
const val ROUTE_ROOM = "room/{roomId}"

private fun dmRoute(threadId: String, invisible: Boolean = false): String =
    "dm/$threadId?invisible=$invisible"

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topDestinations = listOf(
    TopDestination(ROUTE_CHATS, "Chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    TopDestination(ROUTE_DISCOVER_USERS, "Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover_users"),
    TopDestination(ROUTE_REELS, "Reels", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_reels"),
    TopDestination(ROUTE_DISCOVER, "Rooms", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_discover"),
    TopDestination(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

private val subAccountTopDestinations = listOf(
    TopDestination(ROUTE_CHATS, "Team DM", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    TopDestination(ROUTE_WORK_HUB, "Work", Icons.AutoMirrored.Rounded.Assignment, Icons.AutoMirrored.Outlined.Assignment, "nav_work_hub"),
    TopDestination(ROUTE_FRIENDS, "Team", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_team_friends"),
    TopDestination(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

private val businessOwnerTopDestinations = listOf(
    TopDestination(ROUTE_CHATS, "Chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    TopDestination(ROUTE_COMPANY_TEAM, "Company", Icons.Rounded.Business, Icons.Outlined.Business, "nav_company_team"),
    TopDestination(ROUTE_FRIENDS, "Friends", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_friends"),
    TopDestination(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

private fun triggerUrgentBuzzVibration(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            vibrator?.vibrate(VibrationEffect.createOneShot(700L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(700L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(700L)
            }
        }
    } catch (e: Exception) {
        Log.e("MainActivity", "Buzz vibration failed", e)
    }
}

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
    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode = _isInPipMode.asStateFlow()
    private var isVolumeDownPttHeld = false
    private var isActivityForeground = false
    private var lastLockScreenLaunchMs = 0L
    private var screenOffReceiverRegistered = false
    private var pipActionReceiverRegistered = false

    companion object {
        private const val ACTION_PIP_FLIP_CAMERA = "com.example.ACTION_PIP_FLIP_CAMERA"
        private const val ACTION_PIP_CLOSE_VIDEO = "com.example.ACTION_PIP_CLOSE_VIDEO"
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
            // Always launch when foregrounded, or act as fallback if the background service isn't armed.
            if (!isActivityForeground && com.example.media.PrivateCallForegroundService.isPttMode) return
            maybeLaunchLockScreenPttFromForeground()
        }
    }

    private fun maybeLaunchLockScreenPttFromForeground() {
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
        }.onFailure { err ->
            runCatching { startActivity(lockIntent) }.onFailure { fallbackErr ->
                Log.w("MainActivity", "Unable to launch LockScreenPttActivity on screen lock", fallbackErr)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        LivePttSessionManager.syncAudioPrefs(this)
        // Register lowest-priority root back handler BEFORE setContent so NavHost & dialogs
        // still consume back presses first. When at root, minimize to background instead of
        // finishing MainActivity while Lock Screen PTT, live PTT, or a call is active so the
        // lock screen stays armed the next time the phone locks.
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
        handleNotificationIntent(intent)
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
        setContent {
            val targetDmThreadId by pendingDmThreadId.collectAsStateWithLifecycle()
            val targetUserProfileId by pendingUserProfileId.collectAsStateWithLifecycle()
            val targetRoomId by pendingRoomId.collectAsStateWithLifecycle()
            val targetAddUserPttThreadId by pendingAddUserPttThreadId.collectAsStateWithLifecycle()
            val targetAddUserVoiceCallThreadId by pendingAddUserVoiceCallThreadId.collectAsStateWithLifecycle()
            val targetAcceptVoiceCallThreadId by pendingAcceptVoiceCallThreadId.collectAsStateWithLifecycle()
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
                isInPipMode = pipMode,
                onEnterPipMode = { enterFloatingVideoPipMode() }
            )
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
            // User swiped/dismissed the PiP window instead of expanding back to VOX — end floating feed cleanly.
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
            DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)
        ) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    if (event.repeatCount == 0) {
                        if (LivePttSessionManager.handleHardwarePttKey(this, pressed = true)) {
                            isVolumeDownPttHeld = true
                            LivePttSessionManager.triggerPttHaptic(this)
                            return true
                        }
                    } else if (isVolumeDownPttHeld) {
                        return true
                    }
                }
                KeyEvent.ACTION_UP -> {
                    if (isVolumeDownPttHeld) {
                        isVolumeDownPttHeld = false
                        LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
                        return true
                    }
                }
            }
        } else if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && isVolumeDownPttHeld) {
            releaseVolumeDownPttIfHeld()
        }
        return super.dispatchKeyEvent(event)
    }

    private fun releaseVolumeDownPttIfHeld() {
        if (isVolumeDownPttHeld) {
            isVolumeDownPttHeld = false
            LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
        }
    }

    override fun onStart() {
        super.onStart()
        isActivityForeground = true
        runCatching { com.example.notifications.VolVttIncomingBannerOverlayManager.dismiss() }
        runCatching { com.example.media.AppConnectionShutdownManager.onAppOpened(this) }
            .onFailure { Log.e("MainActivity", "onAppOpened failed", it) }
        runCatching { LivePttSessionManager.onAppForegrounded(applicationContext) }
            .onFailure { Log.e("MainActivity", "onAppForegrounded failed", it) }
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
        runCatching { releaseVolumeDownPttIfHeld() }
        super.onStop()
        runCatching { LivePttSessionManager.onAppBackgrounded(applicationContext) }
            .onFailure { Log.e("MainActivity", "onAppBackgrounded failed", it) }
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
    }
}

@Composable
fun VoxStageRoot(
    pendingDmThreadId: String? = null,
    onConsumePendingDmThread: () -> Unit = {},
    pendingUserProfileId: String? = null,
    onConsumePendingUserProfile: () -> Unit = {},
    pendingRoomId: String? = null,
    onConsumePendingRoom: () -> Unit = {},
    pendingAddUserPttThreadId: String? = null,
    onConsumePendingAddUserPttThread: () -> Unit = {},
    pendingAddUserVoiceCallThreadId: String? = null,
    onConsumePendingAddUserVoiceCallThread: () -> Unit = {},
    pendingAcceptVoiceCallThreadId: String? = null,
    onConsumePendingAcceptVoiceCallThread: () -> Unit = {},
    isInPipMode: Boolean = false,
    onEnterPipMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    val firestoreDatabaseId = remember(context) {
        context.getString(R.string.firestore_database_id)
    }
    val publicConfigRepo = remember(firestoreDatabaseId) {
        VoxStageRepository(FirebaseFirestore.getInstance(firestoreDatabaseId))
    }
    val appConfig by publicConfigRepo.observeAppConfig().collectAsStateWithLifecycle(initialValue = AppConfig())

    var activeTrialSession by remember {
        mutableStateOf<TrialSession?>(TrialSessionManager.getActiveValidSession(context))
    }
    var trialNoticeMessage by remember { mutableStateOf<String?>(null) }
    var pendingAdminRelogin by remember { mutableStateOf(false) }

    val rootLifecycleOwner = LocalLifecycleOwner.current
    var showFirstOpenOverlayDialog by remember(context) {
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !Settings.canDrawOverlays(context) &&
                !DirectMessageNotificationPrefs.hasPromptedOverlayOnFirstOpen(context)
        )
    }
    DisposableEffect(rootLifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                Settings.canDrawOverlays(context)
            ) {
                DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
                showFirstOpenOverlayDialog = false
            }
        }
        rootLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { rootLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        AppThemePreferences.ensureLoaded(context)
    }
    val selectedSignedOutTheme by AppThemePreferences.selectedTheme.collectAsStateWithLifecycle()

    if (user == null) {
        LaunchedEffect(Unit) {
            com.example.media.AppConnectionShutdownManager.resetLoginSessionState()
            runCatching { CallRingtoneEngine.stopAll() }
            runCatching { PrivateVoiceCallSessionManager.endAnyActiveCallForAppClose(context) }
            runCatching { LivePttSessionManager.disconnectAllForAppClose(context) }
            runCatching { ActiveRoomSessionManager.clearAllForShutdown() }
        }
        val activeSignedOutTheme = remember(selectedSignedOutTheme) {
            AppThemePreferences.resolveTheme(selectedSignedOutTheme, nightModeEnabled = false)
        }
        LaunchedEffect(activeSignedOutTheme.isDark) {
            (context as? ComponentActivity)?.enableEdgeToEdge(
                statusBarStyle = if (!activeSignedOutTheme.isDark) {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                },
                navigationBarStyle = if (!activeSignedOutTheme.isDark) {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                }
            )
        }
        val currentTrial = activeTrialSession
        VoxStageTheme(
            darkTheme = activeSignedOutTheme.isDark,
            themeOption = activeSignedOutTheme
        ) {
            if (currentTrial != null && appConfig.trialLoginsEnabled && !currentTrial.isExpired()) {
                TrialVoxStageApp(
                    trialSession = currentTrial,
                    appConfig = appConfig,
                    onExitToGoogleSignIn = { reason ->
                        TrialSessionManager.deactivateTrial(context)
                        activeTrialSession = null
                        trialNoticeMessage = reason
                    }
                )
            } else {
                if (currentTrial != null) {
                    TrialSessionManager.deactivateTrial(context)
                    activeTrialSession = null
                }
                AuthScreen(
                    appConfig = appConfig,
                    trialNoticeMessage = trialNoticeMessage,
                    pendingAdminRelogin = pendingAdminRelogin,
                    onAdminReloginHandled = { pendingAdminRelogin = false },
                    onAuthSuccess = {
                        com.example.media.AppConnectionShutdownManager.resetLoginSessionState()
                        trialNoticeMessage = null
                        activeTrialSession = null
                        pendingAdminRelogin = false
                    },
                    onTrialLoginStarted = { startedSession ->
                        trialNoticeMessage = null
                        activeTrialSession = startedSession
                    }
                )
            }
            if (showFirstOpenOverlayDialog && currentTrial != null) {
                FirstOpenOverlayPermissionDialog(
                    onOpenSettings = {
                        DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
                        showFirstOpenOverlayDialog = false
                        openAlwaysOnTopSettings(context)
                    },
                    onDismiss = {
                        DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
                        showFirstOpenOverlayDialog = false
                    }
                )
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedVoxStageApp(
                currentUserId = uid,
                initialDisplayName = user.displayName ?: "Studio Host",
                initialEmail = user.email ?: "",
                initialEmailVerified = user.isEmailVerified,
                pendingDmThreadId = pendingDmThreadId,
                onConsumePendingDmThread = onConsumePendingDmThread,
                pendingUserProfileId = pendingUserProfileId,
                onConsumePendingUserProfile = onConsumePendingUserProfile,
                pendingRoomId = pendingRoomId,
                onConsumePendingRoom = onConsumePendingRoom,
                pendingAddUserPttThreadId = pendingAddUserPttThreadId,
                onConsumePendingAddUserPttThread = onConsumePendingAddUserPttThread,
                pendingAddUserVoiceCallThreadId = pendingAddUserVoiceCallThreadId,
                onConsumePendingAddUserVoiceCallThread = onConsumePendingAddUserVoiceCallThread,
                pendingAcceptVoiceCallThreadId = pendingAcceptVoiceCallThreadId,
                onConsumePendingAcceptVoiceCallThread = onConsumePendingAcceptVoiceCallThread,
                isInPipMode = isInPipMode,
                onEnterPipMode = onEnterPipMode,
                onRequestAdminRelogin = {
                    pendingAdminRelogin = true
                    trialNoticeMessage = "Admin preview closed — signing you back in as Admin."
                }
            )
        }
    }
}

private fun openAlwaysOnTopSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
    val pkgIntent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    ).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching {
        context.startActivity(pkgIntent)
    }.isSuccess
    if (!opened) {
        val fallback = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

@Composable
private fun FirstOpenOverlayPermissionDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("first_open_overlay_permission_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = "Display over other apps",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Allow Always On Top",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "Enable \"Display over other apps\" (Always on top) in your phone settings so VOX Floating Push-to-Talk and urgent alerts can stay accessible while you use other apps.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("first_open_overlay_open_settings_button")
            ) {
                Text("Open Settings")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("first_open_overlay_not_now_button")
            ) {
                Text("Not Now")
            }
        }
    )
}

@Composable
private fun AuthenticatedVoxStageApp(
    currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialEmailVerified: Boolean,
    pendingDmThreadId: String?,
    onConsumePendingDmThread: () -> Unit,
    pendingUserProfileId: String? = null,
    onConsumePendingUserProfile: () -> Unit = {},
    pendingRoomId: String? = null,
    onConsumePendingRoom: () -> Unit = {},
    pendingAddUserPttThreadId: String? = null,
    onConsumePendingAddUserPttThread: () -> Unit = {},
    pendingAddUserVoiceCallThreadId: String? = null,
    onConsumePendingAddUserVoiceCallThread: () -> Unit = {},
    pendingAcceptVoiceCallThreadId: String? = null,
    onConsumePendingAcceptVoiceCallThread: () -> Unit = {},
    isInPipMode: Boolean = false,
    onEnterPipMode: () -> Unit = {},
    onRequestAdminRelogin: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Offload login-time stale session cleanup to an IO coroutine so initial composition is never blocked on the main thread.
    LaunchedEffect(currentUserId) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                com.example.media.AppConnectionShutdownManager.clearAllOnLoginIfNeeded(
                    context.applicationContext,
                    currentUserId
                )
            }.onFailure { err ->
                Log.e("MainActivity", "clearAllOnLoginIfNeeded failed", err)
            }
        }
    }
    val isClearingOnLogin by com.example.media.AppConnectionShutdownManager.isClearingOnLogin.collectAsStateWithLifecycle()

    val firestoreDatabaseId = remember(context) {
        context.getString(R.string.firestore_database_id)
    }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(firestoreDatabaseId)
                MainViewModel(
                    repository = VoxStageRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    initialEmail = initialEmail,
                    initialEmailVerified = initialEmailVerified
                )
            }
        }
    )

    val realStaffCapabilities by mainViewModel.realStaffCapabilities.collectAsStateWithLifecycle()
    val staffCapabilities by mainViewModel.staffCapabilities.collectAsStateWithLifecycle()
    val adminPreviewMode by mainViewModel.adminPreviewMode.collectAsStateWithLifecycle()
    val realUserProfileState by mainViewModel.realUserProfileState.collectAsStateWithLifecycle()
    val userProfileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val directThreadsState by mainViewModel.directThreadsState.collectAsStateWithLifecycle()
    val friendships by mainViewModel.friendshipsState.collectAsStateWithLifecycle()
    val directoryEntries by mainViewModel.userDirectoryState.collectAsStateWithLifecycle()
    val myPostsState by mainViewModel.myPostsState.collectAsStateWithLifecycle()
    val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()
    val activeStories by mainViewModel.activeStoriesState.collectAsStateWithLifecycle()
    val followerCountsByUserId by mainViewModel.followerCountsByUserId.collectAsStateWithLifecycle()
    val myFollowers by mainViewModel.myFollowersState.collectAsStateWithLifecycle()
    val myFollowing by mainViewModel.myFollowingState.collectAsStateWithLifecycle()
    val isPublishingPost by mainViewModel.isPublishingPost.collectAsStateWithLifecycle()
    val isUpdatingProfilePhoto by mainViewModel.isUpdatingPhoto.collectAsStateWithLifecycle()
    val isWalletBusy by mainViewModel.isProcessingWallet.collectAsStateWithLifecycle()
    val mySubscriptions by mainViewModel.mySubscriptionsState.collectAsStateWithLifecycle()
    val myTransactions by mainViewModel.myTransactionsState.collectAsStateWithLifecycle()
    val publicRoomsState by mainViewModel.publicRoomsState.collectAsStateWithLifecycle()
    val safetyReportsState by mainViewModel.safetyReportsState.collectAsStateWithLifecycle()
    val unreadAlerts by mainViewModel.unreadAlertsState.collectAsStateWithLifecycle()
    val allAlerts by mainViewModel.allAlertsState.collectAsStateWithLifecycle()
    val staffRoles by mainViewModel.staffRolesState.collectAsStateWithLifecycle()
    val staffInvites by mainViewModel.staffInvitesState.collectAsStateWithLifecycle()
    val appConfig by mainViewModel.appConfigState.collectAsStateWithLifecycle()
    val officialVoxChatRoom by mainViewModel.officialVoxChatRoomState.collectAsStateWithLifecycle()
    val refundReports by mainViewModel.refundReportsState.collectAsStateWithLifecycle()
    val perkGrants by mainViewModel.perkGrantsState.collectAsStateWithLifecycle()
    val staffActionLogs by mainViewModel.staffActionLogsState.collectAsStateWithLifecycle()
    val globalChatNotice by mainViewModel.globalChatNoticeState.collectAsStateWithLifecycle()
    var dismissedGlobalNoticeAtMillis by remember { mutableLongStateOf(0L) }
    val allTransactions by mainViewModel.allTransactionsState.collectAsStateWithLifecycle()
    val allCreatorSubscriptions by mainViewModel.allCreatorSubscriptionsState.collectAsStateWithLifecycle()
    val allUsers by mainViewModel.allUsersState.collectAsStateWithLifecycle()
    val appBroadcasts by mainViewModel.appBroadcastsState.collectAsStateWithLifecycle()
    val massVoxMessages by mainViewModel.massVoxMessagesState.collectAsStateWithLifecycle()
    val pendingRoomTransfer by mainViewModel.pendingRoomTransferState.collectAsStateWithLifecycle()
    val incomingWorkOrders by mainViewModel.incomingWorkOrdersState.collectAsStateWithLifecycle()
    val teamWorkOrders by mainViewModel.teamWorkOrdersState.collectAsStateWithLifecycle()
    val myEmployeeRequests by mainViewModel.myEmployeeRequestsState.collectAsStateWithLifecycle()
    val teamEmployeeRequests by mainViewModel.teamEmployeeRequestsState.collectAsStateWithLifecycle()
    val myModerationFile by mainViewModel.myModerationFileState.collectAsStateWithLifecycle()
    val allModerationFiles by mainViewModel.allModerationFilesState.collectAsStateWithLifecycle()
    val suspensionRequests by mainViewModel.suspensionRequestsState.collectAsStateWithLifecycle()
    val adminNotifications by mainViewModel.adminNotificationsState.collectAsStateWithLifecycle()
    val allDeviceRecords by mainViewModel.allDeviceRecordsState.collectAsStateWithLifecycle()
    val supportTickets by mainViewModel.supportTicketsState.collectAsStateWithLifecycle()
    val profileViews by mainViewModel.profileViewsState.collectAsStateWithLifecycle()
    val companySubAccounts by mainViewModel.companySubAccountsState.collectAsStateWithLifecycle()
    val myCompanySubAccount by mainViewModel.myCompanySubAccountState.collectAsStateWithLifecycle()
    val companySubAccountDms by mainViewModel.companySubAccountDmsState.collectAsStateWithLifecycle()
    val myCompanyCodes by mainViewModel.myCompanyCodesState.collectAsStateWithLifecycle()
    val businessHelpThreads by mainViewModel.businessHelpThreadsState.collectAsStateWithLifecycle()
    val incomingReferral by mainViewModel.incomingReferralState.collectAsStateWithLifecycle()
    val invitedReferrals by mainViewModel.invitedReferralsState.collectAsStateWithLifecycle()
    val nowClockMs = rememberPresenceClockMillis()

    val playBillingManager = remember(context) { PlayBillingManager(context) }
    DisposableEffect(playBillingManager) {
        try {
            playBillingManager.startConnection()
        } catch (e: Exception) {
            Log.e("MainActivity", "PlayBilling startConnection failed", e)
        }
        onDispose {
            try {
                playBillingManager.endConnection()
            } catch (e: Exception) {
                Log.e("MainActivity", "PlayBilling endConnection failed", e)
            }
        }
    }

    val realUserProfile = (realUserProfileState as? UiState.Success)?.data
    val userProfile = (userProfileState as? UiState.Success)?.data
    val isSubAccount = false
    val isLockScreenDndOn by LivePttSessionManager.isLockScreenDndEnabled.collectAsStateWithLifecycle()
    val isDndActive = (userProfile?.doNotDisturb == true) || isLockScreenDndOn
    val latestIsDndActive by rememberUpdatedState(isDndActive)
    val handleToggleDoNotDisturb: (Boolean) -> Unit = { enabled ->
        mainViewModel.setDoNotDisturb(enabled)
        LivePttSessionManager.setLockScreenDndEnabled(context, enabled)
    }
    val allDirectThreads = remember(directThreadsState) {
        (directThreadsState as? UiState.Success)?.data.orEmpty()
    }
    val companyThread: com.example.data.DirectThread? = null
    val isBusinessAccount = false
    val canManageCompany = false
    val isCompanySupervisor = false
    val unackWorkOrdersCount = 0
    val nightModeEnabled = userProfile?.nightModeEnabled ?: false
    LaunchedEffect(Unit) {
        AppThemePreferences.ensureLoaded(context)
        AppLayoutPreferences.ensureLoaded(context)
    }
    val selectedAppTheme by AppThemePreferences.selectedTheme.collectAsStateWithLifecycle()
    val selectedAppLayout by AppLayoutPreferences.selectedLayout.collectAsStateWithLifecycle()
    var globalVipProExpiryTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(appConfig.globalVipProUntilMillis, appConfig.globalVipProNote) {
        com.example.data.GlobalVipProEventState.updateFromConfig(appConfig)
        val remainingMs = appConfig.globalVipProUntilMillis - System.currentTimeMillis()
        if (remainingMs > 0L) {
            delay(remainingMs + 300L)
            globalVipProExpiryTick += 1
        }
    }
    val isGlobalVipProEventActive = remember(appConfig.globalVipProUntilMillis, globalVipProExpiryTick, nowClockMs) {
        appConfig.isGlobalVipProActive(nowClockMs)
    }
    val allowCustomAppThemes = remember(userProfile, staffCapabilities.tier, isGlobalVipProEventActive) {
        userProfile?.hasCustomAppThemes(staffCapabilities.tier) ?: staffCapabilities.isStaff
    }
    val allowCustomAppLayouts = remember(userProfile, staffCapabilities.tier, isGlobalVipProEventActive) {
        userProfile?.canCustomizeAppLayout(staffCapabilities.tier) ?: staffCapabilities.isStaff
    }
    val activeAppTheme = remember(selectedAppTheme, nightModeEnabled, allowCustomAppThemes) {
        AppThemePreferences.resolveTheme(selectedAppTheme, nightModeEnabled, allowCustomAppThemes)
    }
    val activeAppLayout = remember(selectedAppLayout, allowCustomAppLayouts) {
        AppLayoutPreferences.resolveLayout(selectedAppLayout, allowCustomAppLayouts)
    }
    LaunchedEffect(activeAppTheme) {
        AppThemePreferences.setResolvedThemeCache(context, activeAppTheme)
    }
    LaunchedEffect(activeAppLayout) {
        AppLayoutPreferences.setResolvedLayoutCache(context, activeAppLayout)
    }
    val effectiveDarkTheme = activeAppTheme.isDark
    @Suppress("UNUSED_VARIABLE")
    val subscribedCreatorIds = remember(mySubscriptions) {
        mySubscriptions.filter { it.isCurrentlyActive() }.map { it.creatorId }.toSet()
    }

    var activePendingBizReg by remember(currentUserId) {
        mutableStateOf<SubAccountLoginPrefs.PendingBusinessRegistration?>(null)
    }
    var notifViewerPost by remember(currentUserId) { mutableStateOf<ProfilePost?>(null) }
    var notifViewerOpenComments by remember(currentUserId) { mutableStateOf(false) }
    var notifViewerStory by remember(currentUserId) { mutableStateOf<ProfilePost?>(null) }
    var notifViewerStoryOpenComments by remember(currentUserId) { mutableStateOf(false) }
    var globalProfilePeekUserId by remember(currentUserId) { mutableStateOf<String?>(null) }
    var addUserToPttThreadTarget by remember(currentUserId) { mutableStateOf<DirectThread?>(null) }
    var addUserToVoiceCallThreadTarget by remember(currentUserId) { mutableStateOf<DirectThread?>(null) }
    var showAgeVerificationDialog by remember(currentUserId) { mutableStateOf(false) }
    val reelsState by mainViewModel.reelsState.collectAsStateWithLifecycle()
    val isUploadingReel by mainViewModel.isUploadingReel.collectAsStateWithLifecycle()
    var pendingOpenReelId by remember(currentUserId) { mutableStateOf<String?>(null) }
    var showCreateReelChooser by remember(currentUserId) { mutableStateOf(false) }
    var showReelCameraRecorder by remember(currentUserId) { mutableStateOf(false) }
    var pendingCreateReelMedia by remember(currentUserId) { mutableStateOf<PreparedReelVideo?>(null) }
    var isPreparingReelMedia by remember(currentUserId) { mutableStateOf(false) }
    val myReelsPostedTodayCount = remember(reelsState, currentUserId) {
        val startOfTodayMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        (reelsState as? UiState.Success)?.data.orEmpty().count { reel ->
            reel.authorId == currentUserId && (reel.createdAt?.toDate()?.time ?: 0L) >= startOfTodayMs
        }
    }
    val isNewAccountSession by mainViewModel.isNewAccountSession.collectAsStateWithLifecycle()
    var dismissedQuickPermissionsThisSession by remember(currentUserId) { mutableStateOf(false) }
    var showNewUserPermissionsSetup by remember(currentUserId) {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasVideo = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        val hasFloatingReady = hasOverlay && DirectMessageNotificationPrefs.isFloatingPttEnabled(context)
        val missingMicOrVideo = !hasMic || !hasVideo
        val needsFirstSetup =
            !com.example.ui.components.VoxQuickStartPrefs.hasCompletedQuickPermissionsSetup(context, currentUserId) &&
                (!hasMic || !hasVideo || !hasFloatingReady)
        mutableStateOf(missingMicOrVideo || needsFirstSetup)
    }
    LaunchedEffect(currentUserId, isNewAccountSession) {
        if (dismissedQuickPermissionsThisSession) return@LaunchedEffect
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasVideo = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        val hasFloatingReady = hasOverlay && DirectMessageNotificationPrefs.isFloatingPttEnabled(context)
        if (!hasMic || !hasVideo) {
            showNewUserPermissionsSetup = true
        } else if (isNewAccountSession &&
            !hasFloatingReady &&
            !com.example.ui.components.VoxQuickStartPrefs.hasCompletedQuickPermissionsSetup(context, currentUserId)
        ) {
            showNewUserPermissionsSetup = true
        }
    }
    LaunchedEffect(showNewUserPermissionsSetup) {
        if (showNewUserPermissionsSetup) {
            DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
        }
    }
