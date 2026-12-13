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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.ui.components.LocalMiniUserPhotosController
import com.example.ui.components.LocalMiniUserPostsController
import com.example.ui.components.LocalMinutePackGiftController
import com.example.ui.components.LocalOpenReportedUserIds
import com.example.ui.components.LocalVipBadgeUserIds
import com.example.ui.components.MiniUserPhotosController
import com.example.ui.components.MiniUserPhotosDialog
import com.example.ui.components.MiniUserPhotosTarget
import com.example.ui.components.MiniUserPostsController
import com.example.ui.components.MiniUserPostsDialog
import com.example.ui.components.MiniUserPostsTarget
import com.example.ui.components.MinutePackGiftController
import com.example.ui.components.MinutePackGiftTarget
import com.example.ui.components.LocalOpenSafetyReportsByUserId
import com.example.ui.components.LocalProUserIds
import com.example.ui.components.ContentViewRecorder
import com.example.ui.components.LocalContentViewRecorder
import com.example.ui.components.LocalProfileViewRecorder
import com.example.ui.components.LocalSpotlightFrameByUserId
import com.example.ui.components.LocalStaffUserQuickActions
import com.example.ui.components.LocalViewerIsStaff
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.ProfileViewRecorder
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.QuickCreatePostSheet
import com.example.ui.components.QuickCreateReelConfig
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
import com.example.ui.screens.DiscoverUsersActions
import com.example.ui.screens.DiscoverUsersData
import com.example.ui.screens.DiscoverUsersMediaActions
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
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground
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
        runCatching {
            LivePttSessionManager.syncAudioPrefs(this)
        }.onFailure { err ->
            Log.e("MainActivity", "syncAudioPrefs failed in onCreate", err)
        }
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
        val savedBootTrace = runCatching {
            getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                .getString("last_trace", null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
        val probeTrace = if (savedBootTrace == null) runStagedStartupProbes(this) else null
        val crashState = mutableStateOf<String?>(savedBootTrace ?: probeTrace)
        val mountFullRoot = mutableStateOf(false)
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = android.util.Log.getStackTraceString(throwable)
            runCatching {
                getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                    .edit()
                    .putString("last_trace", "Thread: ${thread.name}\n$trace")
                    .commit()
            }
            crashState.value = "Thread: ${thread.name}\n$trace"
            prevHandler?.uncaughtException(thread, throwable)
        }
        setContent {
            val activeCrash = crashState.value
            if (activeCrash != null) {
                StartupCrashFallbackScreen(
                    errorText = activeCrash,
                    onRetry = {
                        runCatching {
                            getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                                .edit()
                                .remove("last_trace")
                                .commit()
                        }
                        crashState.value = runStagedStartupProbes(this)
                    },
                    onContinueAnyway = {
                        runCatching {
                            getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                                .edit()
                                .remove("last_trace")
                                .commit()
                        }
                        crashState.value = null
                    }
                )
            } else if (!mountFullRoot.value) {
                ReachedPastProbesScreen(
                    onLaunchFullApp = { mountFullRoot.value = true }
                )
            } else {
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

    private fun isSoftKeyboardVisible(): Boolean {
        val decor = window?.decorView ?: return false
        val insets = androidx.core.view.ViewCompat.getRootWindowInsets(decor) ?: return false
        return insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime())
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
            DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this) &&
            !LivePttSessionManager.isLockScreenVolumeAdjustActive.value &&
            !isSoftKeyboardVisible()
        ) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    LivePttSessionManager.lastForegroundKeyVolumeDownMs = android.os.SystemClock.elapsedRealtime()
                    if (event.repeatCount == 0) {
                        if (LivePttSessionManager.handleHardwarePttKey(this, pressed = true)) {
                            isVolumeDownPttHeld = true
                            LivePttSessionManager.isForegroundKeyVolumeDownHeld = true
                            LivePttSessionManager.triggerPttHaptic(this)
                            return true
                        }
                    } else if (isVolumeDownPttHeld) {
                        return true
                    }
                }
                KeyEvent.ACTION_UP -> {
                    LivePttSessionManager.lastForegroundKeyVolumeDownMs = android.os.SystemClock.elapsedRealtime()
                    if (isVolumeDownPttHeld) {
                        isVolumeDownPttHeld = false
                        LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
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
            LivePttSessionManager.isForegroundKeyVolumeDownHeld = false
            LivePttSessionManager.handleHardwarePttKey(this, pressed = false)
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
    }

    override fun onResume() {
        super.onResume()
        isActivityForeground = true
        com.example.notifications.VoxStageNotificationState.isMainActivityForeground = true
        com.example.notifications.VoxStageNotificationState.isAppInForeground = true
        if (LivePttSessionManager.isLockScreenOpen.value || com.example.notifications.VoxStageNotificationState.isLockScreenOpen) {
            runCatching { LivePttSessionManager.setLockScreenOpen(applicationContext, false) }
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

private fun resolveFirestoreInstance(context: Context, databaseId: String): FirebaseFirestore {
    val cleanId = databaseId.trim()
    if (cleanId.isNotEmpty()) {
        runCatching { FirebaseFirestore.getInstance(cleanId) }
            .getOrNull()
            ?.let { return it }
    }
    return runCatching { FirebaseFirestore.getInstance() }
        .getOrElse {
            throw IllegalStateException("FirebaseFirestore could not be initialized", it)
        }
}

private fun runStagedStartupProbes(context: Context): String? {
    val steps = listOf<Pair<String, () -> Unit>>(
        "Step 1: FirebaseApp" to {
            if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(context)
            }
        },
        "Step 2: FirebaseAuth" to {
            val auth = Firebase.auth
            val _uid = auth.currentUser?.uid
        },
        "Step 3: Firestore Instance" to {
            val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("")
            val _db = resolveFirestoreInstance(context, dbId)
        },
        "Step 4: AppThemePreferences & Layout" to {
            AppThemePreferences.ensureLoaded(context)
            AppLayoutPreferences.ensureLoaded(context)
        },
        "Step 5: LivePttSessionManager" to {
            LivePttSessionManager.syncAudioPrefs(context)
        },
        "Step 6: PresenceCoordinator" to {
            PresenceCoordinator.registerProcessReceiver(context)
        },
        "Step 7: UsageQuotaManager" to {
            val _snap = com.example.media.UsageQuotaManager.snapshot.value
        },
        "Step 8: AppConnectionShutdownManager" to {
            val _clearing = com.example.media.AppConnectionShutdownManager.isClearingOnLogin.value
        },
        "Step 9: DirectMessageNotificationHelper" to {
            DirectMessageNotificationHelper.ensureChannel(context)
        }
    )
    for ((label, block) in steps) {
        try {
            block()
        } catch (t: Throwable) {
            val trace = Log.getStackTraceString(t)
            return "$label failed:\n$trace"
        }
    }
    return null
}

@Composable
private fun StartupCrashFallbackScreen(
    errorText: String,
    onRetry: () -> Unit,
    onContinueAnyway: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF6F5FA)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "VOX Startup Error Report",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFFDC2626)
            )
            Text(
                text = "Copy or screenshot this exact stack trace so we can fix it immediately:",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF374151)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        runCatching {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            cb?.setPrimaryClip(android.content.ClipData.newPlainText("VOX Crash", errorText))
                        }
                    }
                ) {
                    Text("Copy Error")
                }
                OutlinedButton(onClick = onRetry) {
                    Text("Retry")
                }
                TextButton(onClick = onContinueAnyway) {
                    Text("Continue")
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = Color(0xFF111827),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ReachedPastProbesScreen(
    onLaunchFullApp: () -> Unit
) {
    val currentUid = remember {
        runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF6F5FA)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Reached Past Probes",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF7C3AED)
            )
            Text(
                text = "All 9 startup probes passed on Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}). Signed-in UID: ${currentUid ?: "none (signed out)"}.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF1F2937)
            )
            Text(
                text = "Tap below to mount VoxStageRoot. If the app closes when you tap it, the crash is inside VoxStageRoot or AuthenticatedVoxStageApp.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF4B5563)
            )
            Button(onClick = onLaunchFullApp) {
                Text("Mount VoxStageRoot")
            }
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
    val auth = runCatching { Firebase.auth }.getOrNull()
    val currentUser by (auth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null))
        .collectAsStateWithLifecycle(initialValue = runCatching { auth?.currentUser }.getOrNull())
    val user = currentUser

    val firestoreDatabaseId = remember(context) {
        runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("")
    }
    val publicConfigRepo = remember(context, firestoreDatabaseId) {
        VoxStageRepository(resolveFirestoreInstance(context, firestoreDatabaseId))
    }
    val appConfig by publicConfigRepo.observeAppConfig().collectAsStateWithLifecycle(initialValue = AppConfig())

    var activeTrialSession by remember {
        mutableStateOf<TrialSession?>(TrialSessionManager.getActiveValidSession(context))
    }
    var trialNoticeMessage by remember { mutableStateOf<String?>(null) }
    var pendingAdminRelogin by remember { mutableStateOf(false) }

    val rootLifecycleOwner = LocalLifecycleOwner.current
    var showFirstOpenOverlayDialog by remember(context) {
        val canDraw = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !canDraw &&
                !DirectMessageNotificationPrefs.hasPromptedOverlayOnFirstOpen(context)
        )
    }
    DisposableEffect(rootLifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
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
            runCatching {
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
internal fun AuthenticatedVoxStageApp(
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

    // Offload login-time cleanup of stale PTT, video, audio calls, and rooms to an IO coroutine
    // so initial composition is never blocked on the main thread.
    LaunchedEffect(currentUserId) {
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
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
                val db = runCatching { resolveFirestoreInstance(context, firestoreDatabaseId) }
                    .getOrElse { FirebaseFirestore.getInstance() }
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
        } catch (t: Throwable) {
            Log.e("MainActivity", "PlayBilling startConnection failed", t)
        }
        onDispose {
            try {
                playBillingManager.endConnection()
            } catch (t: Throwable) {
                Log.e("MainActivity", "PlayBilling endConnection failed", t)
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
    var showGlobalQuickCreateSheet by remember(currentUserId) { mutableStateOf(false) }
    var globalQuickCreateMode by remember(currentUserId) { mutableStateOf(QuickCreateMode.REEL) }
    val openGlobalCreateHub: (QuickCreateMode) -> Unit = { mode ->
        globalQuickCreateMode = mode
        showGlobalQuickCreateSheet = true
    }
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
        val hasMic = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val hasVideo = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        val hasFloatingReady = hasOverlay && DirectMessageNotificationPrefs.isFloatingPttEnabled(context)
        val missingMicOrVideo = !hasMic || !hasVideo
        val needsFirstSetup =
            !com.example.ui.components.VoxQuickStartPrefs.hasCompletedQuickPermissionsSetup(context, currentUserId) &&
                (!hasMic || !hasVideo || !hasFloatingReady)
        mutableStateOf(missingMicOrVideo || needsFirstSetup)
    }
    LaunchedEffect(currentUserId, isNewAccountSession) {
        if (dismissedQuickPermissionsThisSession) return@LaunchedEffect
        val hasMic = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val hasVideo = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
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

    LaunchedEffect(currentUserId, realUserProfile?.userId) {
        SubAccountLoginPrefs.clearAll(context)
        activePendingBizReg = null
    }

    LaunchedEffect(currentUserId, userProfile, staffCapabilities.tier, isGlobalVipProEventActive) {
        val unlocked = userProfile?.isProActive(staffCapabilities.tier) == true
        DirectMessageNotificationPrefs.setLockScreenCustomBgUnlocked(context, unlocked)
        val layoutsUnlocked = userProfile?.canCustomizeLockScreenLayout(staffCapabilities.tier)
            ?: staffCapabilities.isStaff
        DirectMessageNotificationPrefs.setLockScreenLayoutsUnlocked(context, layoutsUnlocked)
        com.example.media.UsageQuotaManager.syncFromProfile(
            userId = currentUserId,
            profile = userProfile,
            staffTier = staffCapabilities.tier
        )
    }

    LaunchedEffect(currentUserId, realUserProfile?.appearanceStatus) {
        val loadedStatus = realUserProfile?.appearanceStatusEnum() ?: return@LaunchedEffect
        PresenceCoordinator.syncManualStatusFromLoadedProfile(
            context = context,
            uid = currentUserId,
            status = loadedStatus
        )
    }

    var lastAckBuzzMillis by remember(currentUserId) {
        mutableLongStateOf(System.currentTimeMillis() - 120_000L)
    }
    var activeBuzzAlert by remember(currentUserId) {
        mutableStateOf<Triple<String, String, Long>?>(null)
    }
    LaunchedEffect(
        isSubAccount,
        myCompanySubAccount?.lastBuzzAtMillis,
        myCompanySubAccount?.lastBuzzMessage,
        myCompanySubAccount?.lastBuzzByName
    ) {
        val sub = myCompanySubAccount ?: return@LaunchedEffect
        if (isSubAccount && sub.lastBuzzAtMillis > lastAckBuzzMillis) {
            lastAckBuzzMillis = sub.lastBuzzAtMillis
            triggerUrgentBuzzVibration(context)
            com.example.media.PttChirpSoundEngine.playPriorityBreakInChirp(urgent = true)
            activeBuzzAlert = Triple(
                sub.lastBuzzByName.ifBlank { "Company Management" },
                sub.lastBuzzMessage.ifBlank { "Management needs your immediate attention." },
                sub.lastBuzzAtMillis
            )
        }
    }

    var profileInitialTab by remember { mutableIntStateOf(0) }
    var showAge13PurchaseGate by remember { mutableStateOf(false) }
    var incomingFriendAlertThread by remember { mutableStateOf<com.example.data.DirectThread?>(null) }
    var incomingGroupUrgentAlertThread by remember { mutableStateOf<com.example.data.DirectThread?>(null) }
    var incomingInvitePopup by remember { mutableStateOf<IncomingInvitePopupEvent?>(null) }

    val pttActiveThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val pttPeerName by LivePttSessionManager.activePeerName.collectAsStateWithLifecycle()
    val pttIsConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val pttIsConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val pttIsReconnectingAudio by LivePttSessionManager.isReconnectingAudio.collectAsStateWithLifecycle()
    val privateCallIsReconnectingAudio by PrivateVoiceCallSessionManager.isReconnectingAudio.collectAsStateWithLifecycle()
    val isAnyAudioReconnecting by com.example.media.LiveKitRoomManager.isAnyAudioReconnectingFlow.collectAsStateWithLifecycle()
    val pttIsTransmitting by LivePttSessionManager.isTransmitting.collectAsStateWithLifecycle()
    val pttRemoteSpeakerName by LivePttSessionManager.remoteSpeakingName.collectAsStateWithLifecycle()
    val pttActiveTheme by LivePttSessionManager.activePttTheme.collectAsStateWithLifecycle()
    val pttIsListenOnly by LivePttSessionManager.isListenOnlyMode.collectAsStateWithLifecycle()
    val pttFloatingEnabled by LivePttSessionManager.isFloatingPttEnabled.collectAsStateWithLifecycle()
    val pttFloatingDockedThreadId by LivePttSessionManager.floatingButtonDockedThreadId.collectAsStateWithLifecycle()
    val pendingFloatingClosePrompt by LivePttSessionManager.pendingFloatingClosePrompt.collectAsStateWithLifecycle()
    val pttVttTargetThreadId by LivePttSessionManager.vttTargetThreadId.collectAsStateWithLifecycle()
    val pttIsSpeechReady by LivePttSessionManager.isSpeechRecognizerReady.collectAsStateWithLifecycle()
    val pttIsVttFinalizing by LivePttSessionManager.isVttFinalizing.collectAsStateWithLifecycle()
    val pttLiveTranscript by LivePttSessionManager.livePttTranscript.collectAsStateWithLifecycle()
    val pttLastFeedback by LivePttSessionManager.lastPttTranscriptFeedback.collectAsStateWithLifecycle()
    val pttSilentMode by LivePttSessionManager.isPttSilentMode.collectAsStateWithLifecycle()
    val pttThreadDndActiveForMe by LivePttSessionManager.threadDndActiveForMe.collectAsStateWithLifecycle()
    val pttVolumeDownEnabled by LivePttSessionManager.isVolumeDownPttEnabled.collectAsStateWithLifecycle()
    val alwaysPttThreadIds by LivePttSessionManager.alwaysPttThreadIds.collectAsStateWithLifecycle()
    val isSoloInActivePttSession by LivePttSessionManager.isSoloInActivePttSession.collectAsStateWithLifecycle()
    val pttVolumeDownVttTargetThreadId by LivePttSessionManager.volumeDownVttTargetThreadId.collectAsStateWithLifecycle()
    val pttVolumeDownVttTargetPeerName by LivePttSessionManager.volumeDownVttTargetPeerName.collectAsStateWithLifecycle()
    val pttVolVttBannerHidden by LivePttSessionManager.isVolVttBannerHidden.collectAsStateWithLifecycle()
    val pttVolumeDownVoiceNoteTargetThreadId by LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.collectAsStateWithLifecycle()
    val pttVolumeDownVoiceNoteTargetPeerName by LivePttSessionManager.volumeDownVoiceNoteTargetPeerName.collectAsStateWithLifecycle()
    val pttVolVoiceNoteBannerHidden by LivePttSessionManager.isVolVoiceNoteBannerHidden.collectAsStateWithLifecycle()
    val isRecordingVolVoiceNote by LivePttSessionManager.isRecordingVolVoiceNote.collectAsStateWithLifecycle()
    val isSendingVolVoiceNote by LivePttSessionManager.isSendingVolVoiceNote.collectAsStateWithLifecycle()
    val volVoiceNoteTargetLabel by LivePttSessionManager.volVoiceNoteTargetLabel.collectAsStateWithLifecycle()
    val volVoiceNoteElapsedSec by LivePttSessionManager.volVoiceNoteElapsedSec.collectAsStateWithLifecycle()
    val pttIsVoiceToTextOnly by LivePttSessionManager.isVoiceToTextOnlyTransmitting.collectAsStateWithLifecycle()
    val isLockScreenOpen by LivePttSessionManager.isLockScreenOpen.collectAsStateWithLifecycle()
    val activeMinimizedRoom by ActiveRoomSessionManager.activeSession.collectAsStateWithLifecycle()
    val activeMinimizedRoomSpeaker by ActiveRoomSessionManager.remoteActiveSpeakerName.collectAsStateWithLifecycle()
    val activePrivateCallPeerName by PrivateVoiceCallSessionManager.activePeerName.collectAsStateWithLifecycle()
    val activePrivateCallMicOn by PrivateVoiceCallSessionManager.isMicActive.collectAsStateWithLifecycle()
    val activePrivateCallSpeakerMuted by PrivateVoiceCallSessionManager.isSpeakerMuted.collectAsStateWithLifecycle()
    val activePrivateCallRemoteSpeaker by PrivateVoiceCallSessionManager.remoteActiveSpeakerName.collectAsStateWithLifecycle()
    val activePrivateCallRemoteMutedNames by PrivateVoiceCallSessionManager.remoteMutedParticipantNames.collectAsStateWithLifecycle()
    LaunchedEffect(context, currentUserId) {
        runCatching { LivePttSessionManager.syncAudioPrefs(context) }
            .onFailure { e -> Log.e("MainActivity", "syncAudioPrefs failed", e) }
        runCatching { LivePttSessionManager.loadAlwaysPttThreadsForUser(context, currentUserId) }
            .onFailure { e -> Log.e("MainActivity", "loadAlwaysPttThreadsForUser failed", e) }
    }

    var canDrawSystemOverlay by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        )
    }
    val overlayCheckLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(overlayCheckLifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawSystemOverlay =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                        runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
            }
        }
        overlayCheckLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { overlayCheckLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var dismissedNonUrgentAlertKeys by remember(currentUserId) {
        mutableStateOf(DirectMessageNotificationPrefs.getDismissedNonUrgentAlertKeys(context, currentUserId))
    }
    var activePopupAlert by remember(currentUserId) { mutableStateOf<UserAlert?>(null) }
    val nextPendingUserAlert = remember(unreadAlerts, dismissedNonUrgentAlertKeys, isDndActive) {
        unreadAlerts.firstOrNull { alert ->
            val key = "${alert.id}_${alert.updatedAt?.seconds ?: 0L}"
            val isUrgent = alert.severityEnum() == AlertSeverity.URGENT
            if (isDndActive && !isUrgent) false
            else key !in dismissedNonUrgentAlertKeys
        }
    }
    LaunchedEffect(nextPendingUserAlert?.id, nextPendingUserAlert?.updatedAt, activePopupAlert?.id) {
        if (activePopupAlert == null && nextPendingUserAlert != null) {
            activePopupAlert = nextPendingUserAlert
            val bellAlertId = "user_alert_${nextPendingUserAlert.id}_${nextPendingUserAlert.updatedAt?.seconds ?: 0L}"
            runCatching {
                DirectMessageNotificationHelper.recordBellNotification(
                    context = context,
                    currentUserId = currentUserId,
                    event = com.example.notifications.PostActivityNotificationEvent(
                        id = bellAlertId,
                        postId = "",
                        actorId = nextPendingUserAlert.senderId,
                        actorName = nextPendingUserAlert.senderName.ifBlank { "VOX" },
                        title = nextPendingUserAlert.title.ifBlank { "VOX Alert" },
                        body = nextPendingUserAlert.message,
                        badgeEmoji = "🔔",
                        isPicture = false,
                        timestampMillis = nextPendingUserAlert.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                    ),
                    emitForegroundEvent = false
                )
                DirectMessageNotificationHelper.markBellNotificationsSeen(context, currentUserId, listOf(bellAlertId))
            }
            if (nextPendingUserAlert.severityEnum() != AlertSeverity.URGENT) {
                val key = "${nextPendingUserAlert.id}_${nextPendingUserAlert.updatedAt?.seconds ?: 0L}"
                runCatching {
                    DirectMessageNotificationPrefs.markNonUrgentAlertDismissed(context, currentUserId, key)
                }
                dismissedNonUrgentAlertKeys = dismissedNonUrgentAlertKeys + key
            }
        }
    }
    LaunchedEffect(unreadAlerts) {
        val current = activePopupAlert
        if (current != null && unreadAlerts.none { it.id == current.id }) {
            activePopupAlert = null
        }
    }

    var dismissedBroadcastIds by remember(currentUserId) {
        mutableStateOf(DirectMessageNotificationPrefs.getDismissedBroadcastIds(context, currentUserId))
    }
    var activePopupBroadcast by remember(currentUserId) { mutableStateOf<AppBroadcast?>(null) }
    val nextUnreadAppBroadcast = remember(appBroadcasts, dismissedBroadcastIds, isDndActive) {
        appBroadcasts.firstOrNull {
            it.id.isNotBlank() &&
                it.id !in dismissedBroadcastIds &&
                (!isDndActive || it.severityEnum() == AlertSeverity.URGENT)
        }
    }
    LaunchedEffect(activePopupAlert?.id, nextUnreadAppBroadcast?.id, activePopupBroadcast?.id) {
        if (activePopupAlert == null && activePopupBroadcast == null && nextUnreadAppBroadcast != null) {
            activePopupBroadcast = nextUnreadAppBroadcast
            val bellBroadcastId = "app_broadcast_${nextUnreadAppBroadcast.id}"
            runCatching {
                DirectMessageNotificationHelper.recordBellNotification(
                    context = context,
                    currentUserId = currentUserId,
                    event = com.example.notifications.PostActivityNotificationEvent(
                        id = bellBroadcastId,
                        postId = "",
                        actorId = nextUnreadAppBroadcast.senderId,
                        actorName = nextUnreadAppBroadcast.senderName.ifBlank { "VOX Announcement" },
                        title = nextUnreadAppBroadcast.title.ifBlank { "VOX Broadcast" },
                        body = nextUnreadAppBroadcast.message,
                        badgeEmoji = "📣",
                        isPicture = false,
                        timestampMillis = nextUnreadAppBroadcast.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    ),
                    emitForegroundEvent = false
                )
                DirectMessageNotificationHelper.markBellNotificationsSeen(context, currentUserId, listOf(bellBroadcastId))
            }
            if (nextUnreadAppBroadcast.severityEnum() != AlertSeverity.URGENT) {
                runCatching {
                    DirectMessageNotificationPrefs.markBroadcastDismissed(context, currentUserId, nextUnreadAppBroadcast.id)
                }
                dismissedBroadcastIds = dismissedBroadcastIds + nextUnreadAppBroadcast.id
            }
        }
    }

    val viewerIsAdultVerified = userProfile?.isAdult18Plus() == true
    val unreadChatsCount = remember(directThreadsState, currentUserId) {
        (directThreadsState as? UiState.Success)?.data?.count { it.isUnreadFor(currentUserId) } ?: 0
    }
    val incomingRequestsCount = remember(friendships, currentUserId) {
        friendships.count { it.isIncomingFor(currentUserId) }
    }
    val liveRoomsCount = remember(publicRoomsState) {
        (publicRoomsState as? UiState.Success)?.data?.size ?: 0
    }
    @Suppress("UNUSED_VARIABLE")
    val directoryPhotoByUid = remember(directoryEntries) {
        directoryEntries.associate { it.userId to it.photoBase64 }
    }

    val proUserIds = remember(
        directoryEntries,
        userProfile?.proMember,
        userProfile?.proExpiresAtMillis,
        userProfile?.proLifetime,
        realUserProfile?.customMembershipTier,
        adminPreviewMode,
        currentUserId
    ) {
        buildSet {
            directoryEntries.forEach { entry ->
                if (entry.isProActive()) add(entry.userId)
            }
            val myDisguiseTier = realUserProfile?.customMembershipTier?.uppercase().orEmpty()
            val showMeAsPro = when {
                adminPreviewMode == AdminPreviewMode.FREE || adminPreviewMode == AdminPreviewMode.SUPPORT -> false
                adminPreviewMode == AdminPreviewMode.VOX_PRO ||
                    adminPreviewMode == AdminPreviewMode.VIP_PRO -> true
                myDisguiseTier in listOf("PRO", "VIP_PRO", "BUSINESS") -> true
                myDisguiseTier in listOf("FREE", "SUPPORT", "ADMIN") -> false
                else -> userProfile?.isProSubscriberOnly() == true
            }
            if (showMeAsPro) add(currentUserId) else remove(currentUserId)
        }
    }

    val businessUserIds: Set<String> = emptySet()

    val customNameColorsByUserId = remember(
        directoryEntries,
        realUserProfile?.customNameColorHex,
        realUserProfile?.proMember,
        realUserProfile?.proLifetime,
        realUserProfile?.proExpiresAtMillis,
        realUserProfile?.proTier,
        realUserProfile?.tempNameColorUntilMillis,
        realStaffCapabilities.isAdmin,
        staffCapabilities.tier,
        currentUserId,
        isGlobalVipProEventActive
    ) {
        val nowMs = System.currentTimeMillis()
        buildMap {
            directoryEntries.forEach { entry ->
                val hex = entry.customNameColorHex.trim().uppercase()
                if (hex.isNotBlank()) {
                    val isEntryAdmin = StaffTier.fromRaw(entry.staffTier) == StaffTier.ADMIN
                    if (isEntryAdmin || (entry.canUseVipProNameColor(nowMs) && com.example.data.isAllowedVipProNameColorHex(hex))) {
                        put(entry.userId, hex)
                    }
                }
            }
            val myHex = realUserProfile?.customNameColorHex?.trim()?.uppercase().orEmpty()
            val canUseMyColor = realStaffCapabilities.isAdmin ||
                (realUserProfile?.canChooseVipProNameColor(staffCapabilities.tier, nowMs) == true &&
                    com.example.data.isAllowedVipProNameColorHex(myHex))
            if (myHex.isNotBlank() && canUseMyColor) put(currentUserId, myHex) else remove(currentUserId)
        }
    }

    val vipBadgeUserIds = remember(
        directoryEntries,
        userProfile?.tempVipBadgeUntilMillis,
        userProfile?.proTier,
        userProfile?.proMember,
        userProfile?.proLifetime,
        userProfile?.proExpiresAtMillis,
        realUserProfile?.customMembershipTier,
        staffCapabilities.tier,
        adminPreviewMode,
        currentUserId,
        isGlobalVipProEventActive
    ) {
        val nowMs = System.currentTimeMillis()
        buildSet {
            directoryEntries.forEach { entry ->
                if (entry.hasVipProfileBadge(nowMs)) {
                    add(entry.userId)
                }
            }
            val myDisguiseTier = realUserProfile?.customMembershipTier?.uppercase().orEmpty()
            val showMeAsVip = when {
                adminPreviewMode == AdminPreviewMode.VIP_PRO -> true
                adminPreviewMode == AdminPreviewMode.FREE ||
                    adminPreviewMode == AdminPreviewMode.VOX_PRO ||
                    adminPreviewMode == AdminPreviewMode.SUPPORT -> false
                myDisguiseTier in listOf("VIP_PRO", "BUSINESS") -> true
                myDisguiseTier in listOf("FREE", "PRO", "SUPPORT", "ADMIN") -> false
                else -> userProfile?.hasVipProfileBadge(staffCapabilities.tier, nowMs) == true
            }
            if (showMeAsVip && currentUserId.isNotBlank()) {
                add(currentUserId)
            } else if (currentUserId.isNotBlank()) {
                remove(currentUserId)
            }
        }
    }

    var showGiftMinutePackDialog by remember { mutableStateOf(false) }
    var giftMinutePackTarget by remember { mutableStateOf<MinutePackGiftTarget?>(null) }
    var giftMinutePackInitialPack by remember { mutableStateOf(MinutePackType.PTT_100) }

    val activeSpotlightFramesByUserId = remember(
        directoryEntries,
        userProfile?.spotlightFrameUntilMillis,
        userProfile?.spotlightFrameColorHex,
        currentUserId
    ) {
        val nowMs = System.currentTimeMillis()
        buildMap {
            directoryEntries.forEach { entry ->
                entry.activeSpotlightColorHex(nowMs)?.let { hex ->
                    put(entry.userId, hex)
                }
            }
            userProfile?.activeSpotlightColorHex(nowMs)?.let { myHex ->
                put(currentUserId, myHex)
            }
        }
    }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopNav = currentRoute in listOf(
        ROUTE_CHATS,
        ROUTE_WORK_HUB,
        ROUTE_DISCOVER_USERS,
        ROUTE_REELS,
        ROUTE_FRIENDS,
        ROUTE_DISCOVER,
        ROUTE_PROFILE
    ) || (isBusinessAccount && currentRoute == ROUTE_COMPANY_TEAM)

    val reelVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isPreparingReelMedia = true
            scope.launch {
                val result = ReelVideoHelper.prepareVideoForUpload(context, uri)
                isPreparingReelMedia = false
                result.onSuccess { prepared ->
                    showGlobalQuickCreateSheet = false
                    pendingCreateReelMedia = prepared
                }.onFailure { err ->
                    snackbarHostState.showTopMessage(err.message ?: "Could not load video Reel.")
                }
            }
        }
    }

    val reelPhotosPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(Reel.MAX_PHOTO_SLIDES)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isPreparingReelMedia = true
            scope.launch {
                val result = ReelVideoHelper.preparePhotoReelForUpload(context, uris)
                isPreparingReelMedia = false
                result.onSuccess { prepared ->
                    showGlobalQuickCreateSheet = false
                    pendingCreateReelMedia = prepared
                }.onFailure { err ->
                    snackbarHostState.showTopMessage(err.message ?: "Could not prepare picture Reel.")
                }
            }
        }
    }

    val topTabHistory = remember { mutableStateListOf<String>() }

    LaunchedEffect(isSubAccount, currentRoute) {
        if (isSubAccount && currentRoute in listOf(
                ROUTE_REELS,
                ROUTE_DISCOVER_USERS,
                ROUTE_DISCOVER,
                ROUTE_ROOM,
                ROUTE_SAFETY,
                ROUTE_USER_PROFILE
            )
        ) {
            topTabHistory.clear()
            navController.navigate(ROUTE_CHATS) {
                popUpTo(ROUTE_CHATS) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(isBusinessAccount, currentRoute) {
        if (isBusinessAccount && currentRoute in listOf(
                ROUTE_REELS,
                ROUTE_DISCOVER_USERS,
                ROUTE_DISCOVER,
                ROUTE_ROOM
            )
        ) {
            topTabHistory.clear()
            navController.navigate(ROUTE_CHATS) {
                popUpTo(ROUTE_CHATS) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val openSafetyReportsByUserId = remember(safetyReportsState, staffCapabilities.isStaff) {
        if (!staffCapabilities.isStaff) {
            emptyMap()
        } else {
            (safetyReportsState as? UiState.Success)?.data.orEmpty()
                .filter { it.statusEnum() == ReportStatus.OPEN && it.targetUserId.isNotBlank() }
                .groupBy { it.targetUserId }
        }
    }
    val openReportedUserIds = remember(openSafetyReportsByUserId) {
        openSafetyReportsByUserId.keys
    }
    val openSafetyReportsCount = remember(safetyReportsState) {
        (safetyReportsState as? UiState.Success)?.data?.count { it.statusEnum() == ReportStatus.OPEN } ?: 0
    }
    val activeInvestigationsCount = remember(allModerationFiles) {
        allModerationFiles.count { !it.deletedAccount && (it.investigationActive || it.suspendedUntilInvestigationResolved) }
    }
    val pendingSuspensionRequestsCount = remember(suspensionRequests) {
        suspensionRequests.count { it.statusEnum() == SuspensionRequestStatus.PENDING }
    }
    val isAppOwner = remember(currentUserId, realStaffCapabilities) {
        mainViewModel.isCurrentUserAppOwner()
    }
    val usageLimitHits by mainViewModel.usageLimitHitsState.collectAsStateWithLifecycle()
    val activeLimitPopup by com.example.media.UsageQuotaManager.activeLimitPopup.collectAsStateWithLifecycle()
    val visibleAdminNotifications = remember(adminNotifications, isAppOwner) {
        if (isAppOwner) adminNotifications
        else adminNotifications.filter {
            it.typeEnum() != com.example.data.AdminNotificationType.OWNER_PROTECTION_ALERT
        }
    }
    LaunchedEffect(adminNotifications, unreadAlerts, isAppOwner, currentUserId) {
        if (!isAppOwner || currentUserId.isBlank()) return@LaunchedEffect
        runCatching {
            adminNotifications
                .filter {
                    !it.read &&
                        it.id.isNotBlank() &&
                        it.typeEnum() == com.example.data.AdminNotificationType.OWNER_PROTECTION_ALERT
                }
                .forEach { notif ->
                    DirectMessageNotificationHelper.showOwnerProtectionNotification(
                        context = context,
                        ownerUserId = currentUserId,
                        alertId = "admin_${notif.id}",
                        title = notif.title,
                        message = notif.message
                    )
                }
            unreadAlerts
                .filter {
                    it.id.isNotBlank() &&
                        it.title.equals("App Owner Protection Alert", ignoreCase = true)
                }
                .forEach { alert ->
                    DirectMessageNotificationHelper.showOwnerProtectionNotification(
                        context = context,
                        ownerUserId = currentUserId,
                        alertId = "alert_${alert.id}",
                        title = alert.title,
                        message = alert.message
                    )
                }
        }.onFailure { err ->
            Log.w("MainActivity", "Owner protection notification check failed", err)
        }
    }
    LaunchedEffect(visibleAdminNotifications, staffCapabilities.isAdmin, currentUserId) {
        if (!staffCapabilities.isAdmin || currentUserId.isBlank()) return@LaunchedEffect
        runCatching {
            visibleAdminNotifications
                .filter {
                    !it.read &&
                        it.id.isNotBlank() &&
                        it.typeEnum() in setOf(
                            com.example.data.AdminNotificationType.STAFF_ADMIN_ESCALATION,
                            com.example.data.AdminNotificationType.STAFF_BAN_REQUEST,
                            com.example.data.AdminNotificationType.DM_HELP_REQUEST,
                            com.example.data.AdminNotificationType.MEMBERSHIP_FREQUENT_CANCEL
                        )
                }
                .forEach { notif ->
                    DirectMessageNotificationHelper.showAdminEscalationNotification(
                        context = context,
                        adminUserId = currentUserId,
                        notifDocId = notif.id,
                        title = notif.title,
                        message = notif.message
                    )
                }
        }.onFailure { err ->
            Log.w("MainActivity", "Admin escalation notification check failed", err)
        }
    }
    LaunchedEffect(businessHelpThreads, staffCapabilities.isStaff, currentUserId) {
        if (!staffCapabilities.isStaff || currentUserId.isBlank()) return@LaunchedEffect
        runCatching {
            businessHelpThreads
                .filter { it.staffHelpRequested && it.id.isNotBlank() && it.lastMessageSenderId != currentUserId }
                .forEach { helpThread ->
                    val isAdminReq = helpThread.isAdminEscalationRequested()
                    if (isAdminReq && !staffCapabilities.isAdmin) return@forEach
                    val chatLabel = if (helpThread.isGroup) {
                        helpThread.groupName.ifBlank { "Group DM" }
                    } else {
                        "${helpThread.userAName.ifBlank { "User" }} & ${helpThread.userBName.ifBlank { "User" }}"
                    }
                    val notifKey = "dm_help_${helpThread.id}_${helpThread.staffHelpRequestedAtMillis}"
                    DirectMessageNotificationHelper.showAdminEscalationNotification(
                        context = context,
                        adminUserId = currentUserId,
                        notifDocId = notifKey,
                        title = if (isAdminReq) "Admin Requested in DM ($chatLabel)" else "DM Help Requested ($chatLabel)",
                        message = helpThread.staffHelpReason.ifBlank { "Tap Safety Center to join this DM and assist." }
                    )
                }
        }.onFailure { err ->
            Log.w("MainActivity", "Business help DM notification check failed", err)
        }
    }
    val unreadAdminNotificationsCount = remember(visibleAdminNotifications) {
        visibleAdminNotifications.count { !it.read }
    }
    val pendingSuspensionAppealsCount = remember(supportTickets) {
        supportTickets.count { it.isSuspensionAppeal() && it.staffResponse.isBlank() }
    }
    val pendingFlaggedDevicesCount = remember(allDeviceRecords, nowClockMs) {
        allDeviceRecords.count { it.isPendingStaffReview() || it.isTimedSuspended(nowClockMs) }
    }
    val pendingDeletedAccountFilesCount = remember(allModerationFiles) {
        allModerationFiles.count { it.deletedAccount && !it.deletedFileDecision.equals("KEPT", ignoreCase = true) }
    }
    val unreadStaffSafetyAlertsCount = remember(visibleAdminNotifications) {
        visibleAdminNotifications.count {
            !it.read && it.typeEnum() in setOf(
                com.example.data.AdminNotificationType.ADULT_TO_MINOR_DM,
                com.example.data.AdminNotificationType.BOUNCE_EVASION_DEVICE_SUSPENSION,
                com.example.data.AdminNotificationType.AUTOMOD_ROOM_FLOOD_SUSPENSION,
                com.example.data.AdminNotificationType.RETURNING_REPORTED_DEVICE,
                com.example.data.AdminNotificationType.DELETED_ACCOUNT_WITH_REPORTS
            )
        }
    }
    val safetyBadgeCount = when {
        staffCapabilities.isAdmin ->
            openSafetyReportsCount + activeInvestigationsCount + pendingSuspensionRequestsCount + pendingSuspensionAppealsCount + unreadAdminNotificationsCount + pendingFlaggedDevicesCount + pendingDeletedAccountFilesCount + businessHelpThreads.size + unreadAlerts.size
        staffCapabilities.isStaff ->
            openSafetyReportsCount + activeInvestigationsCount + pendingSuspensionAppealsCount + unreadStaffSafetyAlertsCount + pendingFlaggedDevicesCount + businessHelpThreads.size + unreadAlerts.size
        else ->
            unreadAlerts.size + if (myModerationFile?.hasUnacknowledgedWarning() == true) 1 else 0
    }

    val deviceHash = remember(context) {
        try {
            DeviceBanManager.getDeviceHash(context)
        } catch (e: Exception) {
            Log.e("MainActivity", "getDeviceHash failed", e)
            "unknown_device"
        }
    }
    val bannedDevice by remember(deviceHash, currentUserId) {
        mainViewModel.observeBannedDevice(deviceHash)
    }.collectAsStateWithLifecycle(initialValue = null)
    val spamWarningMessage by MessageSpamTracker.spamWarningDialogMessage.collectAsStateWithLifecycle()
    val priorityChirpWarning by com.example.security.PriorityChirpRateLimiter.warningNotice.collectAsStateWithLifecycle()

    LaunchedEffect(currentUserId, deviceHash) {
        mainViewModel.registerDeviceId(deviceHash)
    }

    LaunchedEffect(realUserProfile?.globallyBanned, realStaffCapabilities.isAdmin, bannedDevice, deviceHash) {
        val deviceBanRecord = bannedDevice
        when {
            !realStaffCapabilities.isAdmin && realUserProfile?.globallyBanned == true -> {
                DeviceBanManager.markLocalDeviceBanned(
                    context = context,
                    reason = realUserProfile.suspensionReason.ifBlank { "Account globally banned" }
                )
                mainViewModel.syncSelfDeviceBanIfGloballyBanned(deviceHash)
            }
            !realStaffCapabilities.isAdmin && deviceBanRecord?.active == true -> {
                DeviceBanManager.markLocalDeviceBanned(
                    context = context,
                    reason = deviceBanRecord.reason.ifBlank { "Device banned from VOX" }
                )
            }
            deviceBanRecord != null && !deviceBanRecord.active && realUserProfile?.globallyBanned != true -> {
                DeviceBanManager.clearLocalDeviceBan(context)
            }
        }
    }

    val isDeviceBannedNow = !realStaffCapabilities.isAdmin && (
        bannedDevice?.active == true ||
            (bannedDevice == null && DeviceBanManager.isLocallyDeviceBanned(context))
        )
    @Suppress("UNUSED_VARIABLE")
    val effectiveDeviceBanReason = bannedDevice?.reason?.ifBlank {
        DeviceBanManager.getLocalDeviceBanReason(context)
    } ?: DeviceBanManager.getLocalDeviceBanReason(context)

    val isCompanySubAccountLockedOut = isSubAccount &&
        myCompanySubAccount?.isLockedOut(nowClockMs) == true

    val isLoginFeatureRestricted = !realStaffCapabilities.isAdmin &&
        userProfile?.isFeatureRestricted(RestrictableFeature.LOGIN, nowClockMs) == true

    LaunchedEffect(currentUserId, deviceHash, myModerationFile?.reportCount, realStaffCapabilities.isAdmin) {
        val reports = myModerationFile?.reportCount ?: 0
        if (!realStaffCapabilities.isAdmin && reports > 0) {
            mainViewModel.syncReportedDeviceFlagIfNeeded(deviceHash, reports)
        }
    }

    val isReturningDeviceFlagged = !realStaffCapabilities.isStaff &&
        bannedDevice?.isFlaggedForUser(currentUserId) == true

    LaunchedEffect(currentUserId, deviceHash, bannedDevice, realStaffCapabilities.isStaff, userProfile?.displayName) {
        val dev = bannedDevice ?: return@LaunchedEffect
        if (!realStaffCapabilities.isStaff && dev.isFlaggedForUser(currentUserId)) {
            if (!dev.isPendingStaffReview() || dev.returningUserId != currentUserId) {
                mainViewModel.flagReturningUserOnReportedDevice(
                    deviceHash = deviceHash,
                    existingRecord = dev
                )
            }
        }
    }

    val isDeviceTimedSuspendedNow = !realStaffCapabilities.isAdmin &&
        bannedDevice?.isTimedSuspended(nowClockMs) == true

    val isSuspendedNow = !realStaffCapabilities.isAdmin && (
        isDeviceBannedNow ||
            isDeviceTimedSuspendedNow ||
            userProfile?.globallyBanned == true ||
            userProfile?.currentlySuspended(nowClockMs) == true ||
            myModerationFile?.isCurrentlySuspended(nowClockMs) == true ||
            isLoginFeatureRestricted
        )

    // Youth Safety Discovery & Search Filter:
    // 13-17 users are hidden from search and Discovery for 18+ non-staff users,
    // except once both sides are accepted friends (confirmed relative or family friend).
    val viewerIsAdult18Plus = userProfile?.isAdultViewer18Plus() == true
    val acceptedFriendIds = remember(friendships, currentUserId) {
        friendships
            .filter { it.isAccepted() }
            .map { it.otherUserId(currentUserId) }
            .toSet()
    }
    val visibleDirectoryEntries = remember(
        directoryEntries,
        viewerIsAdult18Plus,
        staffCapabilities.isStaff,
        currentUserId,
        acceptedFriendIds
    ) {
        directoryEntries.filter { entry ->
            entry.userId == currentUserId ||
                entry.userId in acceptedFriendIds ||
                entry.isVisibleToViewer(
                    viewerIsAdult18Plus = viewerIsAdult18Plus,
                    viewerIsStaff = staffCapabilities.isStaff
                )
        }
    }

    // Automatically purge expired (>12 hours) DM messages from Firestore once per session
    // to keep server storage lean.
    LaunchedEffect(directThreadsState) {
        val loadedThreads = (directThreadsState as? UiState.Success)?.data.orEmpty()
        if (loadedThreads.isNotEmpty()) {
            mainViewModel.purgeExpiredDirectMessagesIfNeeded(loadedThreads)
        }
    }

    var pendingFamilyFriendAccept by remember { mutableStateOf<com.example.data.Friendship?>(null) }
    var familyFriendAgreementChecked by remember { mutableStateOf(false) }

    fun handleAcceptFriendRequest(friendship: com.example.data.Friendship) {
        val viewerIsMinor = userProfile?.isMinor13To17() == true && !staffCapabilities.isStaff
        val requesterId = friendship.requesterId
        val requesterDir = directoryEntries.firstOrNull { it.userId == requesterId }
        val requesterIsNonStaffAdult = requesterDir != null &&
            requesterDir.isAdult18Plus() &&
            !requesterDir.tierEnum().isStaff()
        val needsFamilyConfirm = friendship.familyFriendRequest ||
            (viewerIsMinor && requesterIsNonStaffAdult)
        if (needsFamilyConfirm) {
            familyFriendAgreementChecked = false
            pendingFamilyFriendAccept = friendship
        } else {
            mainViewModel.acceptFriendRequest(friendship, familyFriendConfirmed = false)
        }
    }

    LaunchedEffect(effectiveDarkTheme) {
        runCatching {
            (context as? ComponentActivity)?.enableEdgeToEdge(
                statusBarStyle = if (!effectiveDarkTheme) {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                },
                navigationBarStyle = if (!effectiveDarkTheme) {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                } else {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                }
            )
        }
    }

    var discoverPostsResetToken by remember { mutableIntStateOf(0) }

    fun resolveCurrentOrigin(): Pair<String, NavOriginIcon> {
        val activeEntry = backStackEntry
        val route = activeEntry?.destination?.route
        return when (route) {
            ROUTE_DM -> {
                val tid = activeEntry.arguments?.getString("threadId").orEmpty()
                val thread = (directThreadsState as? UiState.Success)?.data
                    ?.firstOrNull { it.id == tid }
                val title = thread?.let {
                    if (it.isGroup) it.displayTitle(currentUserId)
                    else com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                        context = context,
                        friendUserId = it.otherUserId(currentUserId),
                        fallbackName = it.otherName(currentUserId).ifBlank { "DM" }
                    )
                }.orEmpty().ifBlank { "DM" }
                "DM · $title" to NavOriginIcon.DM
            }
            ROUTE_ROOM -> {
                val rid = activeEntry.arguments?.getString("roomId").orEmpty()
                val roomTitle = (publicRoomsState as? UiState.Success)?.data
                    ?.firstOrNull { it.id == rid }?.displayTitle()
                    ?.ifBlank { null }
                    ?: (mainViewModel.myRoomsState.value as? UiState.Success)?.data
                        ?.firstOrNull { it.id == rid }?.displayTitle()
                        ?.ifBlank { null }
                    ?: "Room"
                "Room · $roomTitle" to NavOriginIcon.ROOM
            }
            ROUTE_USER_PROFILE -> {
                val uid = activeEntry.arguments?.getString("userId").orEmpty()
                val name = directoryEntries.firstOrNull { it.userId == uid }?.effectiveDisplayName()
                    ?.ifBlank { null } ?: "Profile"
                "$name's Profile" to NavOriginIcon.PROFILE
            }
            ROUTE_DISCOVER_USERS -> "Discover" to NavOriginIcon.DISCOVER
            ROUTE_REELS -> "Reels" to NavOriginIcon.DISCOVER
            ROUTE_FRIENDS -> "Friends" to NavOriginIcon.FRIENDS
            ROUTE_DISCOVER -> "Rooms" to NavOriginIcon.ROOMS
            ROUTE_PROFILE -> "My Profile" to NavOriginIcon.PROFILE
            ROUTE_SAFETY -> "Admin Console" to NavOriginIcon.SAFETY
            ROUTE_WORK_HUB -> "Work Hub" to NavOriginIcon.WORK
            ROUTE_COMPANY_TEAM -> "Company Team" to NavOriginIcon.WORK
            else -> "Chats" to NavOriginIcon.CHATS
        }
    }

    fun navigateForward(
        targetRoute: String,
        replaceRoom: Boolean = false
    ) {
        if (targetRoute.startsWith("dm/") && !realStaffCapabilities.isAdmin) {
            userProfile?.featureRestrictionNotice(RestrictableFeature.VIEW_DMS, nowClockMs)?.let { notice ->
                scope.launch { snackbarHostState.showTopMessage(notice) }
                return
            }
        }
        val hasPendingStoryHop = NavigationBreadcrumbManager.pendingStoryResume.value != null &&
            NavigationBreadcrumbManager.currentOrigin.value?.isStoryOrigin == true
        if (!hasPendingStoryHop) {
            val (originLabel, originIcon) = resolveCurrentOrigin()
            NavigationBreadcrumbManager.pushOrigin(originLabel, originIcon)
        }
        navController.navigate(targetRoute) {
            if (replaceRoom) {
                popUpTo(ROUTE_ROOM) { inclusive = true }
            }
            launchSingleTop = true
        }
    }

    fun stepBackOneScreen() {
        NavigationBreadcrumbManager.popOrigin()
        val popped = if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        } else {
            false
        }
        if (!popped && currentRoute != ROUTE_CHATS) {
            NavigationBreadcrumbManager.clearAll()
            navController.navigate(ROUTE_CHATS) {
                popUpTo(ROUTE_CHATS) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    fun navigateToTopTab(route: String, recordHistory: Boolean = true) {
        NavigationBreadcrumbManager.clearAll()
        if (route == ROUTE_DISCOVER_USERS && currentRoute == ROUTE_DISCOVER_USERS && recordHistory) {
            discoverPostsResetToken += 1
        }
        if (currentRoute != route) {
            val prevRoute = currentRoute
            if (recordHistory && prevRoute != null && prevRoute in setOf(
                    ROUTE_CHATS,
                    ROUTE_DISCOVER_USERS,
                    ROUTE_REELS,
                    ROUTE_FRIENDS,
                    ROUTE_DISCOVER,
                    ROUTE_PROFILE,
                    ROUTE_WORK_HUB
                )
            ) {
                if (topTabHistory.lastOrNull() != prevRoute) {
                    topTabHistory.add(prevRoute)
                    if (topTabHistory.size > 20) {
                        topTabHistory.removeAt(0)
                    }
                }
            }
            navController.navigate(route) {
                popUpTo(ROUTE_CHATS) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun stepBackTopTab() {
        val targetRoute = if (topTabHistory.isNotEmpty()) {
            topTabHistory.removeAt(topTabHistory.lastIndex)
        } else if (currentRoute != ROUTE_CHATS) {
            ROUTE_CHATS
        } else {
            return
        }
        navigateToTopTab(targetRoute, recordHistory = false)
    }

    fun openSafetyCenter() {
        navigateForward(ROUTE_SAFETY)
    }

    fun requireAge13ForPurchase(): Boolean {
        if (staffCapabilities.isStaff || userProfile?.isAge13Plus() == true) return true
        showAge13PurchaseGate = true
        scope.launch {
            snackbarHostState.showTopMessage(
                "You must be 13 or older to buy VOX Pro membership or points."
            )
        }
        return false
    }

    fun openUserProfile(targetUid: String) {
        if (targetUid == currentUserId) {
            profileInitialTab = 0
            navigateToTopTab(ROUTE_PROFILE)
        } else if (targetUid.isNotBlank()) {
            navigateForward("user/$targetUid")
        }
    }

    fun openProfileBuyPoints() {
        profileInitialTab = 1
        navigateToTopTab(ROUTE_PROFILE)
    }

    // Prevent accidental swipe-back on the home Chats tab from finishing MainActivity
    // and terminating an active Voice Call, Live PTT, or Floating Video session.
    val activeHomeFloatingVideo by GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
    val isHomeVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val hasActiveLiveSessionOnHome = remember(
        pttActiveThreadId,
        pttIsConnected,
        pttIsConnecting,
        activeHomeFloatingVideo,
        isHomeVoiceCallActive,
        activeMinimizedRoom
    ) {
        (!pttActiveThreadId.isNullOrBlank() && (pttIsConnected || pttIsConnecting)) ||
            activeHomeFloatingVideo != null ||
            isHomeVoiceCallActive ||
            activeMinimizedRoom != null
    }
    BackHandler(enabled = currentRoute == ROUTE_CHATS && hasActiveLiveSessionOnHome && topTabHistory.isEmpty()) {
        (context as? android.app.Activity)?.moveTaskToBack(true)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            DirectMessageNotificationHelper.ensureChannel(context)
            DirectMessageSyncWorker.schedule(context)
            com.example.notifications.KeepAliveNotificationService.syncWithPrefs(context)
        }
    }

    LaunchedEffect(currentUserId) {
        try {
            DirectMessageNotificationHelper.ensureChannel(context)
            VoxStageApplication.ensureNotificationMonitorAlive(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !DirectMessageNotificationHelper.hasNotificationPermission(context)
            ) {
                delay(350L)
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.onFailure { err ->
                    Log.w("MainActivity", "Deferred POST_NOTIFICATIONS launcher failed safely", err)
                }
            } else {
                DirectMessageSyncWorker.schedule(context)
                com.example.notifications.KeepAliveNotificationService.syncWithPrefs(context)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e("MainActivity", "Notification/SyncWorker init failed", e)
        }
    }

    LaunchedEffect(pendingDmThreadId) {
        val targetThread = pendingDmThreadId
        if (!targetThread.isNullOrBlank()) {
            DirectMessageNotificationHelper.cancelThreadNotification(context, targetThread)
            navController.navigate("dm/$targetThread") {
                launchSingleTop = true
            }
            onConsumePendingDmThread()
        }
    }

    LaunchedEffect(pendingUserProfileId) {
        val targetUid = pendingUserProfileId
        if (!targetUid.isNullOrBlank()) {
            openUserProfile(targetUid)
            onConsumePendingUserProfile()
        }
    }

    LaunchedEffect(pendingRoomId) {
        val targetRoom = pendingRoomId
        if (!targetRoom.isNullOrBlank()) {
            navController.navigate("room/$targetRoom") {
                popUpTo(ROUTE_ROOM) { inclusive = true }
                launchSingleTop = true
            }
            if (pendingRoomTransfer?.targetRoomId == targetRoom) {
                mainViewModel.consumeRoomTransfer()
            }
            onConsumePendingRoom()
        }
    }

    LaunchedEffect(pendingAddUserPttThreadId, directThreadsState) {
        val targetThreadId = pendingAddUserPttThreadId ?: return@LaunchedEffect
        val loadedThreads = (directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val matched = loadedThreads.firstOrNull {
            it.id == targetThreadId && !it.voxOfficial && !it.hasAnyBlock()
        }
        if (matched != null) {
            addUserToPttThreadTarget = matched
        }
        onConsumePendingAddUserPttThread()
    }

    LaunchedEffect(pendingAddUserVoiceCallThreadId, directThreadsState) {
        val targetThreadId = pendingAddUserVoiceCallThreadId ?: return@LaunchedEffect
        val loadedThreads = (directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val matched = loadedThreads.firstOrNull {
            it.id == targetThreadId && !it.voxOfficial && !it.hasAnyBlock()
        }
        if (matched != null) {
            addUserToVoiceCallThreadTarget = matched
        }
        onConsumePendingAddUserVoiceCallThread()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val foregroundSessionStartMs = remember(currentUserId) { AtomicLong(0L) }

    fun flushForegroundAppTime(keepRunning: Boolean) {
        val start = foregroundSessionStartMs.get()
        if (start <= 0L) return
        val now = System.currentTimeMillis()
        val elapsedSec = ((now - start) / 1_000L).coerceAtLeast(0L)
        if (elapsedSec >= 5L) {
            foregroundSessionStartMs.set(if (keepRunning) now else 0L)
            mainViewModel.recordAppTimeSpent(elapsedSec)
        } else if (!keepRunning) {
            foregroundSessionStartMs.set(0L)
        }
    }

    DisposableEffect(lifecycleOwner, currentUserId) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            runCatching { PresenceCoordinator.onAppOpenedOrForegrounded(context) }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            foregroundSessionStartMs.compareAndSet(0L, System.currentTimeMillis())
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> runCatching {
                    PresenceCoordinator.onAppOpenedOrForegrounded(context.applicationContext)
                }
                Lifecycle.Event.ON_RESUME -> {
                    runCatching { PresenceCoordinator.onAppOpenedOrForegrounded(context.applicationContext) }
                    foregroundSessionStartMs.compareAndSet(0L, System.currentTimeMillis())
                }
                Lifecycle.Event.ON_PAUSE -> runCatching { flushForegroundAppTime(keepRunning = false) }
                Lifecycle.Event.ON_STOP -> {
                    runCatching { flushForegroundAppTime(keepRunning = false) }
                    // Keep the user Online while the app is in the background; PresenceCoordinator
                    // transitions to Idle only after the phone screen stays off for 15 minutes.
                    runCatching { PresenceCoordinator.evaluateAndSyncAsync(context.applicationContext) }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            flushForegroundAppTime(keepRunning = false)
        }
    }

    LaunchedEffect(lifecycleOwner, currentUserId) {
        while (true) {
            delay(60_000L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                flushForegroundAppTime(keepRunning = true)
            }
        }
    }

    val isSubPttBlocked = (isSubAccount &&
        (myCompanySubAccount?.pttEnabled == false || myCompanySubAccount?.micEnabled == false)) ||
        (!realStaffCapabilities.isAdmin &&
            userProfile?.isFeatureRestricted(RestrictableFeature.PTT, nowClockMs) == true)

    LaunchedEffect(
        currentUserId,
        userProfile?.disabledFeatures,
        userProfile?.featureSuspensions,
        userProfile?.suspensionReason,
        realStaffCapabilities.isAdmin,
        realStaffCapabilities.isStaff,
        nowClockMs
    ) {
        if (userProfile != null && currentUserId.isNotBlank()) {
            LivePttSessionManager.syncPttRestrictionState(
                context = context,
                userId = currentUserId,
                serverSuspendedUntilMillis = userProfile.featureSuspendedUntilMillis(RestrictableFeature.PTT),
                isAdmin = realStaffCapabilities.isAdmin,
                isStaffOrAdmin = realStaffCapabilities.isStaff
            )
            val lockscreenRestricted = !realStaffCapabilities.isAdmin &&
                userProfile.isFeatureRestricted(RestrictableFeature.LOCKSCREEN, nowClockMs)
            LivePttSessionManager.syncLockScreenRestrictionState(
                context = context,
                restricted = lockscreenRestricted,
                notice = if (lockscreenRestricted) {
                    userProfile.featureRestrictionNotice(RestrictableFeature.LOCKSCREEN, nowClockMs)
                } else {
                    null
                }
            )
            val viewDmsRestricted = !realStaffCapabilities.isAdmin &&
                userProfile.isFeatureRestricted(RestrictableFeature.VIEW_DMS, nowClockMs)
            LivePttSessionManager.syncViewingDmsRestrictionState(viewDmsRestricted)
            val voiceCallsRestricted = !realStaffCapabilities.isAdmin &&
                userProfile.isFeatureRestricted(RestrictableFeature.VOICE_CALLS, nowClockMs)
            PrivateVoiceCallSessionManager.syncVoiceCallsRestrictionState(
                context = context,
                restricted = voiceCallsRestricted,
                notice = if (voiceCallsRestricted) {
                    userProfile.featureRestrictionNotice(RestrictableFeature.VOICE_CALLS, nowClockMs)
                } else {
                    null
                }
            )
        }
    }

    LaunchedEffect(isSuspendedNow, isCompanySubAccountLockedOut, isSubPttBlocked) {
        if (isSuspendedNow || isCompanySubAccountLockedOut) {
            LivePttSessionManager.disconnect(context)
            com.example.media.PrivateVoiceCallSessionManager.endAnyActiveCall(context)
            ActiveRoomSessionManager.clearAllForShutdown()
        } else if (isSubPttBlocked) {
            LivePttSessionManager.disconnect(context)
        }
    }

    val pendingDisablePttThreadIds by LivePttSessionManager.pendingDisablePttThreadIds.collectAsStateWithLifecycle()
    val userOptedInPttThreadIds by LivePttSessionManager.userOptedInPttThreadIds.collectAsStateWithLifecycle()
    val endedPttSessionThreadIds by LivePttSessionManager.endedPttSessionThreadIds.collectAsStateWithLifecycle()
    val isAllPttPausedForVoiceCall by LivePttSessionManager.isAllPttPausedForVoiceCall.collectAsStateWithLifecycle()
    val isAnyPrivateVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val isAnyPrivateCamActive by PrivateVoiceCallSessionManager.isCamActive.collectAsStateWithLifecycle()
    val isAnyPrivateSessionConnected by PrivateVoiceCallSessionManager.isConnected.collectAsStateWithLifecycle()
    val activePrivateCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val activeSignaledVoiceCallId by PrivateVoiceCallSessionManager.activeVoiceCallId.collectAsStateWithLifecycle()

    LaunchedEffect(
        directThreadsState,
        userProfile,
        staffCapabilities.isAdmin,
        realStaffCapabilities.isStaff,
        isSuspendedNow,
        isCompanySubAccountLockedOut,
        isSubPttBlocked,
        currentUserId,
        pendingDisablePttThreadIds,
        userOptedInPttThreadIds,
        endedPttSessionThreadIds,
        alwaysPttThreadIds,
        isAllPttPausedForVoiceCall,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected,
        isClearingOnLogin
    ) {
        if (isClearingOnLogin) {
            return@LaunchedEffect
        }
        if (isSuspendedNow || isCompanySubAccountLockedOut) {
            LivePttSessionManager.setAccountPttRestricted(true)
            LivePttSessionManager.disconnect(context)
            return@LaunchedEffect
        }
        val micBlockedEarly = (!staffCapabilities.isAdmin && userProfile?.disableMic == true) || isSubPttBlocked
        LivePttSessionManager.setAccountPttRestricted(micBlockedEarly)
        // Keep ALL live PTT connections ended while ANY video or audio session is active.
        if (isAllPttPausedForVoiceCall ||
            isAnyPrivateVoiceCallActive ||
            isAnyPrivateCamActive ||
            isAnyPrivateSessionConnected
        ) {
            return@LaunchedEffect
        }
        val threads = (directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        threads.forEach { thread ->
            LivePttSessionManager.syncActiveThreadPttFlags(
                context = context,
                thread = thread,
                currentUserId = currentUserId
            )
        }
        val hasMicPermission = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val micBlocked = micBlockedEarly
        val activeTid = LivePttSessionManager.activeThreadId.value
        val myName = userProfile?.effectiveDisplayName()?.ifBlank { initialDisplayName } ?: initialDisplayName

        val broadcastThreads = if (!micBlocked && hasMicPermission) {
            threads.filter { thread ->
                thread.id in userOptedInPttThreadIds &&
                    thread.id !in pendingDisablePttThreadIds &&
                    thread.id !in endedPttSessionThreadIds &&
                    !thread.hasAnyBlock() &&
                    !thread.isUserKicked(currentUserId) &&
                    thread.isPttEnabledFor(currentUserId) &&
                    (thread.hasAnyLiveAudioListenerOtherThan(currentUserId) ||
                        thread.isOtherPttEnabled(currentUserId) ||
                        thread.id in alwaysPttThreadIds) &&
                    !thread.isPttVoiceToTextEnabledFor(currentUserId)
            }
        } else {
            emptyList()
        }
        val targetBroadcastThread = broadcastThreads.firstOrNull { it.id == activeTid } ?: broadcastThreads.firstOrNull()

        val listenOnlyThreads = threads.filter { thread ->
            thread.id in userOptedInPttThreadIds &&
                thread.id !in pendingDisablePttThreadIds &&
                thread.id !in endedPttSessionThreadIds &&
                !thread.hasAnyBlock() &&
                !thread.isUserKicked(currentUserId) &&
                thread.isPttListenOnlyEnabledFor(currentUserId)
        }
        val targetListenOnlyThread = listenOnlyThreads.firstOrNull { it.id == activeTid } ?: listenOnlyThreads.firstOrNull()

        if (LivePttSessionManager.isAppInBackground.value || LivePttSessionManager.isLockScreenOpen.value) {
            return@LaunchedEffect
        }
        val pttQuotaAllowed = com.example.media.UsageQuotaManager.canUsePttLive().first
        if (realStaffCapabilities.isStaff && pttQuotaAllowed && (broadcastThreads.isNotEmpty() || listenOnlyThreads.isNotEmpty())) {
            val desiredMap = LinkedHashMap<String, LivePttSessionManager.DesiredPttSession>()
            broadcastThreads.forEach { t ->
                desiredMap[t.id] = LivePttSessionManager.DesiredPttSession(
                    threadId = t.id,
                    peerName = t.displayTitle(currentUserId),
                    listenOnly = false
                )
            }
            listenOnlyThreads.forEach { t ->
                if (!desiredMap.containsKey(t.id)) {
                    desiredMap[t.id] = LivePttSessionManager.DesiredPttSession(
                        threadId = t.id,
                        peerName = t.displayTitle(currentUserId),
                        listenOnly = true
                    )
                }
            }
            try {
                LivePttSessionManager.syncStaffMultiPttSessions(
                    context = context,
                    desiredSessions = desiredMap.values.toList(),
                    myUserId = currentUserId,
                    myDisplayName = myName.ifBlank { "Member" }
                )
            } catch (e: Exception) {
                Log.e("VoxStagePTT", "Multi-session Staff/Admin PTT sync skipped", e)
            }
        } else if (targetBroadcastThread != null && pttQuotaAllowed) {
            try {
                LivePttSessionManager.ensureConnected(
                    context = context,
                    threadId = targetBroadcastThread.id,
                    peerName = targetBroadcastThread.displayTitle(currentUserId),
                    myUserId = currentUserId,
                    myDisplayName = myName.ifBlank { "Member" }
                )
            } catch (e: Exception) {
                Log.e("VoxStagePTT", "Auto PTT connect skipped after login", e)
            }
        } else if (targetListenOnlyThread != null && pttQuotaAllowed) {
            try {
                LivePttSessionManager.ensureConnectedListenOnly(
                    context = context,
                    threadId = targetListenOnlyThread.id,
                    peerName = targetListenOnlyThread.displayTitle(currentUserId),
                    myUserId = currentUserId,
                    myDisplayName = myName.ifBlank { "Member" }
                )
            } catch (e: Exception) {
                Log.e("VoxStagePTT", "Auto Live Audio listen-only connect skipped", e)
            }
        } else if (LivePttSessionManager.activeThreadId.value != null &&
            (LivePttSessionManager.isConnected.value || LivePttSessionManager.isConnecting.value) &&
            !LivePttSessionManager.isThreadInConnectGraceWindow(LivePttSessionManager.activeThreadId.value) &&
            !LivePttSessionManager.isTransmitting.value &&
            !LivePttSessionManager.isVttFinalizing.value &&
            !LivePttSessionManager.isSpeechCaptureActive()
        ) {
            LivePttSessionManager.disconnect(context)
        }
    }

    var pendingAlwaysPttConflictPrompt by remember(currentUserId) {
        mutableStateOf<AlwaysPttConflictPrompt?>(null)
    }
    val previousOtherPttUidsByThread = remember(currentUserId) {
        mutableMapOf<String, Set<String>>()
    }
    val handledAlwaysPttThreadIds = remember(currentUserId) {
        mutableSetOf<String>()
    }

    LaunchedEffect(
        directThreadsState,
        alwaysPttThreadIds,
        userOptedInPttThreadIds,
        pendingDisablePttThreadIds,
        endedPttSessionThreadIds,
        currentUserId,
        isSuspendedNow,
        isCompanySubAccountLockedOut,
        isSubPttBlocked,
        isClearingOnLogin,
        isDndActive,
        userProfile,
        staffCapabilities.isAdmin,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected
    ) {
        if (isClearingOnLogin || currentUserId.isBlank()) {
            return@LaunchedEffect
        }
        // While in any active video or audio session, block receiving/prompting any PTT sessions from other DMs.
        if (isAnyPrivateVoiceCallActive ||
            isAnyPrivateCamActive ||
            isAnyPrivateSessionConnected ||
            PrivateVoiceCallSessionManager.hasAnyActiveSession()
        ) {
            if (pendingAlwaysPttConflictPrompt != null) {
                pendingAlwaysPttConflictPrompt = null
            }
            return@LaunchedEffect
        }
        val threads = (directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (threads.isNotEmpty()) {
            LivePttSessionManager.pruneAlwaysPttThreadsForUser(
                context = context,
                userId = currentUserId,
                validThreadIds = threads.map { it.id }.toSet()
            )
        }
        var triggeredCandidate: DirectThread? = null
        var triggeredByUid = ""
        for (thread in threads) {
            val otherPttUids = thread.pttEnabledUserIds
                .filter { it.isNotBlank() && it != currentUserId }
                .toSet()
            val prevOtherUids = previousOtherPttUidsByThread[thread.id].orEmpty()
            val newlyJoinedOtherUids = otherPttUids - prevOtherUids
            previousOtherPttUidsByThread[thread.id] = otherPttUids

            if (otherPttUids.isEmpty()) {
                handledAlwaysPttThreadIds.remove(thread.id)
                LivePttSessionManager.clearUserEndedPttSession(thread.id)
                if (pendingAlwaysPttConflictPrompt?.thread?.id == thread.id) {
                    pendingAlwaysPttConflictPrompt = null
                }
                continue
            }

            if (thread.id !in alwaysPttThreadIds) continue
            if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) continue
            if (thread.isGroup && (
                    thread.isMutedInGroup(currentUserId) ||
                        thread.isBannedInGroup(currentUserId) ||
                        thread.isBouncedInGroup(currentUserId) ||
                        thread.groupDisabled
                    )
            ) {
                continue
            }
            if (thread.id in pendingDisablePttThreadIds) continue
            if (thread.id in endedPttSessionThreadIds) {
                // User already ended this ongoing PTT session — do not auto-reconnect until a brand-new session starts.
                handledAlwaysPttThreadIds.add(thread.id)
                continue
            }

            val alreadyConnectedHere = (thread.id in userOptedInPttThreadIds && thread.isPttEnabledFor(currentUserId)) ||
                LivePttSessionManager.isThreadActiveOrConnected(thread.id)
            if (alreadyConnectedHere) {
                handledAlwaysPttThreadIds.add(thread.id)
                continue
            }

            val shouldTrigger = (thread.id !in handledAlwaysPttThreadIds) || newlyJoinedOtherUids.isNotEmpty()
            if (shouldTrigger && triggeredCandidate == null) {
                triggeredCandidate = thread
                triggeredByUid = (newlyJoinedOtherUids.firstOrNull() ?: otherPttUids.firstOrNull()).orEmpty()
            }
        }

        val candidate = triggeredCandidate ?: return@LaunchedEffect
        if (isSuspendedNow || isCompanySubAccountLockedOut || isDndActive) return@LaunchedEffect
        val micBlocked = (!staffCapabilities.isAdmin && userProfile?.disableMic == true) || isSubPttBlocked
        if (micBlocked) return@LaunchedEffect
        if (!com.example.media.UsageQuotaManager.canUsePttLive().first) return@LaunchedEffect

        handledAlwaysPttThreadIds.add(candidate.id)

        val hasMicPermission = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val threadTitle = candidate.displayTitle(currentUserId).ifBlank { "Private Chat" }
        if (!hasMicPermission) {
            scope.launch {
                snackbarHostState.showTopMessage(
                    "$threadTitle went PTT Live — grant Microphone permission to auto-connect Always PTT."
                )
            }
            return@LaunchedEffect
        }

        val triggerUserName = candidate.participantNamesById[triggeredByUid]?.takeIf { it.isNotBlank() }
            ?: if (!candidate.isGroup) candidate.otherName(currentUserId).ifBlank { threadTitle } else "Someone"

        val conflictSessionLabel = LivePttSessionManager.detectActiveSessionConflictForAlwaysPtt(
            targetThreadId = candidate.id,
            currentUserId = currentUserId,
            allThreads = threads
        )
        if (conflictSessionLabel != null) {
            pendingAlwaysPttConflictPrompt = AlwaysPttConflictPrompt(
                thread = candidate,
                triggerUserName = triggerUserName,
                threadTitle = threadTitle,
                currentSessionLabel = conflictSessionLabel
            )
        } else {
            LivePttSessionManager.clearVolumeDownVttTarget()
            LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
            mainViewModel.connectPttForDirectThread(
                context = context,
                thread = candidate,
                bypassSingleSessionCheck = false,
                customConnectedMessage = "Always PTT auto-connected with $threadTitle"
            )
        }
    }

    val latestAllDirectThreads by rememberUpdatedState(allDirectThreads)
    DisposableEffect(currentUserId) {
        com.example.media.UsageQuotaManager.startMetering(context)
        PrivateVoiceCallSessionManager.onCallEndedExternally = { endedThreadId ->
            CallRingtoneEngine.stopAll()
            GlobalFloatingVideoManager.clearFloatingStateOnly(endedThreadId)
            val matchedThread = latestAllDirectThreads.firstOrNull { it.id == endedThreadId }
            if (matchedThread != null && !matchedThread.voxOfficial && (
                    !matchedThread.isGroup ||
                        matchedThread.voiceCallState == DirectThread.VOICE_CALL_RINGING ||
                        matchedThread.voiceCallState == DirectThread.VOICE_CALL_ACTIVE
                    )
            ) {
                mainViewModel.endVoiceCallSignal(
                    thread = matchedThread,
                    forceEndSession = !matchedThread.isGroup
                )
            }
        }
        onDispose {
            runCatching { com.example.media.UsageQuotaManager.stopMetering() }
            PrivateVoiceCallSessionManager.onCallEndedExternally = null
            runCatching { CallRingtoneEngine.stopAll() }
            runCatching { LivePttSessionManager.disconnect(context.applicationContext) }
            runCatching { PrivateVoiceCallSessionManager.endAnyActiveCall(context.applicationContext) }
            runCatching { ActiveRoomSessionManager.clearAllForShutdown() }
        }
    }

    // Remote hangup sync across the whole app (even when user navigated away from the DM screen).
    // Ends both traditional signaled voice calls and 1-on-1 video/voice call sessions when the peer taps Hang Up.
    val activeSessionStartedAtMillis by PrivateVoiceCallSessionManager.sessionStartedAtMillis.collectAsStateWithLifecycle()
    val privateLocalVideoTrack by PrivateVoiceCallSessionManager.localVideoTrack.collectAsStateWithLifecycle()
    val privateRemoteVideoTracks by PrivateVoiceCallSessionManager.remoteVideoTracks.collectAsStateWithLifecycle()
    val isForegroundRoomCamActive by ActiveRoomSessionManager.isForegroundRoomCamActive.collectAsStateWithLifecycle()
    val isForegroundRoomViewingLiveVideo by ActiveRoomSessionManager.isForegroundRoomViewingLiveVideo.collectAsStateWithLifecycle()
    val activeMinimizedRoomForWakeLock by ActiveRoomSessionManager.activeSession.collectAsStateWithLifecycle()
    val globalFloatingVideoForWakeLock by GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
    val keepScreenAwakeForCameraOrVideo = isAnyPrivateCamActive ||
        privateLocalVideoTrack != null ||
        privateRemoteVideoTracks.isNotEmpty() ||
        isForegroundRoomCamActive ||
        isForegroundRoomViewingLiveVideo ||
        activeMinimizedRoomForWakeLock?.isCamActive == true ||
        globalFloatingVideoForWakeLock != null
    DisposableEffect(keepScreenAwakeForCameraOrVideo) {
        val window = (context as? Activity)?.window
        if (keepScreenAwakeForCameraOrVideo) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    LaunchedEffect(
        globalFloatingVideoForWakeLock,
        isAnyPrivateCamActive,
        isForegroundRoomCamActive,
        isInPipMode
    ) {
        val activeSession = globalFloatingVideoForWakeLock
        val canFlip = activeSession != null && (
            activeSession.isSelf ||
                (activeSession.sourceType == FloatingVideoSourceType.DM && isAnyPrivateCamActive) ||
                (activeSession.sourceType == FloatingVideoSourceType.ROOM && isForegroundRoomCamActive)
            )
        (context as? MainActivity)?.syncFloatingVideoPipParams(
            hasActiveFloatingVideo = activeSession != null,
            showFlipAction = canFlip
        )
        if (isInPipMode && activeSession == null) {
            runCatching { (context as? Activity)?.moveTaskToBack(false) }
        }
    }
    LaunchedEffect(
        allDirectThreads,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected,
        activePrivateCallThreadId,
        activeSignaledVoiceCallId,
        activeSessionStartedAtMillis
    ) {
        val activeTid = activePrivateCallThreadId ?: return@LaunchedEffect
        val hasLiveSession = isAnyPrivateVoiceCallActive || isAnyPrivateCamActive || isAnyPrivateSessionConnected
        if (!hasLiveSession) return@LaunchedEffect
        val activeThread = allDirectThreads.firstOrNull { it.id == activeTid } ?: return@LaunchedEffect
        if (activeThread.isGroup) return@LaunchedEffect
        val activeCid = activeSignaledVoiceCallId
        val matchesCallId = !activeCid.isNullOrBlank() && activeThread.voiceCallId == activeCid
        val matchesRemoteHangup = activeThread.voiceCallState == DirectThread.VOICE_CALL_ENDED &&
            activeThread.voiceCallCallerId.isNotBlank() &&
            activeThread.voiceCallCallerId != currentUserId &&
            activeThread.voiceCallStartedAtMillis > 0L &&
            activeSessionStartedAtMillis > 0L &&
            activeThread.voiceCallStartedAtMillis >= activeSessionStartedAtMillis - 3_000L
        val isEndedOrRejected = activeThread.voiceCallState == DirectThread.VOICE_CALL_ENDED ||
            activeThread.voiceCallState == DirectThread.VOICE_CALL_REJECTED
        if ((matchesCallId && isEndedOrRejected) || matchesRemoteHangup) {
            CallRingtoneEngine.stopAll()
            GlobalFloatingVideoManager.clearFloatingStateOnly(activeTid)
            if (activeThread.isBroadcastingVideo(currentUserId)) {
                val hangupRepo = VoxStageRepository(resolveFirestoreInstance(context, firestoreDatabaseId))
                runCatching { hangupRepo.setDirectThreadVideoBroadcasting(activeTid, broadcasting = false) }
            }
            val restoredPtt = PrivateVoiceCallSessionManager.endCallForThread(context, activeTid)
            snackbarHostState.showTopMessage(
                if (restoredPtt) "Call ended — Push-to-Talk connections restored."
                else "Call ended."
            )
        }
    }

    // App-wide incoming DM / Group DM voice call ringing detection
    // Allowed even while already in a video or audio session on another DM so the user can Accept, Reject, or Call Right Back.
    val incomingVoiceCallThread = remember(
        allDirectThreads,
        currentUserId,
        nowClockMs,
        isSuspendedNow,
        isCompanySubAccountLockedOut,
        isClearingOnLogin,
        isDndActive,
        isAnyPrivateVoiceCallActive,
        activePrivateCallThreadId
    ) {
        if (isClearingOnLogin || isSuspendedNow || isCompanySubAccountLockedOut || isDndActive) {
            null
        } else {
            allDirectThreads.firstOrNull { thread ->
                !(isAnyPrivateVoiceCallActive && activePrivateCallThreadId == thread.id) &&
                    thread.isIncomingVoiceCallRingingFor(currentUserId, nowClockMs)
            }
        }
    }

    LaunchedEffect(incomingVoiceCallThread?.voiceCallId) {
        val callId = incomingVoiceCallThread?.voiceCallId
        val callerId = incomingVoiceCallThread?.voiceCallCallerId.orEmpty()
        if (!callId.isNullOrBlank()) {
            CallRingtoneEngine.startIncomingRing(context, callId, callerUserId = callerId)
        } else {
            CallRingtoneEngine.stopIncomingRing()
        }
    }

    var pendingAcceptIncomingThread by remember { mutableStateOf<DirectThread?>(null) }

    fun connectAcceptedIncomingCall(targetThread: DirectThread) {
        if (!realStaffCapabilities.isAdmin) {
            userProfile?.featureRestrictionNotice(RestrictableFeature.VOICE_CALLS, nowClockMs)?.let { notice ->
                CallRingtoneEngine.stopIncomingRing()
                scope.launch { snackbarHostState.showTopMessage(notice) }
                return
            }
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            scope.launch {
                snackbarHostState.showTopMessage(voiceQuotaMsg ?: "Voice call limit reached.")
            }
            return
        }
        val micRestricted = !staffCapabilities.isAdmin && userProfile?.disableMic == true
        if (micRestricted) {
            scope.launch {
                snackbarHostState.showTopMessage("Microphone access is disabled on your account.")
            }
            return
        }
        CallRingtoneEngine.stopIncomingRing()
        DirectMessageNotificationHelper.cancelIncomingVoiceCall(context, targetThread.id)
        val myName = userProfile?.effectiveDisplayName()?.ifBlank { initialDisplayName } ?: initialDisplayName
        val peerTitle = targetThread.displayTitle(currentUserId).ifBlank { "Private Chat" }
        val callId = targetThread.voiceCallId
        scope.launch {
            // If currently in another DM video or audio session, end it cleanly FIRST before accepting the incoming call.
            val prevCallTid = PrivateVoiceCallSessionManager.activeThreadId.value
            val hadPreviousSession = !prevCallTid.isNullOrBlank() &&
                prevCallTid != targetThread.id &&
                PrivateVoiceCallSessionManager.hasAnyActiveSession()
            if (hadPreviousSession && prevCallTid != null) {
                val prevCallId = PrivateVoiceCallSessionManager.activeVoiceCallId.value
                CallRingtoneEngine.stopAll()
                GlobalFloatingVideoManager.clearFloatingStateOnly(prevCallTid)
                mainViewModel.setDirectThreadVideoBroadcast(prevCallTid, broadcasting = false)
                val prevThread = allDirectThreads.firstOrNull { it.id == prevCallTid }
                if (prevThread != null && !prevThread.voxOfficial) {
                    mainViewModel.endVoiceCallSignal(
                        thread = prevThread,
                        expectedCallId = prevCallId,
                        forceEndSession = !prevThread.isGroup
                    )
                }
                PrivateVoiceCallSessionManager.endAnyActiveCallSuspend(
                    context = context,
                    resumePausedPtt = false
                )
            }
            // Pause ALL live PTT connections across the app before connecting the voice call.
            LivePttSessionManager.pauseAllPttForVoiceCall(context)
            val signalRes = mainViewModel.acceptIncomingVoiceCallSignal(targetThread)
            if (signalRes.isFailure) {
                LivePttSessionManager.resumePausedPttAfterVoiceCall(context)
                snackbarHostState.showTopMessage(
                    signalRes.exceptionOrNull()?.message ?: "Could not accept voice call."
                )
                return@launch
            }
            PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
            val connectRes = PrivateVoiceCallSessionManager.connectForThread(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                userId = currentUserId,
                displayName = myName.ifBlank { "Member" },
                markAsVoiceCall = true,
                isExplicitVoiceCall = true,
                isListenOnly = false,
                startForegroundService = true
            )
            if (connectRes.isFailure) {
                PrivateVoiceCallSessionManager.setActiveVoiceCallId(null)
                LivePttSessionManager.resumePausedPttAfterVoiceCall(context)
                snackbarHostState.showTopMessage(
                    connectRes.exceptionOrNull()?.message ?: "Voice call connection failed."
                )
                return@launch
            }
            PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(context, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                enabled = true,
                markExplicitVoiceCall = true
            )
            navigateForward(dmRoute(targetThread.id))
            snackbarHostState.showTopMessage("Voice call connected with $peerTitle")
        }
    }

    val incomingCallMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingAcceptIncomingThread
        pendingAcceptIncomingThread = null
        if (granted && pending != null) {
            connectAcceptedIncomingCall(pending)
        } else if (!granted) {
            scope.launch {
                snackbarHostState.showTopMessage("Microphone permission is required to answer voice calls.")
            }
        }
    }

    fun requestAcceptIncomingCall(targetThread: DirectThread) {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            connectAcceptedIncomingCall(targetThread)
        } else {
            pendingAcceptIncomingThread = targetThread
            incomingCallMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(pendingAcceptVoiceCallThreadId, allDirectThreads) {
        val targetThreadId = pendingAcceptVoiceCallThreadId ?: return@LaunchedEffect
        val matched = allDirectThreads.firstOrNull { it.id == targetThreadId } ?: return@LaunchedEffect
        onConsumePendingAcceptVoiceCallThread()
        if (matched.isIncomingVoiceCallRingingFor(currentUserId, nowClockMs) ||
            matched.voiceCallState == DirectThread.VOICE_CALL_ACTIVE
        ) {
            requestAcceptIncomingCall(matched)
        }
    }

    // App-wide incoming Live Video prompt: asks partner whether to join Video (Audio Off),
    // Audio Only, or Video & Audio before connecting any audio or video streams.
    val dismissedLiveVideoKeys = remember(currentUserId) { mutableStateListOf<String>() }
    LaunchedEffect(allDirectThreads, currentUserId) {
        val activeKeys = buildSet {
            allDirectThreads.forEach { t ->
                t.videoBroadcasterIds.forEach { uid ->
                    if (uid.isNotBlank() && uid != currentUserId) {
                        add("${t.id}:$uid")
                    }
                }
            }
        }
        dismissedLiveVideoKeys.removeAll { it !in activeKeys }
    }
    val pendingExternalVideoJoinState by PendingDmVideoJoinStore.pending.collectAsStateWithLifecycle()
    val incomingLiveVideoInvite = remember(
        allDirectThreads,
        currentUserId,
        dismissedLiveVideoKeys.size,
        isClearingOnLogin,
        isSuspendedNow,
        isReturningDeviceFlagged,
        isCompanySubAccountLockedOut,
        incomingVoiceCallThread,
        isLockScreenOpen,
        activePrivateCallThreadId,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected,
        globalFloatingVideoForWakeLock,
        pendingExternalVideoJoinState,
        isDndActive
    ) {
        if (isClearingOnLogin ||
            isSuspendedNow ||
            isReturningDeviceFlagged ||
            isCompanySubAccountLockedOut ||
            isDndActive ||
            incomingVoiceCallThread != null ||
            isLockScreenOpen ||
            pendingExternalVideoJoinState != null
        ) {
            null
        } else {
            val hasAnyActiveVideoOrAudioSession = isAnyPrivateVoiceCallActive ||
                isAnyPrivateCamActive ||
                isAnyPrivateSessionConnected
            var matched: Triple<DirectThread, String, String>? = null
            for (thread in allDirectThreads) {
                if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(currentUserId)) continue
                // Block incoming live video sessions from any OTHER DM while already in a video or audio session.
                if (hasAnyActiveVideoOrAudioSession && activePrivateCallThreadId != thread.id) continue
                if (globalFloatingVideoForWakeLock != null &&
                    !(globalFloatingVideoForWakeLock?.sourceType == FloatingVideoSourceType.DM &&
                        globalFloatingVideoForWakeLock?.sourceId == thread.id)
                ) continue
                val broadcasterUid = thread.videoBroadcasterIds.firstOrNull { uid ->
                    uid.isNotBlank() && uid != currentUserId
                } ?: continue
                val key = "${thread.id}:$broadcasterUid"
                if (key in dismissedLiveVideoKeys) continue
                val alreadyConnectedOnThread = activePrivateCallThreadId == thread.id &&
                    (isAnyPrivateVoiceCallActive || isAnyPrivateCamActive || isAnyPrivateSessionConnected)
                val alreadyFloatingOnThread =
                    globalFloatingVideoForWakeLock?.sourceType == FloatingVideoSourceType.DM &&
                        globalFloatingVideoForWakeLock?.sourceId == thread.id
                if (alreadyConnectedOnThread || alreadyFloatingOnThread) continue
                val baseName = if (thread.isGroup) {
                    com.example.data.LiveDisplayNameRegistry.resolveOrNull(broadcasterUid)
                        ?: thread.participantNamesById[broadcasterUid]?.ifBlank { null }
                        ?: thread.displayTitle(currentUserId)
                } else {
                    thread.otherName(currentUserId)
                }.ifBlank { "VOX User" }
                val resolvedName = com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                    context = context,
                    friendUserId = broadcasterUid,
                    fallbackName = baseName
                )
                matched = Triple(thread, broadcasterUid, resolvedName)
                break
            }
            matched
        }
    }

    var pendingVideoAudioOnlyThread by remember { mutableStateOf<DirectThread?>(null) }
    var pendingVideoAndAudioInvite by remember { mutableStateOf<Triple<DirectThread, String, String>?>(null) }

    fun connectVideoAudioOnlyNow(targetThread: DirectThread) {
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(targetThread.id)
        if (!allowed) {
            scope.launch {
                snackbarHostState.showTopMessage(reason ?: "You can only be in 1 phone voice call at a time.")
            }
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            scope.launch {
                snackbarHostState.showTopMessage(voiceQuotaMsg ?: "Voice call limit reached.")
            }
            return
        }
        val micRestricted = !staffCapabilities.isAdmin && userProfile?.disableMic == true
        if (micRestricted) {
            scope.launch {
                snackbarHostState.showTopMessage("Microphone access is disabled on your account.")
            }
            return
        }
        val myName = userProfile?.effectiveDisplayName()?.ifBlank { initialDisplayName } ?: initialDisplayName
        val peerTitle = targetThread.displayTitle(currentUserId).ifBlank { "Private Chat" }
        scope.launch {
            LivePttSessionManager.pauseAllPttForVoiceCall(context)
            val connectRes = PrivateVoiceCallSessionManager.connectForThread(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                userId = currentUserId,
                displayName = myName.ifBlank { "Member" },
                markAsVoiceCall = true,
                isExplicitVoiceCall = true,
                isListenOnly = false,
                startForegroundService = true,
                initialRemoteAudioMuted = false
            )
            if (connectRes.isFailure) {
                LivePttSessionManager.resumePausedPttAfterVoiceCall(context)
                snackbarHostState.showTopMessage(
                    connectRes.exceptionOrNull()?.message ?: "Could not connect audio."
                )
                return@launch
            }
            PrivateVoiceCallSessionManager.setRemoteAudioMuted(context, false)
            PrivateVoiceCallSessionManager.setMicEnabled(
                context = context,
                threadId = targetThread.id,
                peerName = peerTitle,
                enabled = true,
                markExplicitVoiceCall = true
            )
            val viewedTid = if (currentRoute == ROUTE_DM) backStackEntry?.arguments?.getString("threadId") else null
            if (viewedTid != targetThread.id) {
                navigateForward(dmRoute(targetThread.id))
            }
            snackbarHostState.showTopMessage("Joined $peerTitle with audio only.")
        }
    }

    val videoAudioOnlyMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingVideoAudioOnlyThread
        pendingVideoAudioOnlyThread = null
        if (granted && target != null) {
            connectVideoAudioOnlyNow(target)
        } else if (!granted) {
            scope.launch {
                snackbarHostState.showTopMessage("Microphone permission is required to join audio.")
            }
        }
    }

    fun requestJoinVideoAudioOnly(targetThread: DirectThread, broadcasterUid: String) {
        val key = "${targetThread.id}:$broadcasterUid"
        if (key !in dismissedLiveVideoKeys) dismissedLiveVideoKeys.add(key)
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            connectVideoAudioOnlyNow(targetThread)
        } else {
            pendingVideoAudioOnlyThread = targetThread
            videoAudioOnlyMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openVideoWithModeFromPrompt(
        targetThread: DirectThread,
        broadcasterUid: String,
        broadcasterName: String,
        joinMode: DmVideoJoinMode
    ) {
        val key = "${targetThread.id}:$broadcasterUid"
        if (key !in dismissedLiveVideoKeys) dismissedLiveVideoKeys.add(key)
        PendingDmVideoJoinStore.request(
            PendingDmVideoJoinRequest(
                threadId = targetThread.id,
                broadcasterUid = broadcasterUid,
                broadcasterName = broadcasterName,
                joinMode = joinMode,
                popOutFloating = false
            )
        )
        val viewedTid = if (currentRoute == ROUTE_DM) backStackEntry?.arguments?.getString("threadId") else null
        if (viewedTid != targetThread.id) {
            navigateForward(dmRoute(targetThread.id))
        }
    }

    val videoAndAudioMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val invite = pendingVideoAndAudioInvite
        pendingVideoAndAudioInvite = null
        if (invite != null) {
            val (t, bUid, bName) = invite
            if (granted) {
                openVideoWithModeFromPrompt(t, bUid, bName, DmVideoJoinMode.VIDEO_AND_AUDIO)
            } else {
                openVideoWithModeFromPrompt(t, bUid, bName, DmVideoJoinMode.VIDEO_ONLY)
                scope.launch {
                    snackbarHostState.showTopMessage("Mic permission denied — joining video with audio off.")
                }
            }
        }
    }

    fun requestJoinVideoAndAudio(targetThread: DirectThread, broadcasterUid: String, broadcasterName: String) {
        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(targetThread.id)
        if (!allowed) {
            scope.launch {
                snackbarHostState.showTopMessage(reason ?: "You can only be in 1 phone voice call at a time.")
            }
            return
        }
        val (voiceQuotaOk, voiceQuotaMsg) = com.example.media.UsageQuotaManager.canUseVoiceCall(triggerPrompt = true)
        if (!voiceQuotaOk) {
            val key = "${targetThread.id}:$broadcasterUid"
            if (key !in dismissedLiveVideoKeys) dismissedLiveVideoKeys.add(key)
            scope.launch {
                snackbarHostState.showTopMessage(voiceQuotaMsg ?: "Voice call limit reached — joining video with audio off.")
            }
            openVideoWithModeFromPrompt(targetThread, broadcasterUid, broadcasterName, DmVideoJoinMode.VIDEO_ONLY)
            return
        }
        val micRestricted = !staffCapabilities.isAdmin && userProfile?.disableMic == true
        if (micRestricted) {
            scope.launch {
                snackbarHostState.showTopMessage("Microphone is disabled — joining video with audio off.")
            }
            openVideoWithModeFromPrompt(targetThread, broadcasterUid, broadcasterName, DmVideoJoinMode.VIDEO_ONLY)
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            openVideoWithModeFromPrompt(targetThread, broadcasterUid, broadcasterName, DmVideoJoinMode.VIDEO_AND_AUDIO)
        } else {
            pendingVideoAndAudioInvite = Triple(targetThread, broadcasterUid, broadcasterName)
            videoAndAudioMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var lastAlertedPriorityChirpMs by remember(currentUserId) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(directThreadsState, currentUserId, isDndActive) {
        val threads = (directThreadsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val newest = threads
            .filter {
                it.hasActivePriorityChirpFor(currentUserId) &&
                    it.lastPriorityChirpAtMillis > lastAlertedPriorityChirpMs &&
                    (!isDndActive || it.lastPriorityChirpPoints >= 2)
            }
            .maxByOrNull { it.lastPriorityChirpAtMillis }
        if (newest != null) {
            lastAlertedPriorityChirpMs = newest.lastPriorityChirpAtMillis
            com.example.media.PttChirpSoundEngine.playPriorityBreakInChirp(
                urgent = newest.lastPriorityChirpPoints >= 2
            )
            LivePttSessionManager.triggerPttHaptic(context)
            snackbarHostState.showTopMessage(
                "Priority Break-In Chirp from ${newest.lastPriorityChirpSenderName}: ${newest.lastPriorityChirpMessage}"
            )
        }
    }

    LaunchedEffect(
        userProfile?.proMember,
        userProfile?.proTier,
        userProfile?.proExpiresAtMillis,
        userProfile?.proLifetime,
        userProfile?.companySubAccount,
        staffCapabilities.tier
    ) {
        try {
            val profileObj = userProfile ?: UserProfile()
            val maxSec = profileObj.pttMaxDurationSeconds(staffCapabilities.tier)
            LivePttSessionManager.setMaxDurationSeconds(maxSec)
            val maxVoiceNoteSec = profileObj.voiceNoteMaxDurationSeconds(staffCapabilities.tier)
            LivePttSessionManager.setMaxVoiceNoteSeconds(maxVoiceNoteSec)
        } catch (e: Exception) {
            Log.e("MainActivity", "setMaxDurationSeconds failed", e)
        }
    }

    LaunchedEffect(userProfile?.selectedPttTheme, userProfile?.selectedPttChirp) {
        try {
            val profile = userProfile ?: UserProfile()
            LivePttSessionManager.setPttCustomization(
                theme = profile.selectedPttThemeEnum(),
                chirp = profile.selectedPttChirpEnum()
            )
        } catch (e: Exception) {
            Log.e("MainActivity", "setPttCustomization failed", e)
        }
    }

    var pttSpamAlertDialogEvent by remember { mutableStateOf<LivePttSessionManager.PttSpamAlertEvent?>(null) }

    LaunchedEffect(Unit) {
        LivePttSessionManager.limitReachedEvents.collect { msg ->
            snackbarHostState.showTopMessage(msg)
        }
    }

    LaunchedEffect(Unit) {
        LivePttSessionManager.pttSpamAlertEvents.collect { event ->
            pttSpamAlertDialogEvent = event
        }
    }

    LaunchedEffect(Unit) {
        com.example.media.UsageQuotaManager.quotaExceededEvents.collect { msg ->
            snackbarHostState.showTopMessage(msg)
        }
    }

    LaunchedEffect(Unit) {
        mainViewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showTopMessage(msg)
        }
    }

    LaunchedEffect(playBillingManager) {
        playBillingManager.events.collect { event ->
            when (event) {
                is PlayBillingEvent.PurchaseVerifiedAndConsumed -> {
                    mainViewModel.buyPoints(
                        pointsToBuy = event.points,
                        playOrderId = event.orderId,
                        playProductId = event.productId
                    )
                }
                is PlayBillingEvent.ProSubscriptionVerified -> {
                    val purchasedTier = ProTier.fromProductId(event.productId)
                    mainViewModel.activateProMembership(
                        paidWithPoints = false,
                        playOrderId = event.orderId,
                        playProductId = event.productId,
                        targetTier = purchasedTier
                    )
                    if (purchasedTier == ProTier.BUSINESS) {
                        val bizReg = activePendingBizReg
                            ?: SubAccountLoginPrefs.getPendingBusinessRegistration(context)
                        if (bizReg != null) {
                            if (bizReg.companyCode.isNotBlank() && bizReg.pin.isNotBlank()) {
                                mainViewModel.saveCompanyCodeAndPin(
                                    companyName = bizReg.companyName.ifBlank {
                                        "${userProfile?.displayName ?: initialDisplayName} Team"
                                    },
                                    companyCodeInput = bizReg.companyCode,
                                    pinInput = bizReg.pin,
                                    ownerEmail = bizReg.businessEmail.ifBlank { initialEmail }
                                )
                            }
                            SubAccountLoginPrefs.clearPendingBusinessRegistration(context)
                            activePendingBizReg = null
                        }
                        navigateForward(ROUTE_COMPANY_TEAM)
                    }
                }
                is PlayBillingEvent.MinutePackVerifiedAndConsumed -> {
                    val recipientId = event.recipientUserId
                    if (!recipientId.isNullOrBlank()) {
                        mainViewModel.giftMinutePackToUser(
                            targetUserId = recipientId,
                            targetName = event.recipientDisplayName?.ifBlank { "Member" } ?: "Member",
                            pack = event.pack,
                            playOrderId = event.orderId,
                            playProductId = event.productId
                        )
                    } else {
                        mainViewModel.purchaseMinutePack(
                            pack = event.pack,
                            playOrderId = event.orderId,
                            playProductId = event.productId
                        )
                    }
                }
                is PlayBillingEvent.Message -> {
                    snackbarHostState.showTopMessage(event.text)
                }
            }
        }
    }

    LaunchedEffect(
        pendingRoomTransfer?.transferType,
        pendingRoomTransfer?.targetRoomId,
        pendingRoomTransfer?.targetThreadId,
        pendingRoomTransfer?.createdAt
    ) {
        val transfer = pendingRoomTransfer ?: return@LaunchedEffect
        val tsKey = transfer.createdAt?.toDate()?.time ?: 0L
        val note = if (transfer.reason.isNotBlank()) " (${transfer.reason})" else ""
        val inviterName = transfer.movedByAdminName.ifBlank { "Someone" }
        val inviteEvent = if (transfer.isSupportDmTransfer() && transfer.targetThreadId.isNotBlank()) {
            val supportLabel = transfer.targetSupportName.ifBlank { "Support" }
            IncomingInvitePopupEvent(
                id = "transfer_dm_${transfer.targetThreadId}_$tsKey",
                isRoomInvite = false,
                title = supportLabel,
                subtitle = "DM Invite",
                body = "$inviterName invited you to chat with $supportLabel$note",
                targetThreadId = transfer.targetThreadId,
                inviterName = inviterName,
                consumesRoomTransfer = true
            )
        } else if (transfer.targetRoomId.isNotBlank()) {
            val roomTitle = transfer.targetRoomTitle.ifBlank { "Chat Room" }
            IncomingInvitePopupEvent(
                id = "transfer_room_${transfer.targetRoomId}_$tsKey",
                isRoomInvite = true,
                title = roomTitle,
                subtitle = "Room Invite",
                body = "$inviterName invited you to join \"$roomTitle\"$note",
                targetRoomId = transfer.targetRoomId,
                inviterName = inviterName,
                consumesRoomTransfer = true
            )
        } else {
            null
        }
        if (inviteEvent != null && incomingInvitePopup?.id != inviteEvent.id) {
            incomingInvitePopup = inviteEvent
        }
    }

    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.incomingInviteEvents.collect { invite ->
            if (incomingInvitePopup?.id != invite.id) {
                incomingInvitePopup = invite
            }
        }
    }

    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.friendAlertEvents.collect { thread ->
            if (!latestIsDndActive) {
                incomingFriendAlertThread = thread
            }
        }
    }

    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.groupUrgentAlertEvents.collect { thread ->
            incomingGroupUrgentAlertThread = thread
        }
    }

    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.friendOnlineEvents.collect { (_, friendName) ->
            if (!latestIsDndActive) {
                snackbarHostState.showTopMessage("$friendName is now online")
            }
        }
    }

    LaunchedEffect(Unit) {
        DirectMessageNotificationHelper.newFollowerEvents.collect { event ->
            if (!latestIsDndActive) {
                snackbarHostState.showTopMessage("👤 ${event.title}")
            }
        }
    }

    // Post likes, story likes, reactions, and comments are routed directly to the
    // Notification Bell tab at the top of the Chat tab (no snackbar or phone notification).

    // Real-time Staff / Admin Force-Disconnect & Session Reset observer
    var lastHandledForceSessionResetMs by remember(currentUserId) { mutableLongStateOf(-1L) }
    LaunchedEffect(currentUserId, realUserProfile?.forceSessionResetAtMillis) {
        val resetAt = realUserProfile?.forceSessionResetAtMillis ?: return@LaunchedEffect
        val prefs = context.getSharedPreferences("vox_session_reset_prefs", Context.MODE_PRIVATE)
        val prefKey = "last_reset_$currentUserId"
        val savedHandled = prefs.getLong(prefKey, 0L)
        if (lastHandledForceSessionResetMs < 0L) {
            lastHandledForceSessionResetMs = maxOf(savedHandled, resetAt)
            // If a brand-new reset arrived within the last 15 seconds while the app was opening, honor it once.
            val nowMs = System.currentTimeMillis()
            if (resetAt > savedHandled && (nowMs - resetAt) in 0L..15_000L) {
                prefs.edit().putLong(prefKey, resetAt).apply()
                com.example.media.AppConnectionShutdownManager.forceResetSessionsForUser(context, currentUserId)
                val by = realUserProfile.forceSessionResetByName.ifBlank { "Staff" }
                snackbarHostState.showTopMessage(
                    "⚡ Your audio, video & PTT sessions were reset by $by so you can reconnect cleanly."
                )
            }
            return@LaunchedEffect
        }
        if (resetAt > lastHandledForceSessionResetMs) {
            lastHandledForceSessionResetMs = resetAt
            prefs.edit().putLong(prefKey, resetAt).apply()
            com.example.media.AppConnectionShutdownManager.forceResetSessionsForUser(context, currentUserId)
            val by = realUserProfile.forceSessionResetByName.ifBlank { "Staff" }
            snackbarHostState.showTopMessage(
                "⚡ Your audio, video & PTT sessions were reset by $by so you can reconnect cleanly."
            )
        }
    }

    val allLiveRoomsForStaffQuick = (publicRoomsState as? UiState.Success)?.data.orEmpty()
    val staffUserQuickController = rememberStaffUserQuickController(
        staffCapabilities = staffCapabilities,
        currentUserId = currentUserId,
        isAppOwner = isAppOwner,
        allUsers = allUsers,
        directoryEntries = directoryEntries,
        staffRoles = staffRoles,
        moderationFiles = allModerationFiles,
        liveRooms = allLiveRoomsForStaffQuick,
        businessUserIds = businessUserIds,
        onObserveUserFileNotes = mainViewModel::observeUserFileNotes,
        onAddStaffNoteToUserFile = { uid, name, text, onSaved ->
            mainViewModel.addStaffNoteToUserFile(
                targetUserId = uid,
                targetName = name,
                noteText = text,
                onSaved = onSaved
            )
        },
        onUpdateUserFileNote = mainViewModel::updateUserFileNote,
        onDeleteUserFileNote = mainViewModel::deleteUserFileNote,
        onResolveInvestigation = mainViewModel::resolveUserInvestigation,
        onLoadUserProfile = mainViewModel::fetchUserProfileOnce,
        onAdminEditUser = mainViewModel::adminEditUser,
        onSetUserStaffTier = mainViewModel::setUserStaffTier,
        onSuspendUser = mainViewModel::suspendUser,
        onAdminRemoveUserSuspension = { targetUid, targetName ->
            mainViewModel.adminRemoveUserSuspension(
                targetUserId = targetUid,
                targetName = targetName
            )
        },
        onUpdateUserFeatureRestrictions = mainViewModel::updateUserFeatureRestrictions,
        onToggleMessagingDisabled = { uid, name, disabled ->
            mainViewModel.setUserMessagingDisabled(uid, name, disabled)
        },
        onSendDirectAlert = mainViewModel::sendDirectAlert,
        onSendUserToRoom = mainViewModel::sendUserToRoom,
        onSendUserToSupportChat = mainViewModel::sendUserToSupportChat,
        onAdminRevokeBusinessAccount = mainViewModel::adminRevokeBusinessAccount,
        onSubmitSupportSuspensionRequest = { uid, name, reason, onSubmitted ->
            mainViewModel.submitSupportSuspensionRequest(
                targetUserId = uid,
                targetName = name,
                reason = reason,
                onSubmitted = onSubmitted
            )
        },
        onSubmitBusinessApprovalRequest = { uid, name, action, reason, onSubmitted ->
            mainViewModel.submitSupportSuspensionRequest(
                targetUserId = uid,
                targetName = name,
                reason = reason,
                requestType = action.requestType,
                isBusinessAccount = true,
                onSubmitted = onSubmitted
            )
        },
        onLiftPttSuspension = { uid, name ->
            mainViewModel.liftPttSuspension(targetUserId = uid, targetName = name)
        },
        onSuspendUserPtt24h = { uid, name, reason ->
            mainViewModel.suspendUserPtt24h(targetUserId = uid, targetName = name, reason = reason)
        },
        onGrantAppPerk = mainViewModel::grantAppPerk,
        onReportOwnerTamperAttempt = mainViewModel::reportAppOwnerProtectionAttempt,
        onForceDisconnectUserSessions = mainViewModel::forceDisconnectUserSessions,
        onLoadAdminUserHistory = mainViewModel::loadAdminUserHistoryBundle,
        onLoadActivityLimitPeek = mainViewModel::loadUserActivityLimitPeek,
        onLoadUserCurrentSessions = mainViewModel::loadUserCurrentSessions,
        onStartInvisiblePttListenIn = { threadId, title ->
            mainViewModel.startOwnerInvisiblePttListenIn(
                context = context,
                threadId = threadId,
                title = title
            )
        },
        onLoadUserDirectThreadsInvisible = mainViewModel::loadUserDirectThreadsInvisible,
        onLoadDirectThreadMessagesInvisible = mainViewModel::loadDirectThreadMessagesInvisible,
        blockedUserIds = userProfile?.blockedUserIds.orEmpty(),
        onBlockUser = { uid, name -> mainViewModel.blockContact(uid, name) },
        onUnblockUser = { uid, name -> mainViewModel.unblockUser(uid, name) }
    )

    var miniUserPostsTarget by remember { mutableStateOf<MiniUserPostsTarget?>(null) }
    val miniUserPostsController = remember {
        MiniUserPostsController { target ->
            miniUserPostsTarget = target
        }
    }

    var miniUserPhotosTarget by remember { mutableStateOf<MiniUserPhotosTarget?>(null) }
    val miniUserPhotosController = remember {
        MiniUserPhotosController { target ->
            miniUserPhotosTarget = target
        }
    }

    val minutePackGiftController = remember(userProfile, realStaffCapabilities.isAdmin, nowClockMs) {
        MinutePackGiftController { target ->
            if (!realStaffCapabilities.isAdmin) {
                userProfile?.featureRestrictionNotice(RestrictableFeature.GIFTING, nowClockMs)?.let { notice ->
                    scope.launch { snackbarHostState.showTopMessage(notice) }
                    return@MinutePackGiftController
                }
            }
            giftMinutePackTarget = target
            giftMinutePackInitialPack = MinutePackType.PTT_100
            showGiftMinutePackDialog = true
        }
    }

    val profileViewRecorder = remember(mainViewModel) {
        ProfileViewRecorder { targetUid ->
            mainViewModel.recordProfileViewIfNeeded(targetUid)
        }
    }

    val contentViewRecorder = remember(mainViewModel) {
        object : ContentViewRecorder {
            override fun recordPostView(postId: String) {
                mainViewModel.recordPostViewIfNeeded(postId)
            }
            override fun recordReelView(reelId: String) {
                mainViewModel.recordReelViewIfNeeded(reelId)
            }
        }
    }

    val liveDisplayNamesByUserId = remember(
        directoryEntries,
        realUserProfile,
        userProfile,
        allUsers,
        realStaffCapabilities.tier
    ) {
        com.example.data.LiveDisplayNameRegistry.updateFromDirectory(
            directoryEntries = directoryEntries,
            currentUserProfile = realUserProfile ?: userProfile,
            allUsers = allUsers,
            currentUserRealTier = realStaffCapabilities.tier
        )
        com.example.data.LiveDisplayNameRegistry.namesFlow.value
    }
    val disguisedAdminUserIds by com.example.data.LiveDisplayNameRegistry.disguisedAdminIdsFlow.collectAsStateWithLifecycle()
    val effectiveStaffTiersByUserId by com.example.data.LiveDisplayNameRegistry.effectiveTiersFlow.collectAsStateWithLifecycle()

    LaunchedEffect(proUserIds, vipBadgeUserIds, customNameColorsByUserId) {
        com.example.data.LiveDisplayNameRegistry.updateVisualIdentity(
            proUserIds = proUserIds,
            vipBadgeUserIds = vipBadgeUserIds,
            customNameColors = customNameColorsByUserId
        )
    }

    CompositionLocalProvider(
        LocalProUserIds provides proUserIds,
        LocalBusinessUserIds provides businessUserIds,
        LocalViewerIsStaff provides staffCapabilities.isStaff,
        LocalOpenReportedUserIds provides openReportedUserIds,
        LocalOpenSafetyReportsByUserId provides openSafetyReportsByUserId,
        com.example.ui.components.LocalLiveDisplayNamesByUserId provides liveDisplayNamesByUserId,
        com.example.ui.components.LocalDisguisedAdminUserIds provides disguisedAdminUserIds,
        com.example.ui.components.LocalEffectiveStaffTiersByUserId provides effectiveStaffTiersByUserId,
        LocalSpotlightFrameByUserId provides activeSpotlightFramesByUserId,
        LocalCustomNameColors provides customNameColorsByUserId,
        LocalVipBadgeUserIds provides vipBadgeUserIds,
        LocalMinutePackGiftController provides minutePackGiftController,
        LocalMiniUserPostsController provides miniUserPostsController,
        LocalMiniUserPhotosController provides miniUserPhotosController,
        LocalProfileViewRecorder provides profileViewRecorder,
        LocalContentViewRecorder provides contentViewRecorder,
        LocalStaffUserQuickActions provides staffUserQuickController,
        LocalGlobalChatNotice provides GlobalChatNoticeState(
            notice = globalChatNotice,
            dismissedPublishedAtMillis = dismissedGlobalNoticeAtMillis,
            viewerCanClear = staffCapabilities.isAdmin,
            onDismissLocally = { dismissedGlobalNoticeAtMillis = it },
            onClearGlobally = { mainViewModel.clearGlobalChatNotice() }
        )
    ) {
        VoxStageTheme(
            darkTheme = effectiveDarkTheme,
            themeOption = activeAppTheme,
            appLayoutOption = activeAppLayout,
            forceDarkStatusBarBackground = false
        ) {
            pttSpamAlertDialogEvent?.let { spamEvent ->
                AlertDialog(
                    onDismissRequest = { pttSpamAlertDialogEvent = null },
                    icon = {
                        Icon(
                            imageVector = if (spamEvent.isSuspended) Icons.Rounded.MicOff else Icons.Rounded.Warning,
                            contentDescription = spamEvent.title,
                            tint = if (spamEvent.isSuspended) LiveCoral else ModAmber
                        )
                    },
                    title = {
                        Text(
                            text = spamEvent.title,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    text = {
                        Text(
                            text = spamEvent.message,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { pttSpamAlertDialogEvent = null },
                            modifier = Modifier.testTag("ptt_spam_alert_ok_button")
                        ) {
                            Text("Understood")
                        }
                    }
                )
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideViewport = maxWidth >= 600.dp
                val useSideRail = showTopNav && (isWideViewport || activeAppLayout == AppLayoutOption.SIDE_RAIL)
                val useRightSideRail = showTopNav && !isWideViewport && activeAppLayout == AppLayoutOption.RIGHT_RAIL
                val useTopTabs = showTopNav && !isWideViewport && activeAppLayout == AppLayoutOption.TOP_SWITCHER
                val useBottomNav = showTopNav && !useSideRail && !useRightSideRail && !useTopTabs
                val activeNavDestinations = when {
                    isSubAccount -> subAccountTopDestinations
                    isBusinessAccount -> businessOwnerTopDestinations
                    else -> {
                        val filtered = topDestinations.filter { dest ->
                            val tabKey = when (dest.route) {
                                ROUTE_CHATS -> AppConfig.TAB_CHATS
                                ROUTE_DISCOVER_USERS -> AppConfig.TAB_DISCOVER
                                ROUTE_REELS -> AppConfig.TAB_REELS
                                ROUTE_DISCOVER -> AppConfig.TAB_ROOMS
                                ROUTE_PROFILE -> AppConfig.TAB_PROFILE
                                else -> ""
                            }
                            tabKey.isEmpty() || !appConfig.isTabHidden(tabKey)
                        }
                        filtered.ifEmpty { listOf(topDestinations.first()) }
                    }
                }
                val visibleStandardTopDestinations = activeNavDestinations
                val showCreateReelNavButton = !isSubAccount && !isBusinessAccount
                val createReelInsertIndex = activeNavDestinations.size / 2

                // If the user is currently viewing a tab that Admin hid, redirect to the first visible tab.
                LaunchedEffect(currentRoute, visibleStandardTopDestinations, isSubAccount, isBusinessAccount) {
                    if (!isSubAccount && !isBusinessAccount) {
                        val isStandardTabRoute = topDestinations.any { it.route == currentRoute }
                        val isStillVisible = visibleStandardTopDestinations.any { it.route == currentRoute }
                        if (isStandardTabRoute && !isStillVisible) {
                            navigateToTopTab(visibleStandardTopDestinations.first().route)
                        }
                    }
                }

                fun navBadgeCountFor(dest: TopDestination): Int = when (dest.route) {
                    ROUTE_CHATS -> unreadChatsCount
                    ROUTE_WORK_HUB -> unackWorkOrdersCount
                    ROUTE_DISCOVER_USERS -> incomingRequestsCount
                    ROUTE_FRIENDS -> if (isBusinessAccount) incomingRequestsCount else 0
                    else -> 0
                }

                fun isNavDestSelected(dest: TopDestination): Boolean = currentRoute == dest.route ||
                    (!isSubAccount && !isBusinessAccount && dest.route == ROUTE_DISCOVER_USERS && currentRoute == ROUTE_FRIENDS)

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        if (useTopTabs) {
                            val voxNav = VoxTheme.colors
                            Surface(
                                color = voxNav.navBarSurface.copy(alpha = 0.96f),
                                tonalElevation = 2.dp,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("top_switcher_nav_bar"),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = voxNav.navBarBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    activeNavDestinations.forEachIndexed { index, dest ->
                                        if (showCreateReelNavButton && index == createReelInsertIndex) {
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CenterCreateReelNavButton(
                                                    onClick = { openGlobalCreateHub(QuickCreateMode.REEL) },
                                                    compact = true
                                                )
                                            }
                                        }
                                        val selected = isNavDestSelected(dest)
                                        val badgeCount = navBadgeCountFor(dest)
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { navigateToTopTab(dest.route) }
                                                .testTag(dest.testTag)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 2.dp, vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                            ) {
                                                val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                                                if (badgeCount > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(
                                                                containerColor = LiveCoral,
                                                                contentColor = Color.White
                                                            ) {
                                                                Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                            contentDescription = dest.label,
                                                            tint = itemTint,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.label,
                                                        tint = itemTint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Text(
                                                    text = dest.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.5.sp,
                                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                        letterSpacing = (-0.1).sp
                                                    ),
                                                    color = itemTint,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (useBottomNav) {
                            val voxNav = VoxTheme.colors
                            when (activeAppLayout) {
                                AppLayoutOption.FLOATING_PILL -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                            .testTag("floating_pill_nav_bar"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = voxNav.navBarSurface,
                                            tonalElevation = 2.dp,
                                            shadowElevation = 10.dp,
                                            border = BorderStroke(1.dp, voxNav.navBarBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                activeNavDestinations.forEachIndexed { index, dest ->
                                                    if (showCreateReelNavButton && index == createReelInsertIndex) {
                                                        Box(
                                                            modifier = Modifier.weight(1f),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CenterCreateReelNavButton(
                                                                onClick = { openGlobalCreateHub(QuickCreateMode.REEL) }
                                                            )
                                                        }
                                                    }
                                                    val selected = isNavDestSelected(dest)
                                                    val badgeCount = navBadgeCountFor(dest)
                                                    val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else Color.Transparent,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .clickable { navigateToTopTab(dest.route) }
                                                            .testTag(dest.testTag)
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            if (badgeCount > 0) {
                                                                BadgedBox(
                                                                    badge = {
                                                                        Badge(
                                                                            containerColor = LiveCoral,
                                                                            contentColor = Color.White
                                                                        ) {
                                                                            Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                                        }
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                        contentDescription = dest.label,
                                                                        tint = itemTint,
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                }
                                                            } else {
                                                                Icon(
                                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                    contentDescription = dest.label,
                                                                    tint = itemTint,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                            Text(
                                                                text = dest.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 10.sp,
                                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                                    letterSpacing = (-0.1).sp
                                                                ),
                                                                color = itemTint,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                AppLayoutOption.COMPACT_ZEN -> {
                                    Surface(
                                        color = voxNav.navBarSurface,
                                        tonalElevation = 1.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("compact_zen_nav_bar")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .navigationBarsPadding()
                                        ) {
                                            androidx.compose.material3.HorizontalDivider(
                                                color = voxNav.navBarBorder,
                                                thickness = 0.8.dp
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 56.dp)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                activeNavDestinations.forEachIndexed { index, dest ->
                                                    if (showCreateReelNavButton && index == createReelInsertIndex) {
                                                        Box(
                                                            modifier = Modifier.weight(1f),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CenterCreateReelNavButton(
                                                                onClick = { openGlobalCreateHub(QuickCreateMode.REEL) }
                                                            )
                                                        }
                                                    }
                                                    val selected = isNavDestSelected(dest)
                                                    val badgeCount = navBadgeCountFor(dest)
                                                    val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(
                                                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                                                else Color.Transparent
                                                            )
                                                            .clickable { navigateToTopTab(dest.route) }
                                                            .testTag(dest.testTag),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            if (badgeCount > 0) {
                                                                BadgedBox(
                                                                    badge = {
                                                                        Badge(
                                                                            containerColor = LiveCoral,
                                                                            contentColor = Color.White
                                                                        ) {
                                                                            Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                                        }
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                        contentDescription = dest.label,
                                                                        tint = itemTint,
                                                                        modifier = Modifier.size(22.dp)
                                                                    )
                                                                }
                                                            } else {
                                                                Icon(
                                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                    contentDescription = dest.label,
                                                                    tint = itemTint,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(
                                                                        if (selected) voxNav.navIndicatorDot
                                                                        else Color.Transparent
                                                                    )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                AppLayoutOption.GLASS_CAPSULE -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                            .testTag("glass_capsule_nav_bar"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = voxNav.navBarSurface.copy(alpha = 0.92f),
                                            tonalElevation = 4.dp,
                                            shadowElevation = 14.dp,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                        voxNav.navBarBorder
                                                    )
                                                )
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                activeNavDestinations.forEachIndexed { index, dest ->
                                                    if (showCreateReelNavButton && index == createReelInsertIndex) {
                                                        Box(
                                                            modifier = Modifier.weight(0.9f),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CenterCreateReelNavButton(
                                                                onClick = { openGlobalCreateHub(QuickCreateMode.REEL) },
                                                                compact = true
                                                            )
                                                        }
                                                    }
                                                    val selected = isNavDestSelected(dest)
                                                    val badgeCount = navBadgeCountFor(dest)
                                                    val selectedWeight = if (activeNavDestinations.size >= 5) 1.85f else 1.65f
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(if (selected) selectedWeight else 0.78f)
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .then(
                                                                if (selected) Modifier.background(voxNav.activePillBrush)
                                                                else Modifier
                                                            )
                                                            .clickable { navigateToTopTab(dest.route) }
                                                            .testTag(dest.testTag),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            val iconTint = if (selected) voxNav.activePillContent else voxNav.navUnselectedContent
                                                            if (badgeCount > 0) {
                                                                BadgedBox(
                                                                    badge = {
                                                                        Badge(
                                                                            containerColor = LiveCoral,
                                                                            contentColor = Color.White
                                                                        ) {
                                                                            Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                                        }
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                        contentDescription = dest.label,
                                                                        tint = iconTint,
                                                                        modifier = Modifier.size(19.dp)
                                                                    )
                                                                }
                                                            } else {
                                                                Icon(
                                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                    contentDescription = dest.label,
                                                                    tint = iconTint,
                                                                    modifier = Modifier.size(19.dp)
                                                                )
                                                            }
                                                            if (selected) {
                                                                Text(
                                                                    text = dest.label,
                                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                                        fontSize = 10.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        letterSpacing = (-0.1).sp
                                                                    ),
                                                                    color = voxNav.activePillContent,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                AppLayoutOption.EXECUTIVE_BAR -> {
                                    Surface(
                                        color = voxNav.navBarSurface,
                                        tonalElevation = 2.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("executive_bar_nav_bar")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .navigationBarsPadding()
                                        ) {
                                            androidx.compose.material3.HorizontalDivider(
                                                color = voxNav.navBarBorder,
                                                thickness = 0.8.dp
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 58.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                activeNavDestinations.forEachIndexed { index, dest ->
                                                    if (showCreateReelNavButton && index == createReelInsertIndex) {
                                                        Box(
                                                            modifier = Modifier.weight(1f),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CenterCreateReelNavButton(
                                                                onClick = { openGlobalCreateHub(QuickCreateMode.REEL) }
                                                            )
                                                        }
                                                    }
                                                    val selected = isNavDestSelected(dest)
                                                    val badgeCount = navBadgeCountFor(dest)
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                                                            .background(
                                                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                                                else Color.Transparent
                                                            )
                                                            .clickable { navigateToTopTab(dest.route) }
                                                            .testTag(dest.testTag),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(0.55f)
                                                                .height(2.5.dp)
                                                                .background(
                                                                    if (selected) voxNav.navIndicatorDot
                                                                    else Color.Transparent
                                                                )
                                                        )
                                                        Column(
                                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            val tint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                                                            if (badgeCount > 0) {
                                                                BadgedBox(
                                                                    badge = {
                                                                        Badge(
                                                                            containerColor = LiveCoral,
                                                                            contentColor = Color.White
                                                                        ) {
                                                                            Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                                        }
                                                                    }
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                        contentDescription = dest.label,
                                                                        tint = tint,
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                }
                                                            } else {
                                                                Icon(
                                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                    contentDescription = dest.label,
                                                                    tint = tint,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                            Text(
                                                                text = dest.label.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.sp,
                                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                                    letterSpacing = 0.2.sp
                                                                ),
                                                                color = tint,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    Surface(
                                        color = voxNav.navBarSurface,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .navigationBarsPadding()
                                        ) {
                                            androidx.compose.material3.HorizontalDivider(
                                                color = voxNav.navBarBorder,
                                                thickness = 0.9.dp
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 66.dp)
                                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                activeNavDestinations.forEachIndexed { index, dest ->
                                                    if (showCreateReelNavButton && index == createReelInsertIndex) {
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 52.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CenterCreateReelNavButton(
                                                                onClick = { openGlobalCreateHub(QuickCreateMode.REEL) }
                                                            )
                                                        }
                                                    }
                                                    val selected = isNavDestSelected(dest)
                                                    val badgeCount = navBadgeCountFor(dest)
                                                    val itemTint = if (selected) voxNav.navSelectedContent else voxNav.navUnselectedContent
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .clickable { navigateToTopTab(dest.route) }
                                                            .padding(vertical = 4.dp, horizontal = 2.dp)
                                                            .testTag(dest.testTag),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                                    ) {
                                                        if (badgeCount > 0) {
                                                            BadgedBox(
                                                                badge = {
                                                                    Badge(
                                                                        containerColor = LiveCoral,
                                                                        contentColor = Color.White
                                                                    ) {
                                                                        Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                                    }
                                                                }
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                    contentDescription = dest.label,
                                                                    tint = itemTint,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                        } else {
                                                            Icon(
                                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                                contentDescription = dest.label,
                                                                tint = itemTint,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = dest.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.5.sp,
                                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                                letterSpacing = (-0.1).sp
                                                            ),
                                                            color = itemTint,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (selected) voxNav.navIndicatorDot
                                                                    else Color.Transparent
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = if (showTopNav || currentRoute == ROUTE_SAFETY) {
                                    innerPadding.calculateTopPadding()
                                } else {
                                    0.dp
                                },
                                bottom = if (showTopNav) innerPadding.calculateBottomPadding() else 0.dp
                            )
                    ) {
                        if (useSideRail) {
                            if (isWideViewport) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.testTag("side_rail_nav_bar")
                                ) {
                                    activeNavDestinations.forEachIndexed { index, dest ->
                                        if (showCreateReelNavButton && index == createReelInsertIndex) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CenterCreateReelNavButton(
                                                    onClick = { openGlobalCreateHub(QuickCreateMode.REEL) }
                                                )
                                            }
                                        }
                                        val selected = isNavDestSelected(dest)
                                        val badgeCount = navBadgeCountFor(dest)
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTopTab(dest.route) },
                                            icon = {
                                                if (badgeCount > 0) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(
                                                                containerColor = LiveCoral,
                                                                contentColor = Color.White
                                                            ) {
                                                                Text(if (badgeCount > 9) "9+" else "$badgeCount")
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                            contentDescription = dest.label
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                        contentDescription = dest.label
                                                    )
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            } else {
                                CompactPhoneSideRail(
                                    destinations = activeNavDestinations,
                                    isSelected = ::isNavDestSelected,
                                    badgeCountFor = ::navBadgeCountFor,
                                    onSelect = { navigateToTopTab(it.route) },
                                    dividerOnEnd = true,
                                    onCreateReel = if (showCreateReelNavButton) {
                                        { openGlobalCreateHub(QuickCreateMode.REEL) }
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.testTag("side_rail_nav_bar")
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_CHATS,
                                enterTransition = {
                                    androidx.compose.animation.fadeIn(animationSpec = tween(180))
                                },
                                exitTransition = {
                                    androidx.compose.animation.fadeOut(animationSpec = tween(140))
                                },
                                popEnterTransition = {
                                    androidx.compose.animation.fadeIn(animationSpec = tween(180))
                                },
                                popExitTransition = {
                                    androidx.compose.animation.fadeOut(animationSpec = tween(140))
                                }
                            ) {
                                composable(ROUTE_CHATS) {
                                    ChatsHomeScreen(
                                        currentUserId = currentUserId,
                                        userProfile = userProfile,
                                        staffCapabilities = staffCapabilities,
                                        directThreadsState = directThreadsState,
                                        friendships = friendships,
                                        directoryEntries = visibleDirectoryEntries,
                                        liveRoomsCount = liveRoomsCount,
                                        isPublishingPost = isPublishingPost,
                                        viewerIsAdultVerified = viewerIsAdultVerified,
                                        onOpenThread = { threadId ->
                                            navigateForward("dm/$threadId")
                                        },
                                        onStartChatWithUser = { otherUid, otherName, otherColor, otherTier ->
                                            mainViewModel.startPrivateChat(
                                                otherUserId = otherUid,
                                                otherName = otherName,
                                                otherColorHex = otherColor,
                                                otherTier = otherTier,
                                                onThreadReady = { threadId ->
                                                    navigateForward("dm/$threadId")
                                                }
                                            )
                                        },
                                        onCreateQuickPost = mainViewModel::createProfilePost,
                                        onRequestAgeVerification = { showAgeVerificationDialog = true },
                                        onOpenBuyPoints = ::openProfileBuyPoints,
                                        onOpenUserProfile = ::openUserProfile,
                                        onOpenFriendsTab = { navigateToTopTab(ROUTE_FRIENDS) },
                                        onSendFriendRequest = mainViewModel::sendFriendRequest,
                                        onSendFriendRequestByHandle = { handle ->
                                            mainViewModel.sendFriendRequestByHandle(handle)
                                        },
                                        onAcceptFriendRequest = ::handleAcceptFriendRequest,
                                        onDeclineOrRemoveFriendship = mainViewModel::removeOrDeclineFriendship,
                                        onOpenRoomsTab = { navigateToTopTab(ROUTE_DISCOVER) },
                                        onOpenProfileTab = { navigateToTopTab(ROUTE_PROFILE) },
                                        safetyBadgeCount = safetyBadgeCount,
                                        onOpenSafety = ::openSafetyCenter,
                                        canManageCompany = canManageCompany,
                                        isCompanySupervisor = isCompanySupervisor,
                                        pendingWorkOrdersCount = unackWorkOrdersCount,
                                        onOpenCompanyConsole = {
                                            navigateForward(ROUTE_COMPANY_TEAM)
                                        },
                                        onOpenWorkHub = { navigateToTopTab(ROUTE_WORK_HUB) },
                                        onToggleDnd = handleToggleDoNotDisturb,
                                        onAddUserToThread = { thread, candidate ->
                                            mainViewModel.addUserToPrivateChat(thread, candidate) { newTid ->
                                                navigateForward("dm/$newTid")
                                            }
                                        },
                                        onRemoveUserFromThread = { thread, targetUid, targetName ->
                                            mainViewModel.removeUserFromDirectThread(context, thread, targetUid, targetName)
                                        },
                                        onRemoveDirectThread = { thread ->
                                            mainViewModel.removeDirectThread(context, thread)
                                        },
                                        onConnectPttForThread = { thread ->
                                            mainViewModel.connectPttForDirectThread(context, thread)
                                        },
                                         onDisconnectPttForThread = { thread ->
                                             mainViewModel.disconnectPttForDirectThread(context, thread)
                                         },
                                         onStartVoiceCallForThread = { thread ->
                                             val voiceNotice = if (!realStaffCapabilities.isAdmin) {
                                                 userProfile?.featureRestrictionNotice(
                                                     RestrictableFeature.VOICE_CALLS,
                                                     nowClockMs
                                                 )
                                             } else {
                                                 null
                                             }
                                             if (voiceNotice != null) {
                                                 scope.launch { snackbarHostState.showTopMessage(voiceNotice) }
                                             } else {
                                                 LivePttSessionManager.clearVolumeDownVttTarget()
                                                 PendingDmVoiceCallStore.request(thread.id)
                                                 navigateForward("dm/${thread.id}")
                                             }
                                         },
                                         onEndVoiceCall = { thread ->
                                             mainViewModel.endVoiceCallSignal(thread)
                                         },
                                         openSafetyReports = if (staffCapabilities.isStaff) {
                                             (safetyReportsState as? UiState.Success)?.data.orEmpty()
                                                 .filter { it.statusEnum() == ReportStatus.OPEN && it.targetUserId.isNotBlank() }
                                         } else {
                                             emptyList()
                                         },
                                         pendingBanRequestUserIds = remember(suspensionRequests) {
                                             suspensionRequests
                                                 .filter { it.statusEnum() == SuspensionRequestStatus.PENDING && it.isBanRequest() }
                                                 .map { it.targetUserId }
                                                 .toSet()
                                         },
                                         suspendedUserIds = remember(allUsers, allModerationFiles, nowClockMs) {
                                             buildSet {
                                                 allUsers.forEach { u ->
                                                     if (u.currentlySuspended(nowClockMs) || u.globallyBanned) add(u.userId)
                                                 }
                                                 allModerationFiles.forEach { f ->
                                                     if (f.isCurrentlySuspended(nowClockMs)) add(f.userId)
                                                 }
                                             }
                                         },
                                         onObserveUserFileNotes = mainViewModel::observeUserFileNotes,
                                         onDeleteUserFileNote = mainViewModel::deleteUserFileNote,
                                         onSendDirectAlert = { targetUid, targetName, title, message, severity ->
                                             mainViewModel.sendDirectAlert(targetUid, targetName, title, message, severity)
                                         },
                                         onAskForAdminForReport = { targetUid, targetName, openCount, firstReportId, reason ->
                                             mainViewModel.requestAdminForReport(targetUid, targetName, openCount, firstReportId, reason)
                                         },
                                         onAddStaffNote = { targetUid, targetName, noteText, reportId ->
                                             mainViewModel.addStaffNoteToUserFile(targetUid, targetName, noteText, reportId)
                                         },
                                         onCloseReportsForUser = { reportIds, status, resolutionNote ->
                                             mainViewModel.resolveReportsForUser(reportIds, status, resolutionNote)
                                         },
                                         onMuteUserFromReport = { targetUid, targetName, minutes, reason, reportIds ->
                                             mainViewModel.staffMuteUserFromReport(targetUid, targetName, minutes, reason, reportIds)
                                         },
                                         onBanOrRequestBanFromReport = { targetUid, targetName, reason, reportIds ->
                                             mainViewModel.requestBanOrAdminBanFromReport(targetUid, targetName, reason, reportIds)
                                         },
                                         onSuspendUserFromReport = { targetUid, targetName, minutes, reason, reportIds ->
                                             mainViewModel.suspendUserFromReport(targetUid, targetName, minutes, reason, reportIds)
                                         },
                                         onLoadUserProfileForRestrictions = mainViewModel::fetchUserProfileOnce,
                                          supportTickets = supportTickets,
                                          onCreateSupportTicket = mainViewModel::createSupportTicket,
                                          onRespondToSupportTicket = mainViewModel::respondToSupportTicket,
                                          onEditSupportTicket = mainViewModel::editSupportTicket,
                                          onDeleteSupportTicket = mainViewModel::deleteSupportTicket,
                                          onCloseSupportTicket = mainViewModel::closeMySupportTicket,
                                          activeStories = activeStories,
                                          onCreateStory = mainViewModel::createStory,
                                          onReactToStory = mainViewModel::togglePostReaction,
                                          onLikeStory = mainViewModel::toggleLikePost,
                                          onObserveStoryComments = mainViewModel::observePostComments,
                                          onAddStoryComment = mainViewModel::addPostComment,
                                          onEditStoryComment = mainViewModel::editPostComment,
                                          onDeleteStoryComment = mainViewModel::deletePostComment,
                                          onEditStory = { story, encodedText ->
                                              mainViewModel.updateProfilePost(story, encodedText)
                                          },
                                          onDeleteStory = mainViewModel::deleteProfilePost,
                                          onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
                                          onQuickReplyToThread = { thread, replyText ->
                                              mainViewModel.sendQuickReplyToThread(thread, replyText)
                                          },
                                          onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
                                              mainViewModel.sendQuickStoryReplyToAuthor(
                                                  authorUserId = authorId,
                                                  authorName = authorName,
                                                  authorColorHex = authorColor,
                                                  authorTier = authorTier,
                                                  storyCaptionSnippet = snippet,
                                                  replyText = replyText,
                                                  onResult = cb
                                              )
                                          },
                                         onRestrictPrivilegesFromReport = { targetUid, targetName, disabledFeatures, featureSuspensions, reason, reportIds ->
                                             mainViewModel.updateUserFeatureRestrictions(
                                                 targetUserId = targetUid,
                                                 targetName = targetName,
                                                 disabledFeatures = disabledFeatures,
                                                 featureSuspensions = featureSuspensions,
                                                 reason = reason,
                                                 onSaved = {
                                                     if (reportIds.isNotEmpty()) {
                                                         mainViewModel.resolveReportsForUser(
                                                             reportIds = reportIds,
                                                             status = ReportStatus.RESOLVED,
                                                             resolutionNote = "Privileges restricted by staff: ${reason.ifBlank { "Restricted features" }}"
                                                         )
                                                     }
                                                 }
                                             )
                                         },
                                         onReplyStoryComment = { post, text, replyTo, onSent ->
                                             mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
                                         },
                                         onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
                                         onReportContent = mainViewModel::reportProfileContent,
                                         onOpenPostActivityNotification = { event ->
                                             val postId = event.postId.trim()
                                             val targetThreadId = event.targetThreadId.trim()
                                             val targetRoomId = event.targetRoomId.trim()
                                             if (targetThreadId.isNotBlank()) {
                                                 navigateForward("dm/$targetThreadId")
                                             } else if (targetRoomId.isNotBlank()) {
                                                 navigateForward("room/$targetRoomId", replaceRoom = true)
                                             } else if ((event.id.startsWith("reel_like_") || event.id.startsWith("reel_comment_")) && postId.isNotBlank()) {
                                                 pendingOpenReelId = postId
                                                 navigateToTopTab(ROUTE_REELS)
                                             } else if ((event.isFollower || event.id.startsWith("new_follower_")) && event.actorId.isNotBlank()) {
                                                 navigateForward("user/${event.actorId}")
                                             } else if (postId.isBlank()) {
                                                 if (event.id.startsWith("owner_prot_") || event.id.startsWith("admin_esc_")) {
                                                     openSafetyCenter()
                                                 } else if (event.id.startsWith("friend_add_")) {
                                                     navigateToTopTab(ROUTE_DISCOVER)
                                                 } else {
                                                     navigateToTopTab(ROUTE_PROFILE)
                                                 }
                                             } else {
                                                 scope.launch {
                                                     val resolved = mainViewModel.fetchProfilePostById(postId)
                                                     if (resolved == null) {
                                                         val targetNoun = when {
                                                             event.isStory -> "story"
                                                             event.isPicture -> "picture"
                                                             else -> "post"
                                                         }
                                                         snackbarHostState.showTopMessage("That $targetNoun is no longer available.")
                                                     } else {
                                                         val openComments = event.isComment || event.id.startsWith("post_comment_")
                                                         if (event.isStory || resolved.isStory()) {
                                                             notifViewerPost = null
                                                             notifViewerOpenComments = false
                                                             notifViewerStoryOpenComments = openComments
                                                             notifViewerStory = resolved
                                                         } else {
                                                             notifViewerStory = null
                                                             notifViewerStoryOpenComments = false
                                                             notifViewerOpenComments = openComments
                                                             notifViewerPost = resolved
                                                         }
                                                     }
                                                 }
                                             }
                                         },
                                         followingUserIds = remember(myFollowing) {
                                             myFollowing.map { it.followingId }.toSet()
                                         },
                                         onFollowBackUser = { targetUid, targetName ->
                                             mainViewModel.followUser(targetUid, targetName)
                                         },
                                         onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
                                         onOpenPost = { post ->
                                             notifViewerStory = null
                                             notifViewerStoryOpenComments = false
                                             notifViewerOpenComments = false
                                             notifViewerPost = post
                                         },
                                         canNavigateBackTab = topTabHistory.isNotEmpty(),
                                         onNavigateBackTab = { stepBackTopTab() },
                                         suppressAutoWelcomeGuide = showNewUserPermissionsSetup
                                     )
                                 }

                                composable(ROUTE_WORK_HUB) {
                                    val effectiveProfile = userProfile ?: UserProfile(
                                        userId = currentUserId,
                                        displayName = initialDisplayName.ifBlank { "Employee" }
                                    )
                                    EmployeeWorkHubScreen(
                                        userProfile = effectiveProfile,
                                        companyThread = companyThread,
                                        incomingWorkOrders = incomingWorkOrders,
                                        myRequests = myEmployeeRequests,
                                        onToggleDnd = handleToggleDoNotDisturb,
                                        onOpenCompanyDm = {
                                            val tid = effectiveProfile.companyThreadId
                                            if (tid.isNotBlank()) {
                                                navigateForward("dm/$tid")
                                            }
                                        },
                                        onUpdateWorkOrderStatus = mainViewModel::updateWorkOrderStatus,
                                        onSubmitRequest = { ownerId, threadId, supervisors, category, subject, details, urgent ->
                                            mainViewModel.submitEmployeeRequest(
                                                companyOwnerId = ownerId,
                                                companyThreadId = threadId,
                                                supervisorUids = supervisors,
                                                category = category,
                                                subject = subject,
                                                details = details,
                                                urgent = urgent
                                            )
                                        },
                                        canNavigateBackTab = topTabHistory.isNotEmpty() || (currentRoute != null && currentRoute != ROUTE_CHATS),
                                        onNavigateBackTab = { stepBackTopTab() }
                                    )
                                }

                                composable(ROUTE_COMPANY_TEAM) {
                                    CompanyTeamConsoleScreen(
                                        currentUserId = currentUserId,
                                        userProfile = userProfile,
                                        staffTier = staffCapabilities.tier,
                                        canCreateSubAccounts = canManageCompany,
                                        companyThread = companyThread,
                                        companyCode = myCompanyCodes.firstOrNull(),
                                        subAccounts = companySubAccounts,
                                        companySubAccountDms = companySubAccountDms,
                                        teamWorkOrders = teamWorkOrders,
                                        teamEmployeeRequests = teamEmployeeRequests,
                                        directoryEntries = directoryEntries,
                                        onBack = { stepBackOneScreen() },
                                        onOpenCompanyDm = { companyName ->
                                            val existingId = companyThread?.id
                                            if (!existingId.isNullOrBlank()) {
                                                navigateForward(dmRoute(existingId, false))
                                            } else {
                                                mainViewModel.openOrCreateCompanyGroupDm(companyName) { threadId ->
                                                    navigateForward(dmRoute(threadId, false))
                                                }
                                            }
                                        },
                                        onOpenSubAccountDm = { threadId, invisible ->
                                            navigateForward(dmRoute(threadId, invisible))
                                        },
                                        onSaveCompanyCodeAndPin = { companyName, code, pin ->
                                            mainViewModel.saveCompanyCodeAndPin(
                                                companyName = companyName,
                                                companyCodeInput = code,
                                                pinInput = pin,
                                                ownerEmail = initialEmail
                                            )
                                        },
                                        onUpgradeToBusinessPlay = {
                                            if (requireAge13ForPurchase()) {
                                                val hostActivity = context as? Activity
                                                if (hostActivity != null) {
                                                    playBillingManager.launchSubscription(hostActivity, ProTier.BUSINESS)
                                                } else {
                                                    scope.launch {
                                                        snackbarHostState.showTopMessage("Unable to open Google Play checkout right now.")
                                                    }
                                                }
                                            }
                                        },
                                        onCreateSubAccount = mainViewModel::createCompanySubAccount,
                                        onRevokeSubAccount = mainViewModel::revokeCompanySubAccount,
                                        onBanSubAccount = mainViewModel::banCompanySubAccount,
                                        onSuspendSubAccount = mainViewModel::suspendCompanySubAccount,
                                        onBuzzSubAccountPhone = mainViewModel::buzzCompanySubAccountPhone,
                                        onUpdateSubAccountCapabilities = mainViewModel::updateCompanySubAccountCapabilities,
                                        observeSubAccountFileNotes = mainViewModel::observeSubAccountFileNotes,
                                        onAddSubAccountFileNote = { sub, cat, note ->
                                            mainViewModel.addSubAccountFileNote(sub, cat, note)
                                        },
                                        onDeleteSubAccountFileNote = mainViewModel::deleteSubAccountFileNote,
                                        onSetSupervisor = mainViewModel::setCompanySubAccountSupervisor,
                                        onSendWorkOrder = { ownerId, threadId, supervisors, targetUid, targetName, orderType, priority, title, body ->
                                            mainViewModel.sendWorkOrder(
                                                companyOwnerId = ownerId,
                                                companyThreadId = threadId,
                                                supervisorUids = supervisors,
                                                targetUserId = targetUid,
                                                targetName = targetName,
                                                orderType = orderType,
                                                priority = priority,
                                                title = title,
                                                body = body
                                            )
                                        },
                                        onReviewRequest = { requestId, status, note ->
                                            mainViewModel.reviewEmployeeRequest(requestId, status, note)
                                        }
                                    )
                                }

                                composable(ROUTE_REELS) {
                                    ReelsScreen(
                                        reelsState = reelsState,
                                        currentUserId = currentUserId,
                                        myProfile = userProfile ?: UserProfile(userId = currentUserId),
                                        staffCapabilities = staffCapabilities,
                                        isUploadingReel = isUploadingReel,
                                        initialReelId = pendingOpenReelId,
                                        onConsumedInitialReelId = { pendingOpenReelId = null },
                                        blockedUserIds = userProfile?.blockedUserIds.orEmpty().toSet(),
                                        onOpenCreateReel = { openGlobalCreateHub(QuickCreateMode.REEL) },
                                        onLoadReelChunks = mainViewModel::loadReelChunks,
                                        onToggleLikeReel = mainViewModel::toggleLikeReel,
                                        onToggleSaveReel = mainViewModel::toggleSaveReel,
                                        onUpdateReel = mainViewModel::updateReel,
                                        onBoostReel = { reel, onInsufficient ->
                                            if (requireAge13ForPurchase()) {
                                                mainViewModel.boostReelToTop(reel, onInsufficient)
                                            }
                                        },
                                        onDeleteReel = mainViewModel::deleteReel,
                                        onObserveReelComments = mainViewModel::observeReelComments,
                                        onAddReelComment = mainViewModel::addReelComment,
                                        onDeleteReelComment = mainViewModel::deleteReelComment,
                                        onIncrementReelShareCount = mainViewModel::incrementReelShareCount,
                                        onOpenUserProfile = ::openUserProfile,
                                        onOpenBuyPoints = ::openProfileBuyPoints,
                                        onReportReel = mainViewModel::reportReel,
                                        safetyBadgeCount = safetyBadgeCount,
                                        onOpenSafety = ::openSafetyCenter
                                    )
                                }

                                composable(ROUTE_DISCOVER_USERS) {
                                    val liveUsageQuota by com.example.media.UsageQuotaManager.snapshot.collectAsStateWithLifecycle()
                                    val pttUsedSecondsByUserId = remember(allUsers, userProfile, liveUsageQuota, currentUserId) {
                                        buildMap<String, Long> {
                                            allUsers.forEach { u ->
                                                val pttSec = u.usageQuota["pttMonthSec"] ?: 0L
                                                put(u.userId, pttSec.coerceAtLeast(0L))
                                            }
                                            if (currentUserId.isNotBlank()) {
                                                val selfProfilePtt = userProfile?.usageQuota?.get("pttMonthSec") ?: 0L
                                                val selfLivePtt = if (liveUsageQuota.userId == currentUserId || liveUsageQuota.userId.isBlank()) {
                                                    liveUsageQuota.pttMonthSec
                                                } else 0L
                                                put(currentUserId, maxOf(selfProfilePtt, selfLivePtt).coerceAtLeast(0L))
                                            }
                                        }
                                    }
                                    val joinedAtMillisByUserId = remember(allUsers, userProfile, currentUserId) {
                                        buildMap<String, Long> {
                                            allUsers.forEach { u ->
                                                val joinedMs = u.createdAt?.toDate()?.time ?: 0L
                                                if (joinedMs > 0L) put(u.userId, joinedMs)
                                            }
                                            if (currentUserId.isNotBlank()) {
                                                val selfJoinedMs = userProfile?.createdAt?.toDate()?.time ?: 0L
                                                if (selfJoinedMs > 0L) put(currentUserId, selfJoinedMs)
                                            }
                                        }
                                    }
                                    DiscoverUsersScreen(
                                        data = DiscoverUsersData(
                                            currentUserId = currentUserId,
                                            staffCapabilities = staffCapabilities,
                                            directoryEntries = visibleDirectoryEntries,
                                            friendships = friendships,
                                            recentPostsState = recentPostsState,
                                            myPointsBalance = userProfile?.pointsBalance ?: 0L,
                                            subscribedCreatorIds = subscribedCreatorIds,
                                            viewerIsAdultVerified = viewerIsAdultVerified,
                                            isProcessingWallet = isWalletBusy,
                                            blockedUserIds = userProfile?.blockedUserIds.orEmpty().toSet(),
                                            supportTickets = supportTickets,
                                            myUserProfile = userProfile,
                                            isPublishingPost = isPublishingPost,
                                            followerCountsByUserId = followerCountsByUserId,
                                            pttUsedSecondsByUserId = pttUsedSecondsByUserId,
                                            joinedAtMillisByUserId = joinedAtMillisByUserId,
                                            safetyBadgeCount = safetyBadgeCount,
                                            resetToPostsToken = discoverPostsResetToken,
                                            activeStories = activeStories,
                                            reelsState = reelsState,
                                            canNavigateBackTab = topTabHistory.isNotEmpty() || (currentRoute != null && currentRoute != ROUTE_CHATS)
                                        ),
                                        actions = DiscoverUsersActions(
                                            onRequestAgeVerification = { showAgeVerificationDialog = true },
                                            onOpenUserProfile = ::openUserProfile,
                                            onSendFriendRequest = mainViewModel::sendFriendRequest,
                                            onAcceptFriendRequest = ::handleAcceptFriendRequest,
                                            onRemoveOrDeclineFriendship = mainViewModel::removeOrDeclineFriendship,
                                            onMessageUser = { otherUid, otherName, otherColor, otherTier ->
                                                mainViewModel.startPrivateChat(
                                                    otherUserId = otherUid,
                                                    otherName = otherName,
                                                    otherColorHex = otherColor,
                                                    otherTier = otherTier,
                                                    onThreadReady = { threadId ->
                                                        navigateForward("dm/$threadId")
                                                    }
                                                )
                                            },
                                            onToggleLikePost = mainViewModel::toggleLikePost,
                                            onTogglePostReaction = mainViewModel::togglePostReaction,
                                            onDeletePost = mainViewModel::deleteProfilePost,
                                            onUnlockPost = mainViewModel::unlockProfilePost,
                                            onBoostPost = mainViewModel::boostProfilePost,
                                            onObservePostComments = mainViewModel::observePostComments,
                                            onAddPostComment = mainViewModel::addPostComment,
                                            onEditPostComment = mainViewModel::editPostComment,
                                            onDeletePostComment = mainViewModel::deletePostComment,
                                            onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
                                            onExternalSharePost = mainViewModel::recordExternalPostShare,
                                            onSubscribeCreator = mainViewModel::subscribeToCreator,
                                            onOpenBuyPoints = ::openProfileBuyPoints,
                                            onEditPost = mainViewModel::updateProfilePost,
                                            onReplyPostComment = { post, text, replyTo, onSent ->
                                                mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
                                            },
                                            onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
                                            onReportContent = mainViewModel::reportProfileContent,
                                            onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
                                            onOpenPost = { post ->
                                                notifViewerStory = null
                                                notifViewerStoryOpenComments = false
                                                notifViewerOpenComments = false
                                                notifViewerPost = post
                                            },
                                            onOpenSafety = ::openSafetyCenter,
                                            onNavigateBackTab = { stepBackTopTab() },
                                            media = DiscoverUsersMediaActions(
                                                onCreateSupportTicket = mainViewModel::createSupportTicket,
                                                onRespondToSupportTicket = mainViewModel::respondToSupportTicket,
                                                onEditSupportTicket = mainViewModel::editSupportTicket,
                                                onDeleteSupportTicket = mainViewModel::deleteSupportTicket,
                                                onCloseSupportTicket = mainViewModel::closeMySupportTicket,
                                                onCreateDiscoveryPhotoPost = { text, imageBase64, locked, boostToTop, onInsufficientPoints, onPosted ->
                                                    mainViewModel.createProfilePost(
                                                        text,
                                                        imageBase64,
                                                        locked,
                                                        boostToTop,
                                                        onInsufficientPoints,
                                                        onPosted
                                                    )
                                                },
                                                onCreateStory = mainViewModel::createStory,
                                                onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
                                                onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
                                                    mainViewModel.sendQuickStoryReplyToAuthor(
                                                        authorUserId = authorId,
                                                        authorName = authorName,
                                                        authorColorHex = authorColor,
                                                        authorTier = authorTier,
                                                        storyCaptionSnippet = snippet,
                                                        replyText = replyText,
                                                        onResult = cb
                                                    )
                                                },
                                                onOpenReelInFeed = { reelId ->
                                                    pendingOpenReelId = reelId
                                                    navigateToTopTab(ROUTE_REELS)
                                                },
                                                onToggleLikeReel = mainViewModel::toggleLikeReel,
                                                onToggleSaveReel = mainViewModel::toggleSaveReel,
                                                onBoostReel = { reel, onInsufficient ->
                                                    if (requireAge13ForPurchase()) {
                                                        mainViewModel.boostReelToTop(reel, onInsufficient)
                                                    }
                                                },
                                                onOpenCreateReel = { openGlobalCreateHub(QuickCreateMode.REEL) }
                                            )
                                        )
                                    )
                                }

                                composable(ROUTE_FRIENDS) {
                                    FriendsScreen(
                                        currentUserId = currentUserId,
                                        friendships = friendships,
                                        directoryEntries = visibleDirectoryEntries,
                                        viewerIsStaff = staffCapabilities.isStaff,
                                        viewerIsAdult18Plus = viewerIsAdult18Plus,
                                        onSendFriendRequest = mainViewModel::sendFriendRequest,
                                        onSendFriendRequestByHandle = { handle ->
                                            mainViewModel.sendFriendRequestByHandle(handle)
                                        },
                                        onAcceptFriendRequest = ::handleAcceptFriendRequest,
                                        onRemoveOrDeclineFriendship = mainViewModel::removeOrDeclineFriendship,
                                        onMessageUser = { otherUid, otherName, otherColor, otherTier ->
                                            mainViewModel.startPrivateChat(
                                                otherUserId = otherUid,
                                                otherName = otherName,
                                                otherColorHex = otherColor,
                                                otherTier = otherTier,
                                                onThreadReady = { threadId ->
                                                    navigateForward("dm/$threadId")
                                                }
                                            )
                                        },
                                        onOpenUserProfile = ::openUserProfile,
                                        userProfile = userProfile,
                                        companyThread = companyThread,
                                        onOpenCompanyDm = {
                                            val tid = companyThread?.id
                                            if (!tid.isNullOrBlank()) {
                                                navigateForward(dmRoute(tid, false))
                                            }
                                        },
                                        onStartTeamOneOnOneDm = { otherUid, otherName, otherColor, otherTier ->
                                            mainViewModel.startPrivateChat(
                                                otherUserId = otherUid,
                                                otherName = otherName,
                                                otherColorHex = otherColor,
                                                otherTier = otherTier,
                                                onThreadReady = { threadId ->
                                                    navigateForward("dm/$threadId")
                                                }
                                            )
                                        },
                                        canNavigateBackTab = topTabHistory.isNotEmpty() || (currentRoute != null && currentRoute != ROUTE_CHATS),
                                        onNavigateBackTab = { stepBackTopTab() }
                                    )
                                }

                                composable(ROUTE_DISCOVER) {
                                    val roomSearchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
                                    val selectedRoomCategory by mainViewModel.selectedCategory.collectAsStateWithLifecycle()
                                    val showOnlyMyRooms by mainViewModel.showOnlyMyRooms.collectAsStateWithLifecycle()
                                    val isCreatingRoom by mainViewModel.isCreatingRoom.collectAsStateWithLifecycle()
                                    val myRoomsState by mainViewModel.myRoomsState.collectAsStateWithLifecycle()

                                    LobbyScreen(
                                        publicRoomsState = publicRoomsState,
                                        myRoomsState = myRoomsState,
                                        userProfile = userProfile,
                                        staffCapabilities = staffCapabilities,
                                        searchQuery = roomSearchQuery,
                                        selectedCategory = selectedRoomCategory,
                                        showOnlyMyRooms = showOnlyMyRooms,
                                        isCreatingRoom = isCreatingRoom,
                                        currentUserId = currentUserId,
                                        onSearchChange = mainViewModel::updateSearchQuery,
                                        onCategorySelected = mainViewModel::selectCategory,
                                        onToggleMyRooms = mainViewModel::setShowOnlyMyRooms,
                                        onToggleInvisiblePreference = mainViewModel::toggleInvisiblePreference,
                                        onOpenRoom = { room ->
                                            if (room.id.isNotBlank() && mainViewModel.canEnterRoomOrNotify(room)) {
                                                navigateForward("room/${room.id}")
                                            }
                                        },
                                        onRoomPinVerified = mainViewModel::setVerifiedPinForRoom,
                                        onEditRoom = mainViewModel::editRoomDetails,
                                        onCloseRoom = mainViewModel::closeRoomFromLobby,
                                        onCreateRoom = { title, topic, category, coverKey, visibility, videoEnabled, autoModEnabled, autoModBlockMode, linksBlocked, slowModeSeconds, maxSpeakers, pinLocked, roomPinCode ->
                                            mainViewModel.createRoom(
                                                title = title,
                                                topic = topic,
                                                category = category,
                                                coverKey = coverKey,
                                                visibility = visibility,
                                                videoEnabled = videoEnabled,
                                                autoModEnabled = autoModEnabled,
                                                autoModBlockMode = autoModBlockMode,
                                                linksBlocked = linksBlocked,
                                                slowModeSeconds = slowModeSeconds,
                                                maxSpeakers = maxSpeakers,
                                                pinLocked = pinLocked,
                                                roomPinCode = roomPinCode,
                                                onCreated = { newRoomId ->
                                                    navigateForward("room/$newRoomId")
                                                }
                                            )
                                        },
                                        safetyBadgeCount = safetyBadgeCount,
                                        onOpenSafety = ::openSafetyCenter,
                                        canNavigateBackTab = topTabHistory.isNotEmpty() || (currentRoute != null && currentRoute != ROUTE_CHATS),
                                        onNavigateBackTab = { stepBackTopTab() }
                                    )
                                }

                                composable(ROUTE_PROFILE) {
                                    var isUpdatingPhoto by remember { mutableStateOf(false) }
                                    var isProcessingWallet by remember { mutableStateOf(false) }
                                    val acceptedFriendIds = remember(friendships, currentUserId) {
                                        friendships
                                            .filter { it.isAccepted() }
                                            .mapNotNull { it.otherUserId(currentUserId).takeIf { id -> id.isNotBlank() } }
                                            .toSet()
                                    }
                                    val liveRoomHostIds = remember(publicRoomsState) {
                                        (publicRoomsState as? UiState.Success)?.data
                                            .orEmpty()
                                            .mapNotNull { it.hostId.takeIf { id -> id.isNotBlank() } }
                                            .toSet()
                                    }


                                    ProfileScreen(
                                        currentUserId = currentUserId,
                                        userProfile = userProfile,
                                        userEmail = initialEmail,
                                        staffCapabilities = staffCapabilities,
                                        friendsCount = acceptedFriendIds.size,
                                        followersCount = myFollowers.size,
                                        followingCount = myFollowing.size,
                                        myFollowers = myFollowers,
                                        myFollowing = myFollowing,
                                        acceptedFriendships = friendships.filter { it.isAccepted() },
                                        myPostsState = myPostsState,
                                        mySubscriptions = mySubscriptions,
                                        myTransactions = myTransactions,
                                        allTransactionsForAdmin = allTransactions,
                                        paidDmMembersForMe = emptyList<DmAccessPass>(),
                                        isPublishingPost = isPublishingPost,
                                        isUpdatingPhoto = isUpdatingProfilePhoto || isUpdatingPhoto,
                                        isProcessingWallet = isProcessingWallet || isWalletBusy,
                                        initialTabIndex = profileInitialTab,
                                        onUpdateProfilePhoto = mainViewModel::updateProfilePhoto,
                                        onCreatePost = { text, imageBase64, locked, boostToTop, onInsufficientPoints, onPosted ->
                                            mainViewModel.createProfilePost(
                                                text,
                                                imageBase64,
                                                locked,
                                                boostToTop,
                                                onInsufficientPoints,
                                                onPosted
                                            )
                                        },
                                        onBoostPost = mainViewModel::boostProfilePost,
                                        onObservePostComments = mainViewModel::observePostComments,
                                        onAddPostComment = mainViewModel::addPostComment,
                                        onEditPostComment = mainViewModel::editPostComment,
                                        onDeletePostComment = mainViewModel::deletePostComment,
                                        onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
                                        onExternalSharePost = mainViewModel::recordExternalPostShare,
                                        onOpenUserProfile = ::openUserProfile,
                                        onPeekUserProfile = { uid ->
                                            if (uid.isNotBlank()) globalProfilePeekUserId = uid
                                        },
                                        onToggleLikePost = mainViewModel::toggleLikePost,
                                        onTogglePostReaction = mainViewModel::togglePostReaction,
                                        onEditPost = mainViewModel::updateProfilePost,
                                        onDeletePost = mainViewModel::deleteProfilePost,
                                        onBuyPoints = { pts ->
                                            val hostActivity = context as? Activity
                                            if (hostActivity != null) {
                                                isProcessingWallet = true
                                                playBillingManager.launchPointsPurchase(hostActivity, pts)
                                                isProcessingWallet = false
                                            }
                                        },
                                        onBuyMinutePackPoints = { pack, onInsufficient ->
                                            mainViewModel.purchaseMinutePack(
                                                pack = pack,
                                                onInsufficientPoints = onInsufficient
                                            )
                                        },
                                        onBuyMinutePackPlay = { pack ->
                                            val purchaseNotice = userProfile?.minutePackPurchaseRestrictionNotice(
                                                pack = pack,
                                                isAdmin = realStaffCapabilities.isAdmin,
                                                nowMs = nowClockMs
                                            )
                                            if (purchaseNotice != null) {
                                                scope.launch { snackbarHostState.showTopMessage(purchaseNotice) }
                                            } else {
                                                val hostActivity = context as? Activity
                                                if (hostActivity != null) {
                                                    playBillingManager.launchMinutePackPurchase(hostActivity, pack)
                                                }
                                            }
                                        },
                                        onOpenGiftMinutePack = { pack ->
                                            val giftNotice = if (!realStaffCapabilities.isAdmin) {
                                                userProfile?.featureRestrictionNotice(RestrictableFeature.GIFTING, nowClockMs)
                                            } else {
                                                null
                                            }
                                            if (giftNotice != null) {
                                                scope.launch { snackbarHostState.showTopMessage(giftNotice) }
                                            } else {
                                                giftMinutePackTarget = null
                                                giftMinutePackInitialPack = pack
                                                showGiftMinutePackDialog = true
                                            }
                                        },
                                        onUpgradeToProPlay = {
                                            val hostActivity = context as? Activity
                                            if (hostActivity != null) {
                                                playBillingManager.launchSubscription(hostActivity, ProTier.PRO)
                                            }
                                        },
                                        onUpgradeToVipProPlay = {
                                            val hostActivity = context as? Activity
                                            if (hostActivity != null) {
                                                playBillingManager.launchSubscription(hostActivity, ProTier.VIP_PRO)
                                            }
                                        },
                                        onActivateProWithPoints = {
                                            mainViewModel.activateProMembership(
                                                paidWithPoints = true,
                                                targetTier = ProTier.PRO
                                            )
                                        },
                                        onActivateVipProWithPoints = {
                                            mainViewModel.activateProMembership(
                                                paidWithPoints = true,
                                                targetTier = ProTier.VIP_PRO
                                            )
                                        },
                                        onCancelOwnMembership = { reason, onDone ->
                                            mainViewModel.cancelOwnMembershipAndRefund(
                                                reason = reason,
                                                onCompleted = onDone
                                            )
                                        },
                                        onBoostMyProfile = mainViewModel::boostMyProfile,
                                        onSelectOrBuyPttTheme = mainViewModel::purchaseOrSelectPttTheme,
                                        onSelectOrBuyPttChirp = mainViewModel::purchaseOrSelectPttChirp,
                                        onBuySpotlightFrame = mainViewModel::buySpotlightFrame,
                                        profileViews = profileViews,
                                        onUnlockProfileViewers = mainViewModel::unlockProfileViewers,
                                        onSetPriorityChirpOptIn = mainViewModel::setPriorityChirpOptIn,
                                        incomingReferral = incomingReferral,
                                        invitedReferrals = invitedReferrals,
                                        onRedeemReferralCode = mainViewModel::redeemReferralCode,
                                        onClaimReferralProMilestone = mainViewModel::claimReferralProMilestone,
                                        onRequestAgeVerification = { showAgeVerificationDialog = true },
                                        onSetDmPolicy = mainViewModel::setDmPolicy,
                                        onSetStoryFriendsOnly = mainViewModel::setStoryFriendsOnly,
                                        onKickPaidDmMember = mainViewModel::kickPaidDmMember,
                                        onSaveProfile = mainViewModel::updateProfile,
                                        onSelectVipProNameColor = mainViewModel::setVipProNameColor,
                                        onSaveBio = mainViewModel::updateBio,
                                        onChangeAppearanceStatus = { status ->
                                            PresenceCoordinator.onManualAppearanceStatusChanged(
                                                context = context,
                                                uid = currentUserId,
                                                status = status
                                            )
                                            val manualIdleSince = if (status == PresenceStatus.IDLE) {
                                                DirectMessageNotificationPrefs.getManualIdleSinceMillis(context, currentUserId)
                                            } else {
                                                0L
                                            }
                                            mainViewModel.setAppearanceStatus(
                                                status = status,
                                                idleSinceMillis = manualIdleSince
                                            )
                                        },
                                        onSignOut = {
                                            signOutFromVoxStage(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onBeforeSignOut = {
                                                    com.example.media.AppConnectionShutdownManager.disconnectAllBeforeSignOut(context)
                                                }
                                            )
                                        },
                                        safetyBadgeCount = safetyBadgeCount,
                                        onOpenSafety = ::openSafetyCenter,
                                        realStaffCapabilities = realStaffCapabilities,
                                        realUserProfile = realUserProfile,
                                        adminPreviewMode = adminPreviewMode,
                                        onSelectAdminPreviewMode = mainViewModel::setAdminPreviewMode,
                                        onSaveAdminCustomIdentity = mainViewModel::setAdminCustomIdentity,
                                        canManageCompany = canManageCompany,
                                        isCompanySupervisor = isCompanySupervisor,
                                        onOpenCompanyConsole = {
                                            navigateForward(ROUTE_COMPANY_TEAM)
                                        },
                                        onJoinCompanySubAccount = { subName, accessCode ->
                                            mainViewModel.claimCompanySubAccount(
                                                subNameInput = subName,
                                                accessCodeInput = accessCode,
                                                myEmail = initialEmail
                                            )
                                        },
                                        playBillingManager = playBillingManager,
                                        userEmailVerified = initialEmailVerified,
                                        directoryEntries = visibleDirectoryEntries,
                                        acceptedFriendIds = acceptedFriendIds,
                                        liveRoomHostIds = liveRoomHostIds,
                                        onGiftProPass = { targetUid, targetName, giftNote, onInsufficient, onGifted ->
                                            mainViewModel.giftProPassToUser(
                                                targetUserId = targetUid,
                                                targetName = targetName,
                                                giftNote = giftNote,
                                                onInsufficientPoints = onInsufficient,
                                                onGifted = onGifted
                                            )
                                        },
                                        onDeleteAccount = { onCompleted, onError ->
                                            val activeTid = LivePttSessionManager.activeThreadId.value
                                            if (!activeTid.isNullOrBlank()) {
                                                LivePttSessionManager.endPttSessionAndDisableInThread(context, activeTid)
                                            }
                                            mainViewModel.deleteOwnAccount(
                                                deviceHash = deviceHash,
                                                onCompleted = { hadReports ->
                                                    onCompleted(hadReports)
                                                    onRequestAdminRelogin()
                                                },
                                                onError = onError
                                            )
                                        },
                                        isRoomsTabHidden = appConfig.isRoomsTabHidden(),
                                        onReplyPostComment = { post, text, replyTo, onSent ->
                                            mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
                                        },
                                        onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
                                        onReportContent = mainViewModel::reportProfileContent,
                                        canNavigateBackTab = topTabHistory.isNotEmpty() || (currentRoute != null && currentRoute != ROUTE_CHATS),
                                        onNavigateBackTab = { stepBackTopTab() }
                                    )
                                }

                                composable(ROUTE_SAFETY) {
                                    val liveRoomsList = (publicRoomsState as? UiState.Success)?.data.orEmpty()
                                    val resolvedVoxRoom = officialVoxChatRoom
                                        ?: liveRoomsList.firstOrNull { it.isOfficialVoxChatRoom() }
                                    SafetyScreen(
                                        reportsState = safetyReportsState,
                                        userProfile = userProfile,
                                        currentUserId = currentUserId,
                                        staffCapabilities = staffCapabilities,
                                        staffRoles = staffRoles,
                                        staffInvites = staffInvites,
                                        allUsers = allUsers,
                                        allAlerts = if (staffCapabilities.isAdmin) allAlerts else unreadAlerts,
                                        appConfig = appConfig,
                                        liveRooms = liveRoomsList,
                                        onResolveReport = { reportId, status, note, onFinished ->
                                            mainViewModel.resolveReport(
                                                reportId = reportId,
                                                status = status,
                                                note = note,
                                                onFinished = onFinished
                                            )
                                        },
                                        onUnblockUser = mainViewModel::unblockUser,
                                        onAddStaffInvite = mainViewModel::addStaffInvite,
                                        onToggleSupportInviteInvisible = mainViewModel::toggleSupportInviteInvisible,
                                        onRemoveSupportInvite = mainViewModel::removeSupportInvite,
                                        onToggleSupportRoleInvisible = mainViewModel::toggleSupportRoleInvisible,
                                        onSetUserStaffTier = mainViewModel::setUserStaffTier,
                                        onAdminEditUser = mainViewModel::adminEditUser,
                                        onToggleUserMessagingDisabled = mainViewModel::setUserMessagingDisabled,
                                        onSuspendUser = mainViewModel::suspendUser,
                                        onSendDirectAlert = mainViewModel::sendDirectAlert,
                                        onAdminEditAlert = mainViewModel::adminEditAlert,
                                        onAdminDeleteAlert = mainViewModel::adminDeleteAlert,
                                        onUpdateAppConfig = mainViewModel::updateAppConfig,
                                        onGrantGlobalVipPro = mainViewModel::grantGlobalVipProToAllUsers,
                                        onEndGlobalVipPro = mainViewModel::endGlobalVipProForAllUsers,
                                        onSendUserToRoom = mainViewModel::sendUserToRoom,
                                        directoryEntries = directoryEntries,
                                        onSendUserToSupportChat = mainViewModel::sendUserToSupportChat,
                                        appBroadcasts = appBroadcasts,
                                        onSendAppBroadcast = mainViewModel::sendAppBroadcastToAllUsers,
                                        massVoxMessages = massVoxMessages,
                                        onSendMassVoxDm = mainViewModel::sendMassVoxPrivateMessage,
                                        onEditMassVoxMessage = mainViewModel::editMassVoxMessage,
                                        onDeleteMassVoxMessage = mainViewModel::deleteMassVoxMessage,
                                        onClearMassVoxHistory = mainViewModel::clearMassVoxMessageHistory,
                                        onDeleteAppBroadcast = mainViewModel::deleteAppBroadcast,
                                        onBack = { stepBackOneScreen() },
                                        moderationFiles = allModerationFiles,
                                        onObserveUserFileNotes = mainViewModel::observeUserFileNotes,
                                        onAddStaffNoteToUserFile = { uid, name, text, onSaved ->
                                            mainViewModel.addStaffNoteToUserFile(
                                                targetUserId = uid,
                                                targetName = name,
                                                noteText = text,
                                                onSaved = onSaved
                                            )
                                        },
                                        onUpdateUserFileNote = mainViewModel::updateUserFileNote,
                                        onDeleteUserFileNote = mainViewModel::deleteUserFileNote,
                                        onResolveInvestigation = mainViewModel::resolveUserInvestigation,
                                        suspensionRequests = suspensionRequests,
                                        onSubmitSuspensionRequest = { uid, name, reason, onSubmitted ->
                                            mainViewModel.submitSupportSuspensionRequest(
                                                targetUserId = uid,
                                                targetName = name,
                                                reason = reason,
                                                onSubmitted = onSubmitted
                                            )
                                        },
                                        onAdminReviewSuspensionRequest = mainViewModel::adminReviewSuspensionRequest,
                                        refundReports = refundReports,
                                        perkGrants = perkGrants,
                                        adminNotifications = visibleAdminNotifications,
                                        allTransactions = allTransactions,
                                        allCreatorSubscriptions = allCreatorSubscriptions,
                                        onIssueRefund = { uid, name, refundType, itemLabel, amountCents, txId, subId, reason, onIssued ->
                                            mainViewModel.issueRefund(
                                                targetUserId = uid,
                                                targetName = name,
                                                refundType = refundType,
                                                itemLabel = itemLabel,
                                                amountCents = amountCents,
                                                transactionId = txId,
                                                subscriptionId = subId,
                                                reason = reason,
                                                onIssued = onIssued
                                            )
                                        },
                                        onReverseUserGift = { tx, mode, reason, onFinished ->
                                            mainViewModel.reverseUserGiftToSender(
                                                transaction = tx,
                                                returnMode = mode,
                                                reason = reason,
                                                onFinished = onFinished
                                            )
                                        },
                                        onAcknowledgeRefundReport = mainViewModel::acknowledgeRefundReport,
                                        onMarkAdminNotificationRead = mainViewModel::markAdminNotificationRead,
                                        onResolveDmHelpNotification = mainViewModel::resolveDmHelpNotification,
                                        onAcknowledgePersonalAlert = mainViewModel::acknowledgeAlert,
                                        isAppOwner = isAppOwner,
                                        onReportOwnerTamperAttempt = mainViewModel::reportAppOwnerProtectionAttempt,
                                        onGrantAppPerk = mainViewModel::grantAppPerk,
                                        realStaffCapabilities = realStaffCapabilities,
                                        realUserProfile = realUserProfile,
                                        adminPreviewMode = adminPreviewMode,
                                        onSelectAdminPreviewMode = mainViewModel::setAdminPreviewMode,
                                        onSaveAdminCustomIdentity = mainViewModel::setAdminCustomIdentity,
                                        businessHelpThreads = businessHelpThreads,
                                        onEnterBusinessHelpDm = { thread, invisible ->
                                            val cleanId = thread.id.trim()
                                            if (cleanId.isNotBlank()) {
                                                com.example.data.DirectChatFastCache.putThread(currentUserId, thread)
                                                navigateForward(dmRoute(cleanId, invisible))
                                            }
                                        },
                                        onEnterReportedGroupDmById = { threadId, invisible ->
                                            val cleanId = threadId.trim()
                                            if (cleanId.isNotBlank()) {
                                                val liveMatch = businessHelpThreads.firstOrNull { it.id == cleanId }
                                                if (liveMatch != null) {
                                                    com.example.data.DirectChatFastCache.putThread(currentUserId, liveMatch)
                                                } else if (
                                                    com.example.data.DirectChatFastCache.getThread(currentUserId, cleanId)
                                                        ?.hasStaffAccessOpen() == false
                                                ) {
                                                    com.example.data.DirectChatFastCache.removeThread(currentUserId, cleanId)
                                                }
                                                navigateForward(dmRoute(cleanId, invisible))
                                            }
                                        },
                                        onEndBusinessHelp = mainViewModel::endBusinessStaffHelp,
                                        onLoadUserProfileForRestrictions = mainViewModel::fetchUserProfileOnce,
                                        onUpdateUserFeatureRestrictions = mainViewModel::updateUserFeatureRestrictions,
                                        onRemoveUserFromBusinessAccount = { ownerId, uid, name, reportId ->
                                            mainViewModel.staffRemoveUserFromBusinessAccount(
                                                businessOwnerId = ownerId,
                                                targetUserId = uid,
                                                targetName = name,
                                                reason = "Removed from Business Account following safety review",
                                                reportId = reportId
                                            )
                                        },
                                        onAdminBanReportedDevice = mainViewModel::adminBanReportedUserDevice,
                                        onSubmitBusinessApprovalRequest = { uid, name, action, reason, onSubmitted ->
                                            mainViewModel.submitSupportSuspensionRequest(
                                                targetUserId = uid,
                                                targetName = name,
                                                reason = reason,
                                                requestType = action.requestType,
                                                isBusinessAccount = true,
                                                onSubmitted = onSubmitted
                                            )
                                        },
                                        onAdminRevokeBusinessAccount = mainViewModel::adminRevokeBusinessAccount,
                                        officialVoxChatRoom = resolvedVoxRoom,
                                        onUpdateOfficialVoxChat = mainViewModel::updateOfficialVoxChatControls,
                                        onOpenOfficialVoxChat = {
                                            if (resolvedVoxRoom != null) {
                                                navigateForward("room/${resolvedVoxRoom.id}")
                                            }
                                        },
                                        supportTickets = supportTickets,
                                        onCreateSupportTicket = mainViewModel::createSupportTicket,
                                        onReplyToSupportTicket = mainViewModel::respondToSupportTicket,
                                        onEditSupportTicket = mainViewModel::editSupportTicket,
                                        onDeleteSupportTicket = mainViewModel::deleteSupportTicket,
                                        onCloseSupportTicket = mainViewModel::closeMySupportTicket,
                                        onStartChatWithUser = { otherUid, otherName, otherColor, otherTier ->
                                            mainViewModel.startPrivateChat(
                                                otherUserId = otherUid,
                                                otherName = otherName,
                                                otherColorHex = otherColor,
                                                otherTier = otherTier,
                                                onThreadReady = { threadId ->
                                                    navigateForward("dm/$threadId")
                                                }
                                            )
                                        },
                                        onAdminRemoveUserSuspension = { targetUid, targetName ->
                                            mainViewModel.adminRemoveUserSuspension(
                                                targetUserId = targetUid,
                                                targetName = targetName
                                            )
                                        },
                                        deviceRecords = allDeviceRecords,
                                        onAdminResolveDeletedFile = mainViewModel::adminResolveDeletedAccountFile,
                                        onStaffGrantFlaggedDeviceAccess = { devHash, returningName ->
                                            mainViewModel.staffGrantFlaggedDeviceAccess(
                                                deviceHash = devHash,
                                                returningUserName = returningName
                                            )
                                        },
                                        onStaffMarkFlaggedDeviceRestricted = mainViewModel::staffMarkFlaggedDeviceRestricted,
                                        onStaffBanFlaggedReturningUser = mainViewModel::staffBanFlaggedReturningUser,
                                        onStaffLiftDeviceSuspension = { devHash, targetUid, targetName ->
                                            mainViewModel.staffLiftDeviceSuspension(
                                                deviceHash = devHash,
                                                targetUserId = targetUid,
                                                targetName = targetName
                                            )
                                        },
                                        usageLimitHits = usageLimitHits,
                                        onDeleteUsageLimitHit = mainViewModel::deleteUsageLimitHit,
                                        staffActionLogs = staffActionLogs,
                                        globalChatNotice = globalChatNotice,
                                        onPublishGlobalChatNotice = mainViewModel::publishGlobalChatNotice,
                                        onClearGlobalChatNotice = { mainViewModel.clearGlobalChatNotice() },
                                        onOpenUserProfile = ::openUserProfile,
                                        onLoadUserCurrentSessions = mainViewModel::loadUserCurrentSessions,
                                        onStartOwnerInvisiblePttListenIn = { threadId, title ->
                                            mainViewModel.startOwnerInvisiblePttListenIn(
                                                context = context,
                                                threadId = threadId,
                                                title = title
                                            )
                                        },
                                        onLoadUserDirectThreadsInvisible = mainViewModel::loadUserDirectThreadsInvisible,
                                        onLoadDirectThreadMessagesInvisible = mainViewModel::loadDirectThreadMessagesInvisible
                                    )
                                }

                                composable(
                                    route = ROUTE_DM,
                                    arguments = listOf(
                                        navArgument("threadId") { type = NavType.StringType },
                                        navArgument("invisible") {
                                            type = NavType.StringType
                                            defaultValue = "false"
                                            nullable = true
                                        }
                                    )
                                ) { backStack ->
                                    val threadId = backStack.arguments?.getString("threadId").orEmpty()
                                    val initialInvisible = backStack.arguments?.getString("invisible")
                                        ?.equals("true", ignoreCase = true) == true
                                    val isViewingDmsBlockedHere = !realStaffCapabilities.isAdmin &&
                                        userProfile?.isFeatureRestricted(RestrictableFeature.VIEW_DMS, nowClockMs) == true
                                    if (isViewingDmsBlockedHere) {
                                        val dmRestrictNotice = userProfile?.featureRestrictionNotice(
                                            RestrictableFeature.VIEW_DMS,
                                            nowClockMs
                                        ) ?: "Viewing Direct Messages has been restricted by an App Admin."
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            com.example.ui.components.VoxEmptyStateCard(
                                                icon = Icons.Rounded.Lock,
                                                title = "Direct Messages Restricted",
                                                subtitle = dmRestrictNotice,
                                                actionLabel = "Go Back",
                                                actionTestTag = "dm_restricted_go_back_button",
                                                onActionClick = { stepBackOneScreen() },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .widthIn(max = 460.dp)
                                                    .testTag("dm_view_restricted_screen")
                                            )
                                        }
                                    } else if (threadId.isNotBlank()) {
                                        val dmViewModel: DirectChatViewModel = viewModel(
                                            key = "dm_${currentUserId}_$threadId",
                                            factory = viewModelFactory {
                                                initializer {
                                                    val db = resolveFirestoreInstance(context, firestoreDatabaseId)
                                                    DirectChatViewModel(
                                                        context = context,
                                                        repository = VoxStageRepository(db),
                                                        currentUserId = currentUserId,
                                                        threadId = threadId,
                                                        initialInvisibleOwnerMode = initialInvisible
                                                    )
                                                }
                                            }
                                        )
                                        val activeProfile = userProfile ?: UserProfile(
                                            userId = currentUserId,
                                            displayName = initialDisplayName.ifBlank { "Studio Host" }
                                        )
                                        val myAllDirectThreads = (directThreadsState as? UiState.Success)?.data.orEmpty()
                                        val matchedDmThread = myAllDirectThreads.firstOrNull { it.id == threadId }
                                        val initialOtherPhotoBase64 = if (
                                            matchedDmThread != null &&
                                            !matchedDmThread.isGroup &&
                                            !matchedDmThread.voxOfficial
                                        ) {
                                            directoryPhotoByUid[matchedDmThread.otherUserId(currentUserId)].orEmpty()
                                        } else {
                                            ""
                                        }
                                        DirectChatScreen(
                                            viewModel = dmViewModel,
                                            userProfile = activeProfile,
                                            myStaffTier = staffCapabilities.tier,
                                            otherPhotoBase64 = initialOtherPhotoBase64,
                                            directoryEntries = directoryEntries,
                                            friendships = friendships,
                                            allDirectThreads = myAllDirectThreads,
                                            onAddUserToChat = { targetThread, addedUser ->
                                                mainViewModel.addUserToPrivateChat(
                                                    currentThread = targetThread,
                                                    addedUser = addedUser,
                                                    onOpenThread = { nextThreadId ->
                                                        navigateForward("dm/$nextThreadId")
                                                    }
                                                )
                                            },
                                            onBlockContact = { targetUid, targetName ->
                                                mainViewModel.blockContact(targetUid, targetName)
                                            },
                                            onUnblockContact = mainViewModel::unblockUser,
                                            onSendFriendRequest = mainViewModel::sendFriendRequest,
                                            onAcceptFriendRequest = ::handleAcceptFriendRequest,
                                            onOpenPrivateMessage = { otherUid, otherName, otherColor, otherTier ->
                                                mainViewModel.startPrivateChat(
                                                    otherUserId = otherUid,
                                                    otherName = otherName,
                                                    otherColorHex = otherColor,
                                                    otherTier = otherTier,
                                                    onThreadReady = { nextThreadId ->
                                                        navigateForward("dm/$nextThreadId")
                                                    }
                                                )
                                            },
                                            onOpenUserProfile = ::openUserProfile,
                                            onOpenBuyPoints = ::openProfileBuyPoints,
                                            onToggleDnd = handleToggleDoNotDisturb,
                                            onOpenWorkHub = { navigateToTopTab(ROUTE_WORK_HUB) },
                                            onOpenCompanyConsole = {},
                                            myCompanySubAccount = null,
                                            onSendWarning = { targetUid, targetName, warningMsg ->
                                                mainViewModel.sendDirectAlert(
                                                    targetUserId = targetUid,
                                                    targetName = targetName,
                                                    title = "Official Staff Warning",
                                                    message = warningMsg,
                                                    severity = AlertSeverity.WARNING
                                                )
                                            },
                                            initialInvisibleOwnerMode = initialInvisible,
                                            activeStories = activeStories,
                                            recentPosts = (recentPostsState as? UiState.Success)?.data.orEmpty(),
                                            onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
                                            onOpenPost = { post ->
                                                notifViewerStory = null
                                                notifViewerStoryOpenComments = false
                                                notifViewerOpenComments = false
                                                notifViewerPost = post
                                            },
                                            onReactToStory = mainViewModel::togglePostReaction,
                                            onLikeStory = mainViewModel::toggleLikePost,
                                            onDeleteStory = mainViewModel::deleteProfilePost,
                                            onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
                                            onObserveStoryComments = mainViewModel::observePostComments,
                                            onAddStoryComment = mainViewModel::addPostComment,
                                            onReplyStoryComment = { post, text, replyTo, onSent ->
                                                mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
                                            },
                                            onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
                                            onEditStoryComment = mainViewModel::editPostComment,
                                            onDeleteStoryComment = mainViewModel::deletePostComment,
                                            onReportStoryContent = mainViewModel::reportProfileContent,
                                            onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
                                                mainViewModel.sendQuickStoryReplyToAuthor(
                                                    authorUserId = authorId,
                                                    authorName = authorName,
                                                    authorColorHex = authorColor,
                                                    authorTier = authorTier,
                                                    storyCaptionSnippet = snippet,
                                                    replyText = replyText,
                                                    onResult = cb
                                                )
                                            },
                                            onBack = { stepBackOneScreen() }
                                        )
                                    }
                                }

                                composable(ROUTE_ROOM) { backStack ->
                                    val roomId = backStack.arguments?.getString("roomId").orEmpty()
                                    if (roomId.isNotBlank()) {
                                        val roomViewModel: RoomViewModel = viewModel(
                                            key = "room_${currentUserId}_$roomId",
                                            factory = viewModelFactory {
                                                initializer {
                                                    val db = resolveFirestoreInstance(context, firestoreDatabaseId)
                                                    RoomViewModel(
                                                        context = context,
                                                        repository = VoxStageRepository(db),
                                                        currentUserId = currentUserId,
                                                        roomId = roomId,
                                                        initialStaffCapabilities = staffCapabilities
                                                    )
                                                }
                                            }
                                        )
                                        val activeProfile = userProfile ?: UserProfile(
                                            userId = currentUserId,
                                            displayName = initialDisplayName.ifBlank { "Studio Host" }
                                        )
                                        val liveRoomsList = (publicRoomsState as? UiState.Success)?.data.orEmpty()
                                        RoomScreen(
                                            viewModel = roomViewModel,
                                            userProfile = activeProfile,
                                            staffCapabilities = staffCapabilities,
                                            availableRooms = liveRoomsList,
                                            directoryEntries = directoryEntries,
                                            friendships = friendships,
                                            onSendFriendRequest = mainViewModel::sendFriendRequest,
                                            onAcceptFriendRequest = ::handleAcceptFriendRequest,
                                            onOpenPrivateMessage = { otherUid, otherName, otherColor, otherTier ->
                                                mainViewModel.startPrivateChat(
                                                    otherUserId = otherUid,
                                                    otherName = otherName,
                                                    otherColorHex = otherColor,
                                                    otherTier = otherTier,
                                                    onThreadReady = { nextThreadId ->
                                                        navigateForward("dm/$nextThreadId")
                                                    }
                                                )
                                            },
                                            onOpenUserProfile = ::openUserProfile,
                                            activeStories = activeStories,
                                            recentPosts = (recentPostsState as? UiState.Success)?.data.orEmpty(),
                                            onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
                                            onOpenPost = { post ->
                                                notifViewerStory = null
                                                notifViewerStoryOpenComments = false
                                                notifViewerOpenComments = false
                                                notifViewerPost = post
                                            },
                                            onReactToStory = mainViewModel::togglePostReaction,
                                            onLikeStory = mainViewModel::toggleLikePost,
                                            onDeleteStory = mainViewModel::deleteProfilePost,
                                            onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
                                            onObserveStoryComments = mainViewModel::observePostComments,
                                            onAddStoryComment = mainViewModel::addPostComment,
                                            onReplyStoryComment = { post, text, replyTo, onSent ->
                                                mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
                                            },
                                            onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
                                            onEditStoryComment = mainViewModel::editPostComment,
                                            onDeleteStoryComment = mainViewModel::deletePostComment,
                                            onReportStoryContent = mainViewModel::reportProfileContent,
                                            onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
                                                mainViewModel.sendQuickStoryReplyToAuthor(
                                                    authorUserId = authorId,
                                                    authorName = authorName,
                                                    authorColorHex = authorColor,
                                                    authorTier = authorTier,
                                                    storyCaptionSnippet = snippet,
                                                    replyText = replyText,
                                                    onResult = cb
                                                )
                                            },
                                            onExitRoom = { stepBackOneScreen() }
                                        )
                                    }
                                }

                                composable(ROUTE_USER_PROFILE) { backStack ->
                                    val targetUid = backStack.arguments?.getString("userId").orEmpty()
                                    if (targetUid.isNotBlank()) {
                                        val userProfileViewModel: UserProfileViewModel = viewModel(
                                            key = "user_${currentUserId}_$targetUid",
                                            factory = viewModelFactory {
                                                initializer {
                                                    val db = resolveFirestoreInstance(context, firestoreDatabaseId)
                                                    UserProfileViewModel(
                                                        repository = VoxStageRepository(db),
                                                        currentUserId = currentUserId,
                                                        targetUserId = targetUid
                                                    )
                                                }
                                            }
                                        )
                                        val targetFriendship = friendships.firstOrNull {
                                            it.otherUserId(currentUserId) == targetUid
                                        }
                                        val targetSub = mySubscriptions.firstOrNull {
                                            it.creatorId == targetUid && it.isCurrentlyActive()
                                        }
                                        UserProfileScreen(
                                            viewModel = userProfileViewModel,
                                            staffCapabilities = staffCapabilities,
                                            friendship = targetFriendship,
                                            myPointsBalance = userProfile?.pointsBalance ?: 0L,
                                            activeSubscription = targetSub,
                                            viewerIsAdultVerified = viewerIsAdultVerified,
                                            isProcessingWallet = isWalletBusy,
                                            onRequestAgeVerification = { showAgeVerificationDialog = true },
                                            onBack = { stepBackOneScreen() },
                                            onOpenUserProfile = ::openUserProfile,
                                            onMessageUser = { otherUid, otherName, otherColor, otherTier ->
                                                mainViewModel.startPrivateChat(
                                                    otherUserId = otherUid,
                                                    otherName = otherName,
                                                    otherColorHex = otherColor,
                                                    otherTier = otherTier,
                                                    onThreadReady = { threadId ->
                                                        navigateForward("dm/$threadId")
                                                    }
                                                )
                                            },
                                            onSendFriendRequest = mainViewModel::sendFriendRequest,
                                            onAcceptFriendRequest = ::handleAcceptFriendRequest,
                                            onRemoveOrDeclineFriendship = mainViewModel::removeOrDeclineFriendship,
                                            onUnlockPost = mainViewModel::unlockProfilePost,
                                            onBoostPost = mainViewModel::boostProfilePost,
                                            onObservePostComments = mainViewModel::observePostComments,
                                            onAddPostComment = mainViewModel::addPostComment,
                                            onEditPostComment = mainViewModel::editPostComment,
                                            onDeletePostComment = mainViewModel::deletePostComment,
                                            onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
                                            onExternalSharePost = mainViewModel::recordExternalPostShare,
                                            onSubscribeCreator = mainViewModel::subscribeToCreator,
                                            onOpenBuyPoints = ::openProfileBuyPoints,
                                            supportStaffMembers = directoryEntries.filter { it.tierEnum().isStaff() },
                                            directoryEntries = directoryEntries,
                                            viewerProfile = userProfile,
                                            onGiftProPass = { targetUserId, targetName, giftNote, onInsufficient, onGifted ->
                                                mainViewModel.giftProPassToUser(
                                                    targetUserId = targetUserId,
                                                    targetName = targetName,
                                                    giftNote = giftNote,
                                                    onInsufficientPoints = onInsufficient,
                                                    onGifted = onGifted
                                                )
                                            },
                                            onReplyPostComment = { post, text, replyTo, onSent ->
                                                mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
                                            },
                                            onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
                                            onReportContent = mainViewModel::reportProfileContent
                                        )
                                    }
                                }
                            }
                        }
                        if (useRightSideRail) {
                            CompactPhoneSideRail(
                                destinations = activeNavDestinations,
                                isSelected = ::isNavDestSelected,
                                badgeCountFor = ::navBadgeCountFor,
                                onSelect = { navigateToTopTab(it.route) },
                                dividerOnEnd = false,
                                onCreateReel = if (showCreateReelNavButton) {
                                    { openGlobalCreateHub(QuickCreateMode.REEL) }
                                } else {
                                    null
                                },
                                modifier = Modifier.testTag("right_side_rail_nav_bar")
                            )
                        }
                    }
                }

                BackHandler(
                    enabled = showGlobalQuickCreateSheet ||
                        showReelCameraRecorder ||
                        pendingCreateReelMedia != null
                ) {
                    when {
                        pendingCreateReelMedia != null && !isUploadingReel -> pendingCreateReelMedia = null
                        showReelCameraRecorder -> showReelCameraRecorder = false
                        showGlobalQuickCreateSheet && !isPreparingReelMedia -> showGlobalQuickCreateSheet = false
                    }
                }

                if (showGlobalQuickCreateSheet && showCreateReelNavButton) {
                    val reelProfile = userProfile ?: UserProfile(userId = currentUserId)
                    GlobalQuickCreateSheetHost(
                        initialMode = globalQuickCreateMode,
                        isPublishingPost = isPublishingPost,
                        viewerIsAdultVerified = viewerIsAdultVerified,
                        userProfile = userProfile,
                        staffTier = staffCapabilities.tier,
                        onRequestAgeVerification = { showAgeVerificationDialog = true },
                        onCreatePost = mainViewModel::createProfilePost,
                        onInsufficientPointsForBoost = ::openProfileBuyPoints,
                        onCreateStory = mainViewModel::createStory,
                        reelCreateConfig = QuickCreateReelConfig(
                            postedTodayCount = myReelsPostedTodayCount,
                            dailyLimit = reelProfile.dailyReelPostLimit(staffCapabilities.tier),
                            tierLabel = reelProfile.reelTierLabel(staffCapabilities.tier),
                            isPreparingMedia = isPreparingReelMedia,
                            onRecordReel = {
                                showGlobalQuickCreateSheet = false
                                showReelCameraRecorder = true
                            },
                            onUploadVideoReel = {
                                reelVideoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onCreatePhotoReel = {
                                reelPhotosPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onOpenUpgrade = {
                                showGlobalQuickCreateSheet = false
                                openProfileBuyPoints()
                            }
                        ),
                        onDismiss = {
                            if (!isPreparingReelMedia) showGlobalQuickCreateSheet = false
                        }
                    )
                }

                if (showReelCameraRecorder && showCreateReelNavButton) {
                    ReelCameraRecorderDialog(
                        onDismiss = { showReelCameraRecorder = false },
                        onVideoRecorded = { recordedFile ->
                            showReelCameraRecorder = false
                            isPreparingReelMedia = true
                            scope.launch {
                                val result = ReelVideoHelper.prepareRecordedVideoFileForUpload(context, recordedFile)
                                isPreparingReelMedia = false
                                result.onSuccess { prepared ->
                                    pendingCreateReelMedia = prepared
                                }.onFailure { err ->
                                    snackbarHostState.showTopMessage(err.message ?: "Could not prepare recorded Reel.")
                                }
                            }
                        }
                    )
                }

                val createReelMedia = pendingCreateReelMedia
                if (createReelMedia != null && showCreateReelNavButton) {
                    ReelStudioEditorDialog(
                        isEditMode = false,
                        mediaType = createReelMedia.mediaType,
                        durationSec = createReelMedia.durationSec,
                        previewThumbnailBase64 = createReelMedia.thumbnailBase64,
                        photoSlideFramesBase64 = if (createReelMedia.mediaType.equals(Reel.MEDIA_TYPE_PHOTO, ignoreCase = true)) {
                            createReelMedia.chunksBase64
                        } else {
                            emptyList()
                        },
                        pointsBalance = (userProfile?.pointsBalance ?: 0L).toInt(),
                        isStaff = staffCapabilities.isStaff,
                        isSubmitting = isUploadingReel,
                        onDismiss = {
                            if (!isUploadingReel) pendingCreateReelMedia = null
                        },
                        onSubmit = { editOptions, boostNow ->
                            if (boostNow && !requireAge13ForPurchase()) return@ReelStudioEditorDialog
                            mainViewModel.uploadReel(
                                preparedVideo = createReelMedia,
                                caption = editOptions.caption,
                                boostToTop = boostNow,
                                editOptions = editOptions,
                                onUploaded = {
                                    pendingCreateReelMedia = null
                                    navigateToTopTab(ROUTE_REELS)
                                }
                            )
                        }
                    )
                }

                if (isPreparingReelMedia && !showGlobalQuickCreateSheet) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = "Preparing your Reel...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (showAge13PurchaseGate) {
                    AlertDialog(
                        onDismissRequest = { showAge13PurchaseGate = false },
                        title = { Text("13+ Required for Purchases") },
                        text = { Text("You must be at least 13 years old to buy points or memberships.") },
                        confirmButton = {
                            TextButton(onClick = { showAge13PurchaseGate = false }) {
                                Text("OK")
                            }
                        }
                    )
                }

                val buzzAlert = activeBuzzAlert
                if (buzzAlert != null) {
                    ThemedInAppNotificationDialog(
                        title = "Urgent Buzz from ${buzzAlert.first}",
                        subtitle = formatTimestampShort(null),
                        message = buzzAlert.second,
                        icon = Icons.Rounded.PhonelinkRing,
                        primaryButtonLabel = "Acknowledge",
                        onPrimaryClick = { activeBuzzAlert = null },
                        onDismiss = { activeBuzzAlert = null }
                    )
                }

                val popupAlert = activePopupAlert
                if (popupAlert != null) {
                    val isUrgent = popupAlert.severityEnum() == AlertSeverity.URGENT
                    val dismissAndAcknowledgeAlert: () -> Unit = {
                        val key = "${popupAlert.id}_${popupAlert.updatedAt?.seconds ?: 0L}"
                        DirectMessageNotificationPrefs.markNonUrgentAlertDismissed(context, currentUserId, key)
                        dismissedNonUrgentAlertKeys = dismissedNonUrgentAlertKeys + key
                        if (popupAlert.id.isNotBlank()) {
                            mainViewModel.acknowledgeAlert(popupAlert.id)
                        }
                        activePopupAlert = null
                    }
                    ThemedInAppNotificationDialog(
                        title = popupAlert.title.ifBlank { "Account Notice" },
                        subtitle = if (isUrgent) "Priority Notice" else "In-App Notification",
                        message = popupAlert.message,
                        icon = Icons.Rounded.NotificationsActive,
                        accentColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        onAccentColor = if (isUrgent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                        primaryButtonLabel = "Got It",
                        onPrimaryClick = { dismissAndAcknowledgeAlert() },
                        onDismiss = {
                            if (!isUrgent) {
                                dismissAndAcknowledgeAlert()
                            }
                        }
                    )
                }

                val popupBroadcast = activePopupBroadcast
                if (popupBroadcast != null) {
                    val isUrgent = popupBroadcast.severityEnum() == AlertSeverity.URGENT
                    val dismissBroadcast: () -> Unit = {
                        if (popupBroadcast.id.isNotBlank()) {
                            DirectMessageNotificationPrefs.markBroadcastDismissed(context, currentUserId, popupBroadcast.id)
                            dismissedBroadcastIds = dismissedBroadcastIds + popupBroadcast.id
                        }
                        activePopupBroadcast = null
                    }
                    ThemedInAppNotificationDialog(
                        title = popupBroadcast.title.ifBlank { "VOX Announcement" },
                        subtitle = "Official Update",
                        message = popupBroadcast.message,
                        icon = Icons.Rounded.Campaign,
                        accentColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        onAccentColor = if (isUrgent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                        primaryButtonLabel = "Close",
                        onPrimaryClick = { dismissBroadcast() },
                        onDismiss = {
                            if (!isUrgent) {
                                dismissBroadcast()
                            }
                        }
                    )
                }

                val spamMsg = spamWarningMessage
                if (!spamMsg.isNullOrBlank()) {
                    AlertDialog(
                        onDismissRequest = {},
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                        },
                        title = { Text("Slow Down Messages") },
                        text = { Text(spamMsg) },
                        confirmButton = {
                            TextButton(onClick = {}) {
                                Text("OK")
                            }
                        }
                    )
                }

                val chirpWarning = priorityChirpWarning
                if (chirpWarning != null) {
                    val remainingCooldownMs = (chirpWarning.cooldownUntilMillis - nowClockMs).coerceAtLeast(0L)
                    com.example.ui.components.VoxCompactDialog(
                        onDismissRequest = { com.example.security.PriorityChirpRateLimiter.dismissWarning() },
                        maxWidth = 336.dp,
                        accentBorderColor = LiveCoral
                    ) {
                        com.example.ui.components.VoxCompactDialogHeader(
                            title = chirpWarning.title,
                            subtitle = if (remainingCooldownMs > 0L) {
                                "Cooldown: ${com.example.security.PriorityChirpRateLimiter.formatDurationShort(remainingCooldownMs)} remaining"
                            } else {
                                "3 Priority Chirps per hour limit"
                            },
                            icon = Icons.Rounded.Warning,
                            accentColor = LiveCoral,
                            onDismiss = { com.example.security.PriorityChirpRateLimiter.dismissWarning() }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = chirpWarning.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = LiveCoral.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (remainingCooldownMs > 0L) {
                                        "Wait ${com.example.security.PriorityChirpRateLimiter.formatDurationShort(remainingCooldownMs)} before trying again — continuing will result in a 15-minute suspension."
                                    } else {
                                        "Continuing to spam Priority Chirps will result in a 15-minute suspension."
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = LiveCoral,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        com.example.ui.components.VoxCompactDialogFooter(
                            dismissLabel = null,
                            onDismiss = null,
                            confirmLabel = "I Understand",
                            confirmContainerColor = LiveCoral,
                            confirmContentColor = Color.White,
                            confirmTestTag = "priority_chirp_warning_ok_button",
                            onConfirm = { com.example.security.PriorityChirpRateLimiter.dismissWarning() }
                        )
                    }
                }

                val familyReq = pendingFamilyFriendAccept
                if (familyReq != null) {
                    val requesterName = familyReq.otherName(currentUserId).ifBlank { "This member" }
                    AlertDialog(
                        onDismissRequest = {
                            pendingFamilyFriendAccept = null
                            familyFriendAgreementChecked = false
                        },
                        title = { Text("Confirm Relative or Family Friend") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "$requesterName has an 18+ account and wants to add you as a relative or family friend so you can communicate.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            familyFriendAgreementChecked = !familyFriendAgreementChecked
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = familyFriendAgreementChecked,
                                        onCheckedChange = { familyFriendAgreementChecked = it },
                                        modifier = Modifier.testTag("family_friend_confirm_checkbox")
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "I agree that $requesterName is my relative or trusted family friend and I want to communicate with them.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    mainViewModel.acceptFriendRequest(
                                        friendship = familyReq,
                                        familyFriendConfirmed = true
                                    )
                                    pendingFamilyFriendAccept = null
                                    familyFriendAgreementChecked = false
                                },
                                enabled = familyFriendAgreementChecked,
                                modifier = Modifier.testTag("family_friend_confirm_accept_button")
                            ) {
                                Text("Agree & Accept")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    pendingFamilyFriendAccept = null
                                    familyFriendAgreementChecked = false
                                }
                            ) {
                                Text("Cancel")
                            }
                        }
                    )
                }

                if (incomingFriendAlertThread != null || incomingGroupUrgentAlertThread != null) {
                    val alertThread = incomingGroupUrgentAlertThread ?: incomingFriendAlertThread
                    if (alertThread != null) {
                        val dismissAlertAndMarkRead: () -> Unit = {
                            val msgKey = DirectMessageNotificationPrefs.buildMessageKey(alertThread)
                            DirectMessageNotificationPrefs.markPopupMessageDismissed(
                                context = context,
                                uid = currentUserId,
                                threadId = alertThread.id,
                                key = msgKey
                            )
                            DirectMessageNotificationHelper.cancelThreadNotification(context, alertThread.id)
                            if (DirectMessageNotificationHelper.recentDmForLockScreen.value?.threadId == alertThread.id) {
                                DirectMessageNotificationHelper.clearRecentDm(context)
                            }
                            mainViewModel.markDirectThreadRead(
                                thread = alertThread,
                                sendReadReceipt = DirectMessageNotificationPrefs.isReadReceiptsEnabled(context)
                            )
                            incomingFriendAlertThread = null
                            incomingGroupUrgentAlertThread = null
                        }

                        ThemedInAppNotificationDialog(
                            title = alertThread.displayTitle(currentUserId),
                            subtitle = if (alertThread.isGroup) "New Group Message" else "New Private Message",
                            message = alertThread.lastMessageText.ifBlank { "New message alert" },
                            icon = Icons.Rounded.NotificationsActive,
                            primaryButtonLabel = "Open Chat",
                            primaryButtonTestTag = "quick_reply_confirm_button",
                            onPrimaryClick = {
                                val tid = alertThread.id
                                val msgKey = DirectMessageNotificationPrefs.buildMessageKey(alertThread)
                                DirectMessageNotificationPrefs.markPopupMessageDismissed(
                                    context = context,
                                    uid = currentUserId,
                                    threadId = tid,
                                    key = msgKey
                                )
                                DirectMessageNotificationHelper.cancelThreadNotification(context, tid)
                                incomingFriendAlertThread = null
                                incomingGroupUrgentAlertThread = null
                                if (tid.isNotBlank()) {
                                    navigateForward("dm/$tid")
                                }
                            },
                            secondaryButtonLabel = "Dismiss",
                            secondaryButtonTestTag = "quick_reply_dismiss_button",
                            onSecondaryClick = { dismissAlertAndMarkRead() },
                            onDismiss = { dismissAlertAndMarkRead() }
                        )
                    }
                }

                incomingInvitePopup?.let { invite ->
                    val dismissInvite: () -> Unit = {
                        DirectMessageNotificationHelper.cancelInviteNotification(context, invite.id)
                        if (invite.consumesRoomTransfer) {
                            mainViewModel.consumeRoomTransfer()
                        }
                        incomingInvitePopup = null
                    }
                    ThemedInAppNotificationDialog(
                        title = invite.title.ifBlank { if (invite.isRoomInvite) "Chat Room" else "Direct Message" },
                        subtitle = invite.subtitle.ifBlank { if (invite.isRoomInvite) "Room Invite" else "DM Invite" },
                        message = invite.body,
                        icon = Icons.Rounded.NotificationsActive,
                        primaryButtonLabel = if (invite.isRoomInvite) "Join Room" else "Open DM",
                        primaryButtonTestTag = "incoming_invite_accept_button",
                        onPrimaryClick = {
                            DirectMessageNotificationHelper.cancelInviteNotification(context, invite.id)
                            if (invite.consumesRoomTransfer) {
                                mainViewModel.consumeRoomTransfer()
                            }
                            incomingInvitePopup = null
                            if (invite.isRoomInvite && invite.targetRoomId.isNotBlank()) {
                                navigateForward("room/${invite.targetRoomId}", replaceRoom = true)
                            } else if (invite.targetThreadId.isNotBlank()) {
                                DirectMessageNotificationHelper.cancelThreadNotification(context, invite.targetThreadId)
                                navigateForward("dm/${invite.targetThreadId}")
                            }
                        },
                        secondaryButtonLabel = "Dismiss",
                        secondaryButtonTestTag = "incoming_invite_dismiss_button",
                        onSecondaryClick = dismissInvite,
                        onDismiss = dismissInvite
                    )
                }

                if (isSuspendedNow) {
                    val effectiveSuspensionReason = remember(
                        userProfile?.suspensionReason,
                        userProfile?.globallyBanned,
                        myModerationFile?.suspensionReason,
                        isDeviceBannedNow,
                        isDeviceTimedSuspendedNow,
                        bannedDevice?.reason,
                        effectiveDeviceBanReason,
                        isLoginFeatureRestricted
                    ) {
                        listOfNotNull(
                            bannedDevice?.reason?.trim()?.takeIf { isDeviceTimedSuspendedNow && it.isNotBlank() },
                            userProfile?.suspensionReason?.trim()?.takeIf { it.isNotBlank() },
                            myModerationFile?.suspensionReason?.trim()?.takeIf { it.isNotBlank() },
                            effectiveDeviceBanReason?.trim()?.takeIf { isDeviceBannedNow && it.isNotBlank() },
                            if (isLoginFeatureRestricted) "Login access is currently suspended by Staff/Admin." else null,
                            if (userProfile?.globallyBanned == true) "Your account has been globally banned by an Administrator." else null
                        ).firstOrNull() ?: "Your account is currently suspended."
                    }
                    val remainingSuspensionText = remember(
                        userProfile?.suspendedUntilMillis,
                        myModerationFile?.suspendedUntilMillis,
                        bannedDevice?.suspendedUntilMillis,
                        nowClockMs
                    ) {
                        val untilMs = maxOf(
                            userProfile?.suspendedUntilMillis ?: 0L,
                            myModerationFile?.suspendedUntilMillis ?: 0L,
                            bannedDevice?.suspendedUntilMillis ?: 0L
                        )
                        if (untilMs > nowClockMs) {
                            val remMin = ((untilMs - nowClockMs) / 60_000L).coerceAtLeast(1L)
                            when {
                                remMin >= 1440L -> "${remMin / 1440L}d ${(remMin % 1440L) / 60L}h"
                                remMin >= 60L -> "${remMin / 60L}h ${remMin % 60L}m"
                                else -> "${remMin}m"
                            }
                        } else if (myModerationFile?.suspendedUntilInvestigationResolved == true) {
                            "Pending Staff/Admin Review"
                        } else {
                            null
                        }
                    }
                    val activeSuspensionKey = remember(
                        userProfile?.suspendedUntilMillis,
                        userProfile?.globallyBanned,
                        myModerationFile?.suspendedUntilMillis,
                        bannedDevice?.suspendedUntilMillis,
                        isDeviceBannedNow,
                        nowClockMs
                    ) {
                        val untilMs = maxOf(
                            userProfile?.suspendedUntilMillis ?: 0L,
                            myModerationFile?.suspendedUntilMillis ?: 0L,
                            bannedDevice?.suspendedUntilMillis ?: 0L
                        )
                        when {
                            untilMs > nowClockMs -> untilMs.toString()
                            userProfile?.globallyBanned == true || isDeviceBannedNow -> "permanent"
                            else -> "active"
                        }
                    }
                    val expectedAppealDocId = remember(currentUserId, activeSuspensionKey) {
                        val safeKey = activeSuspensionKey.filter { it.isLetterOrDigit() || it == '_' }.take(32).ifBlank { "active" }
                        "susp_appeal_${currentUserId}_$safeKey".take(120)
                    }
                    val matchingSuspensionAppeal = remember(supportTickets, expectedAppealDocId, currentUserId) {
                        supportTickets.firstOrNull { it.id == expectedAppealDocId }
                            ?: supportTickets.firstOrNull {
                                it.requesterId == currentUserId && it.isSuspensionAppeal()
                            }
                    }
                    SuspendedAccountLoginPopup(
                        suspensionReason = effectiveSuspensionReason,
                        remainingTimeLabel = remainingSuspensionText,
                        existingAppeal = matchingSuspensionAppeal,
                        onSubmitReviewMessage = { reviewMsg, onFinished ->
                            mainViewModel.submitSuspensionReviewAppeal(
                                suspensionKey = activeSuspensionKey,
                                suspensionReason = effectiveSuspensionReason,
                                reviewMessage = reviewMsg,
                                onFinished = onFinished
                            )
                        },
                        onSignOut = onRequestAdminRelogin
                    )
                } else if (isReturningDeviceFlagged) {
                    val flaggedRecord = bannedDevice
                    if (flaggedRecord != null) {
                        com.example.ui.components.ReturningReportedDeviceLockOverlay(
                            deviceRecord = flaggedRecord,
                            onSignOut = onRequestAdminRelogin
                        )
                    }
                }

                // Persistent "Now Talking / Active Call" top pill whenever the user has a live DM call,
                // minimized live Room, or live PTT session while browsing elsewhere in VOX.
                val currentViewedDmThreadId = if (currentRoute == ROUTE_DM) {
                    backStackEntry?.arguments?.getString("threadId")
                } else {
                    null
                }
                val currentViewedRoomId = if (currentRoute == ROUTE_ROOM) {
                    backStackEntry?.arguments?.getString("roomId")
                } else {
                    null
                }
                val pttActiveSessions by LivePttSessionManager.activePttSessions.collectAsStateWithLifecycle()
                val persistentPillState: PersistentSessionPillState? = remember(
                    isSuspendedNow,
                    isReturningDeviceFlagged,
                    incomingVoiceCallThread,
                    isLockScreenOpen,
                    currentViewedDmThreadId,
                    currentViewedRoomId,
                    activePrivateCallThreadId,
                    activePrivateCallPeerName,
                    activePrivateCallMicOn,
                    activePrivateCallSpeakerMuted,
                    activePrivateCallRemoteSpeaker,
                    activePrivateCallRemoteMutedNames,
                    isAnyPrivateVoiceCallActive,
                    isAnyPrivateCamActive,
                    isAnyPrivateSessionConnected,
                    activeSessionStartedAtMillis,
                    activeMinimizedRoom,
                    activeMinimizedRoomSpeaker,
                    pttActiveThreadId,
                    pttPeerName,
                    pttIsConnected,
                    pttIsConnecting,
                    pttIsReconnectingAudio,
                    privateCallIsReconnectingAudio,
                    isAnyAudioReconnecting,
                    pttIsTransmitting,
                    pttRemoteSpeakerName,
                    pttIsListenOnly,
                    pttSilentMode,
                    pttThreadDndActiveForMe,
                    pttVolumeDownEnabled,
                    alwaysPttThreadIds,
                    isSoloInActivePttSession,
                    pttActiveSessions,
                    allDirectThreads,
                    currentUserId
                ) {
                    if (isSuspendedNow || isReturningDeviceFlagged || incomingVoiceCallThread != null || isLockScreenOpen) {
                        null
                    } else {
                        val callTid = activePrivateCallThreadId
                        val hasLiveDmCall = !callTid.isNullOrBlank() && (
                            isAnyPrivateVoiceCallActive ||
                                isAnyPrivateCamActive ||
                                isAnyPrivateSessionConnected ||
                                privateCallIsReconnectingAudio
                            )
                        val minRoom = activeMinimizedRoom
                        val hasMinimizedRoom = minRoom != null && currentViewedRoomId != minRoom.roomId
                        val pttTid = pttActiveThreadId
                        val hasLivePtt = !pttTid.isNullOrBlank() &&
                            (pttIsConnected || pttIsConnecting || pttIsReconnectingAudio)

                        when {
                            hasLiveDmCall && callTid != null -> {
                                val matchedThread = allDirectThreads.firstOrNull { it.id == callTid }
                                val title = matchedThread?.let { t ->
                                    if (t.isGroup) t.displayTitle(currentUserId)
                                    else com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                                        context = context,
                                        friendUserId = t.otherUserId(currentUserId),
                                        fallbackName = t.otherName(currentUserId).ifBlank { activePrivateCallPeerName }
                                    )
                                }?.ifBlank { null } ?: activePrivateCallPeerName.ifBlank { "Active Call" }
                                val subtitle = when {
                                    privateCallIsReconnectingAudio ->
                                        "Reconnecting audio…"
                                    !activePrivateCallMicOn && isAnyPrivateCamActive ->
                                        "Video live · Mic muted"
                                    !activePrivateCallMicOn ->
                                        "Mic muted"
                                    !activePrivateCallRemoteSpeaker.isNullOrBlank() ->
                                        "$activePrivateCallRemoteSpeaker talking"
                                    isAnyPrivateCamActive && isAnyPrivateVoiceCallActive ->
                                        "Video & audio live"
                                    isAnyPrivateCamActive ->
                                        "Video live"
                                    else ->
                                        "Voice call live"
                                }
                                PersistentSessionPillState(
                                    kind = ActiveSessionPillKind.DM_CALL,
                                    title = title,
                                    subtitle = subtitle,
                                    isSpeakingOrLive = !activePrivateCallRemoteSpeaker.isNullOrBlank() ||
                                        activePrivateCallMicOn ||
                                        isAnyPrivateCamActive,
                                    isMuted = !activePrivateCallMicOn,
                                    isMicControl = true,
                                    isVideoActive = isAnyPrivateCamActive,
                                    startedAtMillis = activeSessionStartedAtMillis,
                                    targetRoute = dmRoute(callTid)
                                )
                            }
                            hasMinimizedRoom && minRoom != null -> {
                                val subtitle = when {
                                    isAnyAudioReconnecting ->
                                        "Reconnecting audio… · Tap to return"
                                    !activeMinimizedRoomSpeaker.isNullOrBlank() ->
                                        "$activeMinimizedRoomSpeaker talking · Tap to return"
                                    minRoom.isMicActive ->
                                        "Your mic is live · Tap to return"
                                    minRoom.isRoomAudioMuted ->
                                        "Room audio muted · Tap to return"
                                    else ->
                                        "Listening live · Tap to return"
                                }
                                PersistentSessionPillState(
                                    kind = ActiveSessionPillKind.LIVE_ROOM,
                                    title = minRoom.roomTitle.ifBlank { "Live Room" },
                                    subtitle = subtitle,
                                    isSpeakingOrLive = !activeMinimizedRoomSpeaker.isNullOrBlank() || minRoom.isMicActive,
                                    isMuted = if (minRoom.isMicActive) false else minRoom.isRoomAudioMuted,
                                    isMicControl = minRoom.isMicActive,
                                    isVideoActive = minRoom.isCamActive,
                                    startedAtMillis = minRoom.startedAtMillis,
                                    targetRoute = "room/${minRoom.roomId}"
                                )
                            }
                            hasLivePtt && pttTid != null -> {
                                val matchedThread = allDirectThreads.firstOrNull { it.id == pttTid }
                                val title = matchedThread?.let { t ->
                                    if (t.isGroup) t.displayTitle(currentUserId)
                                    else com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                                        context = context,
                                        friendUserId = t.otherUserId(currentUserId),
                                        fallbackName = t.otherName(currentUserId).ifBlank { pttPeerName }
                                    )
                                }?.ifBlank { null } ?: pttPeerName.ifBlank { "PTT Live" }
                                val effectivePttMuted = pttSilentMode || pttThreadDndActiveForMe
                                val secondarySpeakingSession = pttActiveSessions.firstOrNull {
                                    !it.isPrimary && !it.remoteSpeakerName.isNullOrBlank()
                                }
                                val multiPttCount = pttActiveSessions.size
                                val isSoloAlwaysPtt = pttTid in alwaysPttThreadIds && isSoloInActivePttSession
                                val subtitle = when {
                                    pttIsReconnectingAudio -> "Reconnecting audio…"
                                    pttIsTransmitting -> "LIVE TRANSMITTING · Release to stop"
                                    !pttRemoteSpeakerName.isNullOrBlank() ->
                                        "$pttRemoteSpeakerName talking · ${if (!pttVolumeDownEnabled && !pttIsListenOnly) "Hold to talk" else "Tap to open"}"
                                    secondarySpeakingSession != null ->
                                        "${secondarySpeakingSession.remoteSpeakerName} talking (${secondarySpeakingSession.peerName})"
                                    isSoloAlwaysPtt -> "Always PTT · Standby (alone) · Vol- released"
                                    effectivePttMuted ->
                                        "Muted · Voice-to-Text only · ${if (!pttVolumeDownEnabled && !pttIsListenOnly) "Hold to talk" else "Tap to open"}"
                                    pttIsListenOnly -> "Listening live · Tap to open"
                                    multiPttCount > 1 -> "Multi-PTT ($multiPttCount live) · Tap chip to switch"
                                    !pttVolumeDownEnabled -> "PTT Live · Hold to talk · Tap to open"
                                    else -> "PTT Live · Vol Down · Tap to open"
                                }
                                PersistentSessionPillState(
                                    kind = ActiveSessionPillKind.PTT_LIVE,
                                    title = title,
                                    subtitle = subtitle,
                                    isSpeakingOrLive = pttIsTransmitting ||
                                        !pttRemoteSpeakerName.isNullOrBlank() ||
                                        secondarySpeakingSession != null,
                                    isMuted = effectivePttMuted,
                                    isMicControl = false,
                                    isTransmitting = pttIsTransmitting,
                                    isVideoActive = false,
                                    startedAtMillis = 0L,
                                    targetRoute = dmRoute(pttTid),
                                    badgeLabel = if (multiPttCount > 1) "$multiPttCount PTT ⇄" else null
                                )
                            }
                            else -> null
                        }
                    }
                }
                val activeSessionRepo = remember(firestoreDatabaseId) {
                    VoxStageRepository(resolveFirestoreInstance(context, firestoreDatabaseId))
                }
                PersistentActiveSessionPill(
                    state = persistentPillState,
                    onReturnToSession = {
                        val currentPill = persistentPillState ?: return@PersistentActiveSessionPill
                        if (currentPill.kind == ActiveSessionPillKind.PTT_LIVE &&
                            !pttActiveThreadId.isNullOrBlank() &&
                            currentViewedDmThreadId == pttActiveThreadId
                        ) {
                            return@PersistentActiveSessionPill
                        }
                        if (currentPill.kind == ActiveSessionPillKind.DM_CALL &&
                            !activePrivateCallThreadId.isNullOrBlank() &&
                            currentViewedDmThreadId == activePrivateCallThreadId
                        ) {
                            return@PersistentActiveSessionPill
                        }
                        navController.navigate(currentPill.targetRoute) {
                            launchSingleTop = true
                        }
                    },
                    onToggleMute = {
                        val currentPill = persistentPillState ?: return@PersistentActiveSessionPill
                        when (currentPill.kind) {
                            ActiveSessionPillKind.DM_CALL -> {
                                val callTid = activePrivateCallThreadId ?: return@PersistentActiveSessionPill
                                val nextMic = !activePrivateCallMicOn
                                scope.launch {
                                    PrivateVoiceCallSessionManager.setMicEnabled(
                                        context = context,
                                        threadId = callTid,
                                        peerName = activePrivateCallPeerName.ifBlank { currentPill.title },
                                        enabled = nextMic,
                                        markExplicitVoiceCall = false
                                    )
                                    snackbarHostState.showTopMessage(
                                        if (nextMic) "Mic unmuted — others notified." else "Mic muted — others notified."
                                    )
                                }
                            }
                            ActiveSessionPillKind.LIVE_ROOM -> {
                                ActiveRoomSessionManager.toggleQuickMute(activeSessionRepo)
                            }
                            ActiveSessionPillKind.PTT_LIVE -> {
                                val nextMuted = !(pttSilentMode || pttThreadDndActiveForMe)
                                LivePttSessionManager.setPttSilentMode(context, nextMuted)
                            }
                        }
                    },
                    onToggleVideo = if (persistentPillState?.kind == ActiveSessionPillKind.DM_CALL) {
                        {
                            val callTid = activePrivateCallThreadId
                            if (!callTid.isNullOrBlank()) {
                                if (isAnyPrivateCamActive) {
                                    // Toggling the video icon ends my video while keeping voice audio active if audio is running
                                    GlobalFloatingVideoManager.clearFloatingStateOnly(callTid)
                                    mainViewModel.setDirectThreadVideoBroadcast(callTid, broadcasting = false)
                                    scope.launch {
                                        PrivateVoiceCallSessionManager.setCameraEnabled(
                                            context = context,
                                            threadId = callTid,
                                            enabled = false
                                        )
                                        val keepVoiceAlive = PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
                                            PrivateVoiceCallSessionManager.isExplicitVoiceCall.value ||
                                            PrivateVoiceCallSessionManager.isMicActive.value
                                        if (!keepVoiceAlive) {
                                            PrivateVoiceCallSessionManager.endCallForThread(context, callTid)
                                            snackbarHostState.showTopMessage("Your video ended.")
                                        } else {
                                            snackbarHostState.showTopMessage("Your video ended — voice audio is still live.")
                                        }
                                    }
                                } else {
                                    val hasCamPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCamPerm) {
                                        scope.launch {
                                            val ok = PrivateVoiceCallSessionManager.setCameraEnabled(
                                                context = context,
                                                threadId = callTid,
                                                enabled = true
                                            )
                                            if (ok) {
                                                mainViewModel.setDirectThreadVideoBroadcast(callTid, broadcasting = true)
                                                snackbarHostState.showTopMessage("Your video is live.")
                                            } else {
                                                snackbarHostState.showTopMessage("Could not turn camera on right now.")
                                            }
                                        }
                                    } else {
                                        navController.navigate(dmRoute(callTid)) {
                                            launchSingleTop = true
                                        }
                                        scope.launch {
                                            snackbarHostState.showTopMessage("Open chat to grant Camera permission.")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        null
                    },
                    onEndSession = {
                        val currentPill = persistentPillState ?: return@PersistentActiveSessionPill
                        when (currentPill.kind) {
                            ActiveSessionPillKind.DM_CALL -> {
                                val callTid = activePrivateCallThreadId ?: return@PersistentActiveSessionPill
                                CallRingtoneEngine.stopAll()
                                GlobalFloatingVideoManager.clearFloatingStateOnly(callTid)
                                mainViewModel.setDirectThreadVideoBroadcast(callTid, broadcasting = false)
                                val matchedThread = allDirectThreads.firstOrNull { it.id == callTid }
                                if (matchedThread != null && !matchedThread.voxOfficial) {
                                    mainViewModel.endVoiceCallSignal(
                                        thread = matchedThread,
                                        forceEndSession = !matchedThread.isGroup
                                    )
                                }
                                PrivateVoiceCallSessionManager.endCallForThread(context, callTid)
                                scope.launch {
                                    snackbarHostState.showTopMessage(
                                        if (currentPill.isVideoActive) "Video & audio ended."
                                        else "Call ended."
                                    )
                                }
                            }
                            ActiveSessionPillKind.LIVE_ROOM -> {
                                ActiveRoomSessionManager.leaveMinimizedRoom(context, activeSessionRepo)
                                scope.launch {
                                    snackbarHostState.showTopMessage("Left live room.")
                                }
                            }
                            ActiveSessionPillKind.PTT_LIVE -> {
                                val pttTid = pttActiveThreadId ?: return@PersistentActiveSessionPill
                                LivePttSessionManager.endPttSessionAndDisableInThread(
                                    context = context,
                                    threadId = pttTid,
                                    disconnectAllDmThreads = false,
                                    notifyDmUsers = true
                                )
                                scope.launch {
                                    snackbarHostState.showTopMessage("PTT stream ended.")
                                }
                            }
                        }
                    },
                    allowHoldToTransmit = persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE &&
                        !pttVolumeDownEnabled &&
                        !pttIsListenOnly,
                    onHoldToTransmitChanged = { tx ->
                        val pttTid = pttActiveThreadId
                        if (!pttTid.isNullOrBlank()) {
                            LivePttSessionManager.setTransmitting(
                                context = context,
                                transmitting = tx,
                                threadId = pttTid,
                                peerName = pttPeerName,
                                keepListeningIfNotReady = !tx
                            )
                        }
                    },
                    showSpeakerToggle = persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE ||
                        persistentPillState?.kind == ActiveSessionPillKind.DM_CALL,
                    isSpeakerMuted = activePrivateCallSpeakerMuted,
                    onToggleSpeakerMute = if (persistentPillState?.kind == ActiveSessionPillKind.DM_CALL) {
                        {
                            val muted = PrivateVoiceCallSessionManager.toggleCallSpeakerMute(context)
                            scope.launch {
                                snackbarHostState.showTopMessage(
                                    if (muted) "Call muted — others notified." else "Call unmuted — others notified."
                                )
                            }
                        }
                    } else {
                        null
                    },
                    onCycleAudioRoute = { routeLabel ->
                        scope.launch {
                            snackbarHostState.showTopMessage("Audio output: $routeLabel")
                        }
                    },
                    showOpenFloatingPttButton = persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE &&
                        !pttIsListenOnly,
                    isFloatingPttOpen = !pttVolumeDownEnabled &&
                        pttFloatingEnabled &&
                        pttFloatingDockedThreadId != pttActiveThreadId,
                    onOpenFloatingPtt = {
                        LivePttSessionManager.openFloatingPttAndDisableVolumeDown(context)
                    },
                    onAddUser = when (persistentPillState?.kind) {
                        ActiveSessionPillKind.PTT_LIVE -> {
                            {
                                val pttTid = pttActiveThreadId
                                val matched = if (!pttTid.isNullOrBlank()) {
                                    allDirectThreads.firstOrNull {
                                        it.id == pttTid && !it.voxOfficial && !it.hasAnyBlock()
                                    }
                                } else {
                                    null
                                }
                                if (matched != null) {
                                    addUserToPttThreadTarget = matched
                                } else {
                                    scope.launch {
                                        snackbarHostState.showTopMessage("Unable to add users to this PTT session.")
                                    }
                                }
                            }
                        }
                        ActiveSessionPillKind.DM_CALL -> {
                            {
                                val callTid = activePrivateCallThreadId
                                val matched = if (!callTid.isNullOrBlank()) {
                                    allDirectThreads.firstOrNull {
                                        it.id == callTid && !it.voxOfficial && !it.hasAnyBlock()
                                    }
                                } else {
                                    null
                                }
                                if (matched != null) {
                                    addUserToVoiceCallThreadTarget = matched
                                } else {
                                    scope.launch {
                                        snackbarHostState.showTopMessage("Unable to add users to this call.")
                                    }
                                }
                            }
                        }
                        else -> null
                    },
                    onBadgeClick = if (persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE && pttActiveSessions.size > 1) {
                        {
                            val nextPeer = LivePttSessionManager.cycleActivePttSession(context)
                            if (!nextPeer.isNullOrBlank()) {
                                scope.launch {
                                    snackbarHostState.showTopMessage("PTT focus switched to $nextPeer (${pttActiveSessions.size} active)")
                                }
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxSize()
                )

                val ownerInvisibleMonitor by LivePttSessionManager.ownerInvisibleMonitorState.collectAsStateWithLifecycle()
                val canMonitorPttInvisibly = realStaffCapabilities.isAdmin
                LaunchedEffect(canMonitorPttInvisibly, currentUserId) {
                    if (!canMonitorPttInvisibly || currentUserId.isBlank()) {
                        LivePttSessionManager.stopOwnerInvisiblePttListenIn()
                    }
                }
                OwnerInvisiblePttListenBar(
                    monitorState = if (canMonitorPttInvisibly && !isLockScreenOpen) ownerInvisibleMonitor else null,
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                com.example.ui.components.ReconnectingAudioPill(
                    visible = isAnyAudioReconnecting && !isLockScreenOpen,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 10.dp)
                )

                val latestViewedDmForVttToast by rememberUpdatedState(currentViewedDmThreadId)
                val latestThreadsForVttToast by rememberUpdatedState(allDirectThreads)
                val latestPinnedPeerForVttToast by rememberUpdatedState(pttVolumeDownVttTargetPeerName)
                LaunchedEffect(currentUserId) {
                    PrivateVoiceCallSessionManager.remoteMuteNoticeEvents.collect { notice ->
                        snackbarHostState.showTopMessage(notice)
                    }
                }
                LaunchedEffect(currentUserId) {
                    LivePttSessionManager.vttMessageSentEvents.collect { (sentThreadId, spokenText) ->
                        if (sentThreadId.isNotBlank() && latestViewedDmForVttToast != sentThreadId) {
                            val matched = latestThreadsForVttToast.firstOrNull { it.id == sentThreadId }
                            val peerLabel = matched?.let { t ->
                                if (t.isGroup) t.displayTitle(currentUserId)
                                else com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                                    context = context,
                                    friendUserId = t.otherUserId(currentUserId),
                                    fallbackName = t.otherName(currentUserId).ifBlank { latestPinnedPeerForVttToast }
                                )
                            }?.ifBlank { null } ?: latestPinnedPeerForVttToast.ifBlank { "DM" }
                            snackbarHostState.showTopMessage("Sent to $peerLabel: \"$spokenText\"")
                        }
                    }
                }

                LaunchedEffect(currentUserId) {
                    LivePttSessionManager.voiceNoteSentEvents.collect { (targetLabel, durationSec) ->
                        val m = durationSec / 60
                        val s = durationSec % 60
                        val durStr = "$m:${s.toString().padStart(2, '0')}"
                        snackbarHostState.showTopMessage("Voice note ($durStr) sent to $targetLabel")
                    }
                }
                LaunchedEffect(currentUserId) {
                    LivePttSessionManager.voiceNoteErrorEvents.collect { errMsg ->
                        if (errMsg.isNotBlank()) {
                            snackbarHostState.showTopMessage(errMsg)
                        }
                    }
                }

                val isAnyLiveVoiceOrPttForVttPill = isAnyPrivateVoiceCallActive ||
                    isAnyPrivateCamActive ||
                    isAnyPrivateSessionConnected ||
                    pttIsConnected ||
                    pttIsConnecting ||
                    userOptedInPttThreadIds.isNotEmpty() ||
                    LivePttSessionManager.hasActiveLivePttSession() ||
                    LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()
                LaunchedEffect(isAnyLiveVoiceOrPttForVttPill) {
                    if (isAnyLiveVoiceOrPttForVttPill) {
                        LivePttSessionManager.clearVolumeDownVttTarget()
                        LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                        LivePttSessionManager.cancelVolumeDownVoiceNote()
                    }
                }
                val activePinnedVttTid = if (!isAnyLiveVoiceOrPttForVttPill) {
                    pttVolumeDownVttTargetThreadId?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val isListeningOffDmVtt = !isAnyLiveVoiceOrPttForVttPill &&
                    ((pttIsTransmitting && pttIsVoiceToTextOnly) || pttIsVttFinalizing) &&
                    !pttVttTargetThreadId.isNullOrBlank() &&
                    !pttVttTargetThreadId.orEmpty().startsWith(LivePttSessionManager.CUSTOM_VTT_KEY_PREFIX) &&
                    currentViewedDmThreadId != pttVttTargetThreadId
                val pillVttTid = if (isListeningOffDmVtt) pttVttTargetThreadId else activePinnedVttTid
                val pillVttMatchedThread = remember(pillVttTid, allDirectThreads) {
                    if (pillVttTid.isNullOrBlank()) null else allDirectThreads.firstOrNull { it.id == pillVttTid }
                }
                val pillVttPeerLabel = remember(pillVttMatchedThread, pttVolumeDownVttTargetPeerName, currentUserId) {
                    pillVttMatchedThread?.let { t ->
                        if (t.isGroup) t.displayTitle(currentUserId)
                        else com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                            context = context,
                            friendUserId = t.otherUserId(currentUserId),
                            fallbackName = t.otherName(currentUserId).ifBlank { pttVolumeDownVttTargetPeerName }
                        )
                    }?.ifBlank { null } ?: pttVolumeDownVttTargetPeerName.ifBlank { "Private Chat" }
                }
                val showGlobalVolVttPill = !isSuspendedNow &&
                    !isReturningDeviceFlagged &&
                    incomingVoiceCallThread == null &&
                    !isLockScreenOpen &&
                    persistentPillState == null &&
                    !pillVttTid.isNullOrBlank() &&
                    currentViewedDmThreadId != pillVttTid &&
                    (isListeningOffDmVtt || !pttVolVttBannerHidden)
                com.example.ui.components.VolumeDownVttTargetPill(
                    visible = showGlobalVolVttPill,
                    peerName = pillVttPeerLabel,
                    isListening = isListeningOffDmVtt && pttIsTransmitting && pttIsVoiceToTextOnly,
                    isFinalizing = isListeningOffDmVtt && pttIsVttFinalizing,
                    isSpeechReady = pttIsSpeechReady,
                    liveTranscript = pttLiveTranscript,
                    bottomPadding = if (currentViewedDmThreadId == null && currentViewedRoomId == null) 84.dp else 72.dp,
                    onOpenTargetDm = {
                        val tid = pillVttTid
                        if (!tid.isNullOrBlank()) {
                            navController.navigate(dmRoute(tid)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onSendNow = {
                        val tid = pillVttTid ?: return@VolumeDownVttTargetPill
                        LivePttSessionManager.setTransmitting(
                            context = context,
                            transmitting = false,
                            threadId = tid,
                            peerName = pillVttPeerLabel,
                            forceVoiceToTextOnly = true,
                            keepListeningIfNotReady = false
                        )
                    },
                    onCancelListening = {
                        LivePttSessionManager.cancelPttSpeechCapture()
                    },
                    onHideBanner = {
                        LivePttSessionManager.setVolVttBannerHidden(context, true)
                        android.widget.Toast.makeText(
                            context,
                            "Vol- VTT banner hidden — Vol Down still replies to $pillVttPeerLabel (long-press DM to show)",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    onClearTarget = {
                        LivePttSessionManager.clearVolumeDownVttTarget()
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                val activePinnedVoiceNoteTid = if (!isAnyLiveVoiceOrPttForVttPill) {
                    pttVolumeDownVoiceNoteTargetThreadId?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val isActivelyCapturingVolVoiceNote = isRecordingVolVoiceNote || isSendingVolVoiceNote
                val pillVoiceNoteMatchedThread = remember(activePinnedVoiceNoteTid, allDirectThreads) {
                    if (activePinnedVoiceNoteTid.isNullOrBlank()) null else allDirectThreads.firstOrNull { it.id == activePinnedVoiceNoteTid }
                }
                val pillVoiceNotePeerLabel = remember(
                    isActivelyCapturingVolVoiceNote,
                    volVoiceNoteTargetLabel,
                    pillVoiceNoteMatchedThread,
                    pttVolumeDownVoiceNoteTargetPeerName,
                    currentUserId
                ) {
                    if (isActivelyCapturingVolVoiceNote && volVoiceNoteTargetLabel.isNotBlank()) {
                        volVoiceNoteTargetLabel
                    } else {
                        pillVoiceNoteMatchedThread?.let { t ->
                            if (t.isGroup) t.displayTitle(currentUserId)
                            else com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                                context = context,
                                friendUserId = t.otherUserId(currentUserId),
                                fallbackName = t.otherName(currentUserId).ifBlank { pttVolumeDownVoiceNoteTargetPeerName }
                            )
                        }?.ifBlank { null } ?: pttVolumeDownVoiceNoteTargetPeerName.ifBlank { "Private Chat" }
                    }
                }
                val showGlobalVolVoiceNotePill = !isSuspendedNow &&
                    !isReturningDeviceFlagged &&
                    incomingVoiceCallThread == null &&
                    !isLockScreenOpen &&
                    persistentPillState == null &&
                    (isActivelyCapturingVolVoiceNote ||
                        (!activePinnedVoiceNoteTid.isNullOrBlank() &&
                            currentViewedDmThreadId != activePinnedVoiceNoteTid &&
                            !pttVolVoiceNoteBannerHidden))
                val maxVoiceNoteSec by LivePttSessionManager.maxVoiceNoteSeconds.collectAsStateWithLifecycle()
                com.example.ui.components.VolumeDownVoiceNoteTargetPill(
                    visible = showGlobalVolVoiceNotePill,
                    peerName = pillVoiceNotePeerLabel,
                    isRecording = isRecordingVolVoiceNote,
                    isSending = isSendingVolVoiceNote,
                    elapsedSec = volVoiceNoteElapsedSec,
                    maxDurationSec = maxVoiceNoteSec,
                    bottomPadding = if (currentViewedDmThreadId == null && currentViewedRoomId == null) 84.dp else 72.dp,
                    onOpenTargetDm = if (!activePinnedVoiceNoteTid.isNullOrBlank()) {
                        {
                            navController.navigate(dmRoute(activePinnedVoiceNoteTid)) {
                                launchSingleTop = true
                            }
                        }
                    } else null,
                    onSendNow = {
                        LivePttSessionManager.stopAndSendVolumeDownVoiceNote(context)
                    },
                    onCancelRecording = {
                        LivePttSessionManager.cancelVolumeDownVoiceNote()
                    },
                    onHideBanner = if (!activePinnedVoiceNoteTid.isNullOrBlank()) {
                        {
                            LivePttSessionManager.setVolVoiceNoteBannerHidden(context, true)
                            android.widget.Toast.makeText(
                                context,
                                "Vol- Voice Notes banner hidden — Vol Down still sends voice notes to $pillVoiceNotePeerLabel (long-press DM to show)",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else null,
                    onClearTarget = if (!activePinnedVoiceNoteTid.isNullOrBlank()) {
                        {
                            LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                        }
                    } else null,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                var activeVolVttIncomingBanner by remember(currentUserId) {
                    mutableStateOf<com.example.notifications.VolVttIncomingDmBannerEvent?>(null)
                }
                val bannerVoicePlayer = remember(context) {
                    com.example.media.VoiceNotePlayer(context.applicationContext)
                }
                DisposableEffect(bannerVoicePlayer) {
                    onDispose { bannerVoicePlayer.release() }
                }
                val bannerPlaybackScope = rememberCoroutineScope()
                val bannerPlayingVoiceId by bannerVoicePlayer.playingMessageId.collectAsStateWithLifecycle()
                val bannerVoiceProgress by bannerVoicePlayer.progressFraction.collectAsStateWithLifecycle()
                var isBannerVoiceNoteLoading by remember(currentUserId) { mutableStateOf(false) }
                var pendingAutoPlayBannerMsgKey by remember(currentUserId) { mutableStateOf<String?>(null) }

                fun startOrToggleBannerVoiceNote(event: com.example.notifications.VolVttIncomingDmBannerEvent) {
                    val playId = event.voiceNoteMessageId.ifBlank { event.messageKey }
                    if (bannerVoicePlayer.playingMessageId.value == playId) {
                        bannerVoicePlayer.stop()
                        pendingAutoPlayBannerMsgKey = null
                        isBannerVoiceNoteLoading = false
                        return
                    }
                    if (event.hasPlayableVoiceNote()) {
                        isBannerVoiceNoteLoading = false
                        pendingAutoPlayBannerMsgKey = null
                        if (currentUserId.isNotBlank() && event.senderUserId != currentUserId) {
                            com.example.media.PttReplayPrefs.markClipHeard(context, currentUserId, playId)
                        }
                        bannerVoicePlayer.togglePlay(
                            messageId = playId,
                            audioBase64 = event.voiceNoteAudioBase64,
                            scope = bannerPlaybackScope,
                            onError = { err ->
                                android.widget.Toast.makeText(
                                    context,
                                    err,
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    } else {
                        isBannerVoiceNoteLoading = true
                        pendingAutoPlayBannerMsgKey = event.messageKey
                        DirectMessageNotificationHelper.fetchLatestVoiceNoteForBanner(
                            context = context,
                            threadId = event.threadId,
                            expectedSenderId = event.senderUserId
                        ) { msgId, audioB64, durSec ->
                            isBannerVoiceNoteLoading = false
                            val currentBanner = activeVolVttIncomingBanner
                            if (currentBanner == null || currentBanner.messageKey != event.messageKey) {
                                pendingAutoPlayBannerMsgKey = null
                                return@fetchLatestVoiceNoteForBanner
                            }
                            if (audioB64.isNotBlank()) {
                                val resolvedId = msgId.ifBlank { currentBanner.messageKey }
                                val enriched = currentBanner.copy(
                                    isVoiceNoteMessage = true,
                                    voiceNoteMessageId = resolvedId,
                                    voiceNoteAudioBase64 = audioB64,
                                    voiceNoteDurationSec = if (durSec > 0L) durSec else currentBanner.voiceNoteDurationSec
                                )
                                activeVolVttIncomingBanner = enriched
                                if (pendingAutoPlayBannerMsgKey == enriched.messageKey) {
                                    pendingAutoPlayBannerMsgKey = null
                                    if (currentUserId.isNotBlank() && enriched.senderUserId != currentUserId) {
                                        com.example.media.PttReplayPrefs.markClipHeard(context, currentUserId, resolvedId)
                                    }
                                    bannerVoicePlayer.togglePlay(
                                        messageId = resolvedId,
                                        audioBase64 = audioB64,
                                        scope = bannerPlaybackScope,
                                        onError = { err ->
                                            android.widget.Toast.makeText(
                                                context,
                                                err,
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                            } else {
                                pendingAutoPlayBannerMsgKey = null
                                android.widget.Toast.makeText(
                                    context,
                                    "Voice note audio unavailable — tap banner to open DM",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }

                val latestLiveVoiceOrPttForBanner by rememberUpdatedState(isAnyLiveVoiceOrPttForVttPill)
                val latestPinnedVttTidForBanner by rememberUpdatedState(activePinnedVttTid)
                val latestPinnedVoiceNoteTidForBanner by rememberUpdatedState(activePinnedVoiceNoteTid)
                val latestLockScreenOpenForBanner by rememberUpdatedState(isLockScreenOpen)
                LaunchedEffect(currentUserId) {
                    DirectMessageNotificationHelper.volVttIncomingDmBannerEvents.collect { event ->
                        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        val screenOnAndUnlocked = pm?.isInteractive != false && km?.isKeyguardLocked != true
                        val matchesPinnedTarget =
                            latestPinnedVttTidForBanner == event.threadId ||
                                latestPinnedVoiceNoteTidForBanner == event.threadId
                        if (screenOnAndUnlocked &&
                            !latestLiveVoiceOrPttForBanner &&
                            !latestLockScreenOpenForBanner &&
                            matchesPinnedTarget &&
                            latestViewedDmForVttToast != event.threadId
                        ) {
                            val previous = activeVolVttIncomingBanner
                            val isSameMessageEnrichment = previous != null &&
                                previous.messageKey == event.messageKey &&
                                previous.threadId == event.threadId
                            if (!isSameMessageEnrichment) {
                                bannerVoicePlayer.stop()
                                isBannerVoiceNoteLoading = false
                                pendingAutoPlayBannerMsgKey = null
                            }
                            activeVolVttIncomingBanner = event
                            if (isSameMessageEnrichment &&
                                event.hasPlayableVoiceNote() &&
                                pendingAutoPlayBannerMsgKey == event.messageKey
                            ) {
                                startOrToggleBannerVoiceNote(event)
                            }
                        }
                    }
                }
                val activeBannerPlayId = activeVolVttIncomingBanner?.let { b ->
                    b.voiceNoteMessageId.ifBlank { b.messageKey }
                }
                val isBannerVoiceNotePlaying =
                    !activeBannerPlayId.isNullOrBlank() && bannerPlayingVoiceId == activeBannerPlayId
                LaunchedEffect(
                    activeVolVttIncomingBanner?.messageKey,
                    activeVolVttIncomingBanner?.timestampMillis,
                    isBannerVoiceNotePlaying,
                    isBannerVoiceNoteLoading
                ) {
                    if (activeVolVttIncomingBanner != null &&
                        !isBannerVoiceNotePlaying &&
                        !isBannerVoiceNoteLoading
                    ) {
                        delay(8_000L)
                        bannerVoicePlayer.stop()
                        pendingAutoPlayBannerMsgKey = null
                        activeVolVttIncomingBanner = null
                    }
                }
                LaunchedEffect(
                    currentViewedDmThreadId,
                    isAnyLiveVoiceOrPttForVttPill,
                    activePinnedVttTid,
                    activePinnedVoiceNoteTid,
                    isLockScreenOpen
                ) {
                    val banner = activeVolVttIncomingBanner ?: return@LaunchedEffect
                    val matchesPinnedTarget =
                        (!activePinnedVttTid.isNullOrBlank() && activePinnedVttTid == banner.threadId) ||
                            (!activePinnedVoiceNoteTid.isNullOrBlank() && activePinnedVoiceNoteTid == banner.threadId)
                    if (isAnyLiveVoiceOrPttForVttPill ||
                        isLockScreenOpen ||
                        !matchesPinnedTarget ||
                        currentViewedDmThreadId == banner.threadId
                    ) {
                        bannerVoicePlayer.stop()
                        isBannerVoiceNoteLoading = false
                        pendingAutoPlayBannerMsgKey = null
                        activeVolVttIncomingBanner = null
                    }
                }

                // In-app floating PTT bubble fallback when system overlay permission isn't granted yet
                val showInAppFloatingBubble = !canDrawSystemOverlay &&
                    !pttVolumeDownEnabled &&
                    !isLockScreenOpen &&
                    pttFloatingEnabled &&
                    !pttIsListenOnly &&
                    !pttActiveThreadId.isNullOrBlank() &&
                    (pttIsConnected || pttIsConnecting) &&
                    pttFloatingDockedThreadId != pttActiveThreadId
                if (showInAppFloatingBubble) {
                    val activeTid = pttActiveThreadId.orEmpty()
                    FloatingPttOverlayBubble(
                        peerName = pttPeerName.ifBlank { "Private Chat" },
                        isTransmitting = pttIsTransmitting,
                        remoteSpeakerName = pttRemoteSpeakerName,
                        onSetTransmitting = { tx ->
                            LivePttSessionManager.setTransmitting(
                                context = context,
                                transmitting = tx,
                                threadId = activeTid,
                                peerName = pttPeerName,
                                keepListeningIfNotReady = !tx
                            )
                        },
                        onOpenChat = {
                            if (activeTid.isNotBlank()) {
                                navController.navigate(dmRoute(activeTid)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onDismiss = {
                            LivePttSessionManager.closeFloatingPttAndReenableVolumeDown(context)
                        },
                        pttTheme = pttActiveTheme,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }

                // App-wide floating live video window (double-tap any live video over chat to float across the entire app)
                val globalFloatingVideo by GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
                val activeFloatingVideo = globalFloatingVideo
                if (activeFloatingVideo != null) {
                    val floatingRepo = remember(firestoreDatabaseId) {
                        VoxStageRepository(resolveFirestoreInstance(context, firestoreDatabaseId))
                    }
                    val dmLocalVideoTrack by PrivateVoiceCallSessionManager.localVideoTrack.collectAsStateWithLifecycle()
                    val dmRemoteVideoTracks by PrivateVoiceCallSessionManager.remoteVideoTracks.collectAsStateWithLifecycle()
                    val dmRemoteVideoStreams by PrivateVoiceCallSessionManager.remoteVideoStreams.collectAsStateWithLifecycle()
                    val dmMicActive by PrivateVoiceCallSessionManager.isMicActive.collectAsStateWithLifecycle()

                    val heldRoomMgr = remember(activeFloatingVideo.sourceType, activeFloatingVideo.sourceId) {
                        if (activeFloatingVideo.sourceType == FloatingVideoSourceType.ROOM) {
                            GlobalFloatingVideoManager.currentRoomManagerFor(activeFloatingVideo.sourceId)
                        } else {
                            null
                        }
                    }
                    val emptyLocalTrackFlow = remember { MutableStateFlow<io.livekit.android.room.track.LocalVideoTrack?>(null) }
                    val emptyRemoteTrackMapFlow = remember { MutableStateFlow<Map<String, io.livekit.android.room.track.RemoteVideoTrack>>(emptyMap()) }
                    val emptyRemoteStreamsFlow = remember { MutableStateFlow<List<com.example.media.RemoteVideoStream>>(emptyList()) }
                    val roomLocalVideoTrack by (heldRoomMgr?.localVideoTrack ?: emptyLocalTrackFlow).collectAsStateWithLifecycle()
                    val roomRemoteVideoTracks by (heldRoomMgr?.remoteVideoTracks ?: emptyRemoteTrackMapFlow).collectAsStateWithLifecycle()
                    val roomRemoteVideoStreams by (heldRoomMgr?.remoteVideoStreams ?: emptyRemoteStreamsFlow).collectAsStateWithLifecycle()

                    val liveKitRoom = remember(activeFloatingVideo.sourceType, activeFloatingVideo.sourceId, heldRoomMgr) {
                        GlobalFloatingVideoManager.resolveLiveKitRoom(context, activeFloatingVideo)
                    }
                    val currentLocalTrack = when (activeFloatingVideo.sourceType) {
                        FloatingVideoSourceType.DM -> dmLocalVideoTrack
                        FloatingVideoSourceType.ROOM -> roomLocalVideoTrack
                    }

                    if (liveKitRoom != null) {
                        val rawFloatingEntries = activeFloatingVideo.effectiveEntries()
                        val allowSingleRemoteFallback = rawFloatingEntries.count { !it.isSelf } <= 1
                        val floatingEntries = rawFloatingEntries.map { camEntry ->
                            val matchedRemoteTrack = if (camEntry.isSelf) {
                                null
                            } else {
                                when (activeFloatingVideo.sourceType) {
                                    FloatingVideoSourceType.DM -> GlobalFloatingVideoManager.matchRemoteVideoTrackForEntry(
                                        entry = camEntry,
                                        viewerUserId = activeFloatingVideo.viewerUserId,
                                        sourceType = FloatingVideoSourceType.DM,
                                        remoteTracks = dmRemoteVideoTracks,
                                        remoteStreams = dmRemoteVideoStreams,
                                        allowSingleFallback = allowSingleRemoteFallback
                                    )
                                    FloatingVideoSourceType.ROOM -> GlobalFloatingVideoManager.matchRemoteVideoTrackForEntry(
                                        entry = camEntry,
                                        viewerUserId = activeFloatingVideo.viewerUserId,
                                        sourceType = FloatingVideoSourceType.ROOM,
                                        remoteTracks = roomRemoteVideoTracks,
                                        remoteStreams = roomRemoteVideoStreams,
                                        allowSingleFallback = allowSingleRemoteFallback
                                    )
                                }
                            }
                            RoomVideoStreamEntry(
                                userId = camEntry.userId,
                                displayName = camEntry.displayName,
                                avatarColorHex = camEntry.avatarColorHex,
                                staffTier = camEntry.staffTier,
                                isSelf = camEntry.isSelf,
                                mirror = camEntry.isSelf && activeFloatingVideo.useFrontCamera,
                                localTrack = if (camEntry.isSelf) currentLocalTrack else null,
                                remoteTrack = matchedRemoteTrack,
                                isMicActive = if (activeFloatingVideo.sourceType == FloatingVideoSourceType.DM) dmMicActive else false
                            )
                        }
                        val selfPipEntry = if (floatingEntries.size == 1 && !floatingEntries.first().isSelf && currentLocalTrack != null) {
                            RoomVideoStreamEntry(
                                userId = currentUserId,
                                displayName = userProfile?.displayName ?: "You",
                                avatarColorHex = userProfile?.avatarColorHex ?: "#0088FF",
                                staffTier = staffCapabilities.tier,
                                isSelf = true,
                                mirror = activeFloatingVideo.useFrontCamera,
                                localTrack = currentLocalTrack,
                                isMicActive = dmMicActive
                            )
                        } else {
                            null
                        }
                        val resolvedVisibleRoute = when (currentRoute) {
                            ROUTE_ROOM -> backStackEntry?.arguments?.getString("roomId")?.let { "room/$it" } ?: currentRoute
                            ROUTE_DM -> backStackEntry?.arguments?.getString("threadId")?.let { "dm/$it" } ?: currentRoute
                            else -> currentRoute
                        }

                        if (floatingEntries.isNotEmpty()) {
                            if (isInPipMode) {
                                PipFullBleedFloatingVideoOverlay(
                                    entries = floatingEntries,
                                    liveKitRoom = liveKitRoom,
                                    selfPreviewEntry = selfPipEntry,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                com.example.ui.components.FloatingResizableMultiCameraWindow(
                                    entries = floatingEntries,
                                    windowKey = "${activeFloatingVideo.sourceType.name}_${activeFloatingVideo.sourceId}",
                                    liveKitRoom = liveKitRoom,
                                    liveAmplitude = 0.45f,
                                    selfPreviewEntry = selfPipEntry,
                                    onFlipCamera = { GlobalFloatingVideoManager.flipCamera(context) },
                                    onDockBackToStage = {
                                        GlobalFloatingVideoManager.dockBackToChat { targetRoute ->
                                            navController.navigate(targetRoute) {
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onRemoveCamera = { removedUid ->
                                        GlobalFloatingVideoManager.removeCameraAndCleanupIfNeeded(
                                            context = context,
                                            repository = floatingRepo,
                                            currentlyVisibleRoute = resolvedVisibleRoute,
                                            sourceId = activeFloatingVideo.sourceId,
                                            userId = removedUid
                                        )
                                    },
                                    onClose = {
                                        GlobalFloatingVideoManager.closeFloatingAndEndFeed(
                                            context = context,
                                            repository = floatingRepo,
                                            currentlyVisibleRoute = resolvedVisibleRoute
                                        )
                                    },
                                    onFloatOverOtherApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        onEnterPipMode
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Close Floating PTT Confirmation Dialog (End PTT Stream vs Keep Open & Dock Circle in DM)
                val closePttPrompt = pendingFloatingClosePrompt
                if (closePttPrompt != null) {
                    AlertDialog(
                        onDismissRequest = { LivePttSessionManager.dismissFloatingPttClosePrompt() },
                        modifier = Modifier.testTag("floating_ptt_close_confirm_dialog"),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = LiveCoral,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        title = { Text("Close PTT Stream?") },
                        text = {
                            Text(
                                text = "Do you want to end the live Push-to-Talk stream with ${closePttPrompt.peerName}, or keep it open with a circle PTT button inside the Private DM? (Double-tap the circle button anytime to reopen floating PTT.)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    LivePttSessionManager.endPttSessionAndDisableInThread(
                                        context = context,
                                        threadId = closePttPrompt.threadId,
                                        disconnectAllDmThreads = true,
                                        notifyDmUsers = true
                                    )
                                    scope.launch {
                                        snackbarHostState.showTopMessage("Push-to-Talk stream ended.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiveCoral,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("floating_ptt_confirm_end_button")
                            ) {
                                Text("Yes, End PTT")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    LivePttSessionManager.dockFloatingPttToDm(context, closePttPrompt.threadId)
                                    scope.launch {
                                        snackbarHostState.showTopMessage(
                                            "PTT stays open — circle PTT button docked in Private DM. Double-tap it to reopen floating PTT."
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("floating_ptt_confirm_keep_button")
                            ) {
                                Text("No, Keep Open")
                            }
                        }
                    )
                }

                // Always PTT Session Conflict Confirmation Dialog (when user is already in a PTT, Voice Call, or Video session)
                val alwaysPttConflict = pendingAlwaysPttConflictPrompt
                if (alwaysPttConflict != null) {
                    AlertDialog(
                        onDismissRequest = { pendingAlwaysPttConflictPrompt = null },
                        modifier = Modifier.testTag("always_ptt_session_conflict_dialog"),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = SafetyEmerald,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        title = { Text("Always PTT · Switch Session?") },
                        text = {
                            val intro = if (alwaysPttConflict.thread.isGroup) {
                                "${alwaysPttConflict.triggerUserName} in ${alwaysPttConflict.threadTitle} just hit PTT Live."
                            } else {
                                "${alwaysPttConflict.threadTitle} just hit PTT Live."
                            }
                            Text(
                                text = "$intro You are currently in ${alwaysPttConflict.currentSessionLabel}. Do you want to end your current session first and connect to ${alwaysPttConflict.threadTitle}?",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    pendingAlwaysPttConflictPrompt = null
                                    // 1. End any active voice / DM video call
                                    val activeCallTid = PrivateVoiceCallSessionManager.activeThreadId.value
                                    if (PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
                                        PrivateVoiceCallSessionManager.isConnecting.value ||
                                        PrivateVoiceCallSessionManager.isCamActive.value ||
                                        !activeCallTid.isNullOrBlank()
                                    ) {
                                        CallRingtoneEngine.stopAll()
                                        if (!activeCallTid.isNullOrBlank()) {
                                            GlobalFloatingVideoManager.clearFloatingStateOnly(activeCallTid)
                                            val matchedCallThread = allDirectThreads.firstOrNull { it.id == activeCallTid }
                                            if (matchedCallThread != null && !matchedCallThread.voxOfficial) {
                                                mainViewModel.endVoiceCallSignal(
                                                    thread = matchedCallThread,
                                                    forceEndSession = !matchedCallThread.isGroup
                                                )
                                            }
                                        }
                                        PrivateVoiceCallSessionManager.endAnyActiveCall(context)
                                    }
                                    // 2. End any floating video session
                                    if (GlobalFloatingVideoManager.activeSession.value != null) {
                                        val resolvedVisibleRoute = when (currentRoute) {
                                            ROUTE_ROOM -> backStackEntry?.arguments?.getString("roomId")?.let { "room/$it" } ?: currentRoute
                                            ROUTE_DM -> backStackEntry?.arguments?.getString("threadId")?.let { "dm/$it" } ?: currentRoute
                                            else -> currentRoute
                                        }
                                        GlobalFloatingVideoManager.closeFloatingAndEndFeed(
                                            context = context,
                                            repository = activeSessionRepo,
                                            currentlyVisibleRoute = resolvedVisibleRoute
                                        )
                                    }
                                    // 3. End any minimized or foreground live chat room session
                                    if (ActiveRoomSessionManager.activeSession.value != null) {
                                        ActiveRoomSessionManager.leaveMinimizedRoom(context, activeSessionRepo)
                                    }
                                    ActiveRoomSessionManager.setForegroundRoomCamActive(false)
                                    ActiveRoomSessionManager.setForegroundRoomViewingLiveVideo(false)
                                    if (currentRoute == ROUTE_ROOM) {
                                        navController.popBackStack()
                                    }
                                    // 4. End any other active PTT session
                                    val otherPttTid = LivePttSessionManager.activeThreadId.value
                                    if (!otherPttTid.isNullOrBlank() ||
                                        LivePttSessionManager.hasAnotherActivePttSession(alwaysPttConflict.thread.id) ||
                                        userOptedInPttThreadIds.any { it != alwaysPttConflict.thread.id }
                                    ) {
                                        LivePttSessionManager.endPttSessionAndDisableInThread(
                                            context = context,
                                            threadId = otherPttTid,
                                            disconnectAllDmThreads = true,
                                            notifyDmUsers = true
                                        )
                                    }
                                    // 5. Connect Always PTT target thread
                                    LivePttSessionManager.clearVolumeDownVttTarget()
                                    LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                                    mainViewModel.connectPttForDirectThread(
                                        context = context,
                                        thread = alwaysPttConflict.thread,
                                        bypassSingleSessionCheck = true,
                                        customConnectedMessage = "Always PTT connected with ${alwaysPttConflict.threadTitle}"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyEmerald,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("always_ptt_conflict_confirm_end_button")
                            ) {
                                Text("Yes, End & Connect")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { pendingAlwaysPttConflictPrompt = null },
                                modifier = Modifier.testTag("always_ptt_conflict_keep_current_button")
                            ) {
                                Text("Keep Current")
                            }
                        }
                    )
                }

                // Missed DMs / Voice & Video Calls summary window shown after turning DND off
                val dndMissedSummary by DirectMessageNotificationHelper.dndMissedSummaryToShow.collectAsStateWithLifecycle()
                if (!isDndActive && dndMissedSummary.isNotEmpty()) {
                    com.example.ui.components.DndMissedSummaryDialog(
                        items = dndMissedSummary,
                        onDismiss = { DirectMessageNotificationHelper.dismissDndMissedSummary(context) },
                        onOpenThread = { targetThreadId ->
                            DirectMessageNotificationHelper.dismissDndMissedSummary(context)
                            if (targetThreadId.isNotBlank()) {
                                navigateForward(dmRoute(targetThreadId))
                            }
                        }
                    )
                }

                // App-wide Incoming DM / Group DM Voice Call Ringing Overlay
                val ringingThread = incomingVoiceCallThread
                if (ringingThread != null) {
                    val callerUid = ringingThread.voiceCallCallerId
                        .ifBlank { if (!ringingThread.isGroup) ringingThread.otherUserId(currentUserId) else "" }
                    val baseCallerDisplay = ringingThread.voiceCallCallerName
                        .ifBlank { ringingThread.displayTitle(currentUserId) }
                        .ifBlank { "VOX User" }
                    val callerDisplay = if (callerUid.isNotBlank()) {
                        com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                            context = context,
                            friendUserId = callerUid,
                            fallbackName = baseCallerDisplay
                        )
                    } else {
                        baseCallerDisplay
                    }
                    val callSubtitle = if (ringingThread.isGroup) {
                        "Incoming Group Voice Call · ${ringingThread.displayTitle(currentUserId)}"
                    } else {
                        "Incoming Voice Call"
                    }
                    val ringTransition = rememberInfiniteTransition(label = "incoming_call_ring_anim")
                    val pulseScale by ringTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(700),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "incoming_call_pulse"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.64f))
                            .clickable(enabled = true, onClick = {})
                            .padding(horizontal = 20.dp)
                            .testTag("incoming_voice_call_overlay"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.35f + 0.5f * pulseScale)),
                            tonalElevation = 8.dp,
                            shadowElevation = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 350.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SafetyEmerald.copy(alpha = 0.10f + 0.18f * pulseScale),
                                        modifier = Modifier.size(64.dp)
                                    ) {}
                                    Surface(
                                        shape = CircleShape,
                                        color = SafetyEmerald,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Call,
                                                contentDescription = "Incoming voice call",
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = callSubtitle.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp
                                        ),
                                        color = SafetyEmerald,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = callerDisplay,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val inAnotherVideoOrAudioSession =
                                        PrivateVoiceCallSessionManager.hasAnotherActiveSession(ringingThread.id)
                                    Text(
                                        text = if (inAnotherVideoOrAudioSession) {
                                            "Accepting will end your current video/audio session."
                                        } else {
                                            "Active PTT sessions pause and resume after the call."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            CallRingtoneEngine.stopIncomingRing()
                                            DirectMessageNotificationHelper.cancelIncomingVoiceCall(context, ringingThread.id)
                                            mainViewModel.rejectIncomingVoiceCallSignal(ringingThread)
                                            scope.launch {
                                                snackbarHostState.showTopMessage("Voice call declined.")
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = LiveCoral,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("incoming_call_reject_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CallEnd,
                                            contentDescription = "Reject voice call",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Reject",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }

                                    Button(
                                        onClick = { requestAcceptIncomingCall(ringingThread) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SafetyEmerald,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("incoming_call_accept_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Accept voice call",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Accept",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        CallRingtoneEngine.stopIncomingRing()
                                        DirectMessageNotificationHelper.cancelIncomingVoiceCall(context, ringingThread.id)
                                        mainViewModel.rejectIncomingVoiceCallSignal(ringingThread)
                                        mainViewModel.sendQuickReplyToThread(
                                            thread = ringingThread,
                                            replyText = "I'll call you right back!"
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("incoming_call_right_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubble,
                                        contentDescription = "Call right back",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Call Right Back",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }

                // App-wide Incoming Live Video invite prompt (asks peer to choose Video vs Audio first)
                val videoInvite = incomingLiveVideoInvite
                if (videoInvite != null) {
                    val (videoThread, broadcasterUid, broadcasterName) = videoInvite
                    val videoKey = "${videoThread.id}:$broadcasterUid"
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.60f))
                            .clickable(enabled = true, onClick = {})
                            .padding(horizontal = 20.dp)
                            .testTag("incoming_live_video_overlay"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            tonalElevation = 10.dp,
                            shadowElevation = 18.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(62.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = "Live video invite",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (videoThread.isGroup) {
                                            "Live Group Video · ${videoThread.displayTitle(currentUserId)}"
                                        } else {
                                            "Started Live Video"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = broadcasterName,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Would you like to join Video, Audio, or both? Video starts with audio off unless you choose Audio.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Button(
                                    onClick = {
                                        val (callAllowed, blockReason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(videoThread.id)
                                        if (!callAllowed) {
                                            scope.launch {
                                                snackbarHostState.showTopMessage(blockReason ?: "You can only be in 1 phone voice call at a time.")
                                            }
                                        } else {
                                            openVideoWithModeFromPrompt(
                                                targetThread = videoThread,
                                                broadcasterUid = broadcasterUid,
                                                broadcasterName = broadcasterName,
                                                joinMode = DmVideoJoinMode.VIDEO_ONLY
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("incoming_video_join_video_only_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = "Join video with audio off",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Join Video (Audio Off)",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    onClick = {
                                        requestJoinVideoAudioOnly(
                                            targetThread = videoThread,
                                            broadcasterUid = broadcasterUid
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyEmerald,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("incoming_video_join_audio_only_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Join audio only",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Join Audio Only",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    onClick = {
                                        requestJoinVideoAndAudio(
                                            targetThread = videoThread,
                                            broadcasterUid = broadcasterUid,
                                            broadcasterName = broadcasterName
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("incoming_video_join_both_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Join video and audio",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Join Video & Audio",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                TextButton(
                                    onClick = {
                                        if (videoKey !in dismissedLiveVideoKeys) {
                                            dismissedLiveVideoKeys.add(videoKey)
                                        }
                                        scope.launch {
                                            snackbarHostState.showTopMessage("Declined live video from $broadcasterName.")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("incoming_video_decline_button")
                                ) {
                                    Text(
                                        text = "Decline",
                                        color = LiveCoral,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                activeLimitPopup?.let { limitPrompt ->
                    com.example.ui.components.LimitHitUpgradeDialog(
                        prompt = limitPrompt,
                        onDismiss = { suppress24h ->
                            com.example.media.UsageQuotaManager.dismissLimitPopup(
                                suppress24h = suppress24h,
                                context = context
                            )
                        },
                        onUpgradeTier = { targetTier ->
                            com.example.media.UsageQuotaManager.dismissLimitPopup()
                            val hostActivity = context as? Activity
                            if (hostActivity != null) {
                                playBillingManager.launchSubscription(hostActivity, targetTier)
                            } else {
                                openProfileBuyPoints()
                            }
                        },
                        onComparePlans = {
                            com.example.media.UsageQuotaManager.dismissLimitPopup()
                            openProfileBuyPoints()
                        },
                        onBuyMinutePack = { pack ->
                            com.example.media.UsageQuotaManager.dismissLimitPopup()
                            val purchaseNotice = userProfile?.minutePackPurchaseRestrictionNotice(
                                pack = pack,
                                isAdmin = realStaffCapabilities.isAdmin,
                                nowMs = nowClockMs
                            )
                            if (purchaseNotice != null) {
                                scope.launch { snackbarHostState.showTopMessage(purchaseNotice) }
                            } else {
                                val hasEnoughPoints = staffCapabilities.isStaff ||
                                    (userProfile?.pointsBalance ?: 0L) >= pack.pointsCost
                                if (hasEnoughPoints) {
                                    mainViewModel.purchaseMinutePack(
                                        pack = pack,
                                        onInsufficientPoints = { openProfileBuyPoints() }
                                    )
                                } else {
                                    val hostActivity = context as? Activity
                                    if (hostActivity != null) {
                                        playBillingManager.launchMinutePackPurchase(hostActivity, pack)
                                    } else {
                                        openProfileBuyPoints()
                                    }
                                }
                            }
                        },
                        onOpenStore = {
                            com.example.media.UsageQuotaManager.dismissLimitPopup()
                            openProfileBuyPoints()
                        }
                    )
                }

                if (showGiftMinutePackDialog) {
                    GiftMinutePackDialog(
                        currentUserId = currentUserId,
                        preselectedTarget = giftMinutePackTarget,
                        initialPack = giftMinutePackInitialPack,
                        directoryEntries = visibleDirectoryEntries,
                        userPointsBalance = userProfile?.pointsBalance ?: 0L,
                        isStaffFreePerks = staffCapabilities.isStaff,
                        isProcessingWallet = isWalletBusy,
                        playBillingManager = playBillingManager,
                        onDismiss = { showGiftMinutePackDialog = false },
                        onGiftWithPoints = { targetUid, targetName, pack ->
                            mainViewModel.giftMinutePackToUser(
                                targetUserId = targetUid,
                                targetName = targetName,
                                pack = pack,
                                onInsufficientPoints = {
                                    showGiftMinutePackDialog = false
                                    openProfileBuyPoints()
                                },
                                onGifted = {
                                    showGiftMinutePackDialog = false
                                }
                            )
                        },
                        onGiftWithPlay = { targetUid, targetName, pack ->
                            val giftNotice = if (!realStaffCapabilities.isAdmin) {
                                userProfile?.featureRestrictionNotice(RestrictableFeature.GIFTING, nowClockMs)
                            } else {
                                null
                            }
                            if (giftNotice != null) {
                                showGiftMinutePackDialog = false
                                scope.launch { snackbarHostState.showTopMessage(giftNotice) }
                            } else {
                                val hostActivity = context as? Activity
                                if (hostActivity != null) {
                                    showGiftMinutePackDialog = false
                                    playBillingManager.launchMinutePackPurchase(
                                        activity = hostActivity,
                                        pack = pack,
                                        recipientUserId = targetUid,
                                        recipientDisplayName = targetName
                                    )
                                }
                            }
                        }
                    )
                }

                if (showNewUserPermissionsSetup) {
                    com.example.ui.components.NewUserPermissionsSetupDialog(
                        onOpenOverlaySettings = {
                            openAlwaysOnTopSettings(context)
                        },
                        onDismiss = {
                            dismissedQuickPermissionsThisSession = true
                            showNewUserPermissionsSetup = false
                            com.example.ui.components.VoxQuickStartPrefs.markQuickPermissionsSetupCompleted(
                                context,
                                currentUserId
                            )
                            DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
                        }
                    )
                }

                if (showAgeVerificationDialog) {
                    com.example.ui.components.AgeVerificationDialog(
                        userEmail = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email,
                        onConfirmBirthYear = { birthYear, verificationSource ->
                            mainViewModel.verifyAge18Plus(
                                birthYear = birthYear,
                                verificationSource = verificationSource
                            ) {
                                showAgeVerificationDialog = false
                            }
                        },
                        onDismiss = { showAgeVerificationDialog = false }
                    )
                }

                notifViewerPost?.let { targetPost ->
                    val myPostsList = (myPostsState as? UiState.Success)?.data.orEmpty()
                    val recentPostsList = (recentPostsState as? UiState.Success)?.data.orEmpty()
                    val livePost = myPostsList.firstOrNull { it.id == targetPost.id }
                        ?: recentPostsList.firstOrNull { it.id == targetPost.id }
                        ?: targetPost
                    NotificationPostViewerDialog(
                        post = livePost,
                        currentUserId = currentUserId,
                        userProfile = userProfile,
                        directoryEntries = visibleDirectoryEntries,
                        staffCapabilities = staffCapabilities,
                        isProcessingWallet = isWalletBusy,
                        initialOpenComments = notifViewerOpenComments,
                        onOpenUserProfile = { uid ->
                            if (uid.isNotBlank()) globalProfilePeekUserId = uid
                        },
                        onToggleLikePost = { p ->
                            mainViewModel.toggleLikePost(p)
                            if (myPostsList.none { it.id == p.id } && recentPostsList.none { it.id == p.id }) {
                                scope.launch {
                                    delay(350L)
                                    mainViewModel.fetchProfilePostById(p.id)?.let { notifViewerPost = it }
                                }
                            }
                        },
                        onTogglePostReaction = { p, emoji ->
                            mainViewModel.togglePostReaction(p, emoji)
                            if (myPostsList.none { it.id == p.id } && recentPostsList.none { it.id == p.id }) {
                                scope.launch {
                                    delay(350L)
                                    mainViewModel.fetchProfilePostById(p.id)?.let { notifViewerPost = it }
                                }
                            }
                        },
                        onObservePostComments = mainViewModel::observePostComments,
                        onAddPostComment = mainViewModel::addPostComment,
                        onReplyPostComment = { p, text, replyTo, onSent ->
                            mainViewModel.addPostCommentReply(p, text, replyTo, onSent)
                        },
                        onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
                        onEditPostComment = mainViewModel::editPostComment,
                        onDeletePostComment = mainViewModel::deletePostComment,
                        onEditPost = mainViewModel::updateProfilePost,
                        onDeletePost = { p ->
                            mainViewModel.deleteProfilePost(p)
                            notifViewerPost = null
                            notifViewerOpenComments = false
                        },
                        onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
                        onExternalSharePost = mainViewModel::recordExternalPostShare,
                        onBoostPost = mainViewModel::boostProfilePost,
                        onOpenBuyPoints = ::openProfileBuyPoints,
                        onReportContent = mainViewModel::reportProfileContent,
                        onDismiss = {
                            notifViewerPost = null
                            notifViewerOpenComments = false
                        }
                    )
                }

                miniUserPostsTarget?.let { postsTarget ->
                    val myPostsList = (myPostsState as? UiState.Success)?.data.orEmpty()
                    val recentPostsList = (recentPostsState as? UiState.Success)?.data.orEmpty()
                    val combinedLivePosts = remember(myPostsList, recentPostsList) {
                        (myPostsList + recentPostsList).distinctBy { it.id }
                    }
                    MiniUserPostsDialog(
                        target = postsTarget,
                        livePostsPool = combinedLivePosts,
                        currentUserId = currentUserId,
                        userProfile = userProfile,
                        directoryEntries = visibleDirectoryEntries,
                        staffCapabilities = staffCapabilities,
                        isProcessingWallet = isWalletBusy,
                        onLoadUserPosts = { uid ->
                            mainViewModel.fetchRecentPostsForUser(uid, limit = 10)
                        },
                        onFetchPostById = mainViewModel::fetchProfilePostById,
                        onOpenUserProfile = { uid ->
                            if (uid.isNotBlank()) globalProfilePeekUserId = uid
                        },
                        onToggleLikePost = mainViewModel::toggleLikePost,
                        onTogglePostReaction = mainViewModel::togglePostReaction,
                        onObservePostComments = mainViewModel::observePostComments,
                        onAddPostComment = mainViewModel::addPostComment,
                        onReplyPostComment = { p, text, replyTo, onSent ->
                            mainViewModel.addPostCommentReply(p, text, replyTo, onSent)
                        },
                        onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
                        onEditPostComment = mainViewModel::editPostComment,
                        onDeletePostComment = mainViewModel::deletePostComment,
                        onEditPost = mainViewModel::updateProfilePost,
                        onDeletePost = mainViewModel::deleteProfilePost,
                        onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
                        onExternalSharePost = mainViewModel::recordExternalPostShare,
                        onBoostPost = mainViewModel::boostProfilePost,
                        onOpenBuyPoints = ::openProfileBuyPoints,
                        onReportContent = mainViewModel::reportProfileContent,
                        onDismiss = { miniUserPostsTarget = null }
                    )
                }

                miniUserPhotosTarget?.let { photosTarget ->
                    val myPostsList = (myPostsState as? UiState.Success)?.data.orEmpty()
                    val recentPostsList = (recentPostsState as? UiState.Success)?.data.orEmpty()
                    val combinedLivePosts = remember(myPostsList, recentPostsList) {
                        (myPostsList + recentPostsList).distinctBy { it.id }
                    }
                    MiniUserPhotosDialog(
                        target = photosTarget,
                        livePostsPool = combinedLivePosts,
                        currentUserId = currentUserId,
                        userProfile = userProfile,
                        directoryEntries = visibleDirectoryEntries,
                        staffCapabilities = staffCapabilities,
                        onLoadUserPhotoPosts = { uid ->
                            mainViewModel.fetchPhotoPostsForUser(uid, limit = 100)
                        },
                        onFetchPostById = mainViewModel::fetchProfilePostById,
                        onOpenUserProfile = { uid ->
                            if (uid.isNotBlank()) globalProfilePeekUserId = uid
                        },
                        onTogglePostReaction = mainViewModel::togglePostReaction,
                        onObservePostComments = mainViewModel::observePostComments,
                        onAddPostComment = mainViewModel::addPostComment,
                        onReplyPostComment = { p, text, replyTo, onSent ->
                            mainViewModel.addPostCommentReply(p, text, replyTo, onSent)
                        },
                        onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
                        onEditPostComment = mainViewModel::editPostComment,
                        onDeletePostComment = mainViewModel::deletePostComment,
                        onReportContent = mainViewModel::reportProfileContent,
                        onDismiss = { miniUserPhotosTarget = null }
                    )
                }

                notifViewerStory?.let { targetStory ->
                    val liveStory = activeStories.firstOrNull { it.id == targetStory.id } ?: targetStory
                    val authorEntry = visibleDirectoryEntries.firstOrNull { it.userId == liveStory.authorId }
                    val isOwnStory = liveStory.authorId == currentUserId
                    val storyGroup = UserStoryGroup(
                        authorId = liveStory.authorId,
                        authorName = when {
                            isOwnStory && userProfile != null -> userProfile.effectiveDisplayName()
                            authorEntry != null -> authorEntry.effectiveDisplayName()
                            else -> liveStory.authorName
                        }.ifBlank { "VOX User" },
                        authorHandle = when {
                            isOwnStory && userProfile != null -> userProfile.handle
                            authorEntry != null -> authorEntry.handle
                            else -> liveStory.authorHandle
                        },
                        authorColorHex = when {
                            isOwnStory && userProfile != null -> userProfile.avatarColorHex
                            authorEntry != null -> authorEntry.avatarColorHex
                            else -> liveStory.authorColorHex
                        },
                        authorPhotoBase64 = when {
                            isOwnStory && userProfile != null -> userProfile.photoBase64
                            authorEntry != null -> authorEntry.photoBase64
                            else -> liveStory.authorPhotoBase64
                        },
                        authorTier = when {
                            isOwnStory -> staffCapabilities.tier
                            authorEntry != null -> authorEntry.tierEnum()
                            else -> liveStory.authorTierEnum()
                        },
                        stories = listOf(liveStory),
                        isOnline = true,
                        hasUnviewed = false,
                        isFriendsOnly = liveStory.isFriendsOnlyStory()
                    )
                    FullScreenStoryViewerDialog(
                        storyGroups = listOf(storyGroup),
                        initialGroupIndex = 0,
                        initialStoryIndex = 0,
                        initialOpenComments = notifViewerStoryOpenComments,
                        sourceScreen = "notification",
                        currentUserId = currentUserId,
                        isAdmin = staffCapabilities.isAdmin,
                        onReactToStory = mainViewModel::togglePostReaction,
                        onDeleteStory = { deleted ->
                            mainViewModel.deleteProfilePost(deleted)
                            notifViewerStory = null
                            notifViewerStoryOpenComments = false
                        },
                        onMessageAuthor = { authorId, authorName, authorColor, authorTier ->
                            notifViewerStory = null
                            notifViewerStoryOpenComments = false
                            mainViewModel.startPrivateChat(
                                otherUserId = authorId,
                                otherName = authorName,
                                otherColorHex = authorColor,
                                otherTier = authorTier,
                                onThreadReady = { threadId ->
                                    navigateForward("dm/$threadId")
                                }
                            )
                        },
                        onOpenAuthorProfile = { uid ->
                            notifViewerStory = null
                            notifViewerStoryOpenComments = false
                            if (uid.isNotBlank()) globalProfilePeekUserId = uid
                        },
                        onDismiss = {
                            notifViewerStory = null
                            notifViewerStoryOpenComments = false
                        },
                        onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
                        onEditStory = { story, encodedText ->
                            mainViewModel.updateProfilePost(story, encodedText)
                        },
                        onLikeStory = mainViewModel::toggleLikePost,
                        onObserveStoryComments = mainViewModel::observePostComments,
                        onAddStoryComment = mainViewModel::addPostComment,
                        onReplyStoryComment = { p, text, replyTo, onSent ->
                            mainViewModel.addPostCommentReply(p, text, replyTo, onSent)
                        },
                        onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
                        onEditStoryComment = mainViewModel::editPostComment,
                        onDeleteStoryComment = mainViewModel::deletePostComment,
                        onQuickReplyToStory = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
                            mainViewModel.sendQuickStoryReplyToAuthor(
                                authorUserId = authorId,
                                authorName = authorName,
                                authorColorHex = authorColor,
                                authorTier = authorTier,
                                storyCaptionSnippet = snippet,
                                replyText = replyText,
                                onResult = cb
                            )
                        },
                        onReportContent = mainViewModel::reportProfileContent
                    )
                }

                globalProfilePeekUserId?.let { peekUid ->
                    val peekEntry = remember(visibleDirectoryEntries, peekUid) {
                        visibleDirectoryEntries.firstOrNull { it.userId == peekUid }
                    }
                    val peekFriendship = remember(friendships, peekUid, currentUserId) {
                        friendships.firstOrNull { it.otherUserId(currentUserId) == peekUid }
                    }
                    val myPostsList = (myPostsState as? UiState.Success)?.data.orEmpty()
                    val recentPostsList = (recentPostsState as? UiState.Success)?.data.orEmpty()
                    val combinedPostsPool = remember(myPostsList, recentPostsList) {
                        (myPostsList + recentPostsList).distinctBy { it.id }
                    }
                    val postFallback = remember(peekUid, combinedPostsPool) {
                        combinedPostsPool.firstOrNull { it.authorId == peekUid }
                    }
                    val profileViewFallback = remember(peekUid, profileViews) {
                        profileViews.firstOrNull { it.viewerId == peekUid }
                    }
                    val isPeekingSelf = peekUid == currentUserId
                    val fallbackName = peekEntry?.effectiveDisplayName()?.ifBlank { null }
                        ?: (if (isPeekingSelf) userProfile?.effectiveDisplayName()?.ifBlank { null } else null)
                        ?: peekFriendship?.otherName(currentUserId)?.ifBlank { null }
                        ?: postFallback?.authorName?.ifBlank { null }
                        ?: profileViewFallback?.viewerName?.ifBlank { null }
                        ?: "Member"
                    val fallbackColor = peekEntry?.avatarColorHex?.ifBlank { null }
                        ?: (if (isPeekingSelf) userProfile?.avatarColorHex?.ifBlank { null } else null)
                        ?: peekFriendship?.otherColorHex(currentUserId)?.ifBlank { null }
                        ?: postFallback?.authorColorHex?.ifBlank { null }
                        ?: profileViewFallback?.viewerColorHex?.ifBlank { null }
                        ?: "#0088FF"
                    val isPeekingDisguisedAdmin = !isPeekingSelf && (
                        peekEntry?.isAdminIdentityDisguised() == true ||
                            peekUid in disguisedAdminUserIds
                        )
                    val fallbackPhoto = if (isPeekingDisguisedAdmin) {
                        ""
                    } else {
                        peekEntry?.effectivePhotoBase64()?.ifBlank { null }
                            ?: (if (isPeekingSelf) userProfile?.photoBase64?.ifBlank { null } else null)
                            ?: postFallback?.authorPhotoBase64?.ifBlank { null }
                            ?: profileViewFallback?.viewerPhotoBase64?.ifBlank { null }
                            ?: ""
                    }
                    val fallbackTier = when {
                        isPeekingDisguisedAdmin -> peekEntry?.tierEnum()
                            ?: effectiveStaffTiersByUserId[peekUid]
                            ?: StaffTier.USER
                        else -> peekEntry?.tierEnum()
                            ?: (if (isPeekingSelf) staffCapabilities.tier else null)
                            ?: peekFriendship?.otherTier(currentUserId)
                            ?: postFallback?.authorTierEnum()
                            ?: profileViewFallback?.viewerTierEnum()
                            ?: StaffTier.USER
                    }
                    ProfilePeekBottomSheet(
                        targetUserId = peekUid,
                        directoryEntry = peekEntry,
                        fallbackDisplayName = fallbackName,
                        fallbackColorHex = fallbackColor,
                        fallbackPhotoBase64 = fallbackPhoto,
                        fallbackTier = fallbackTier,
                        fallbackAge = if (isPeekingSelf) (userProfile?.effectiveAge() ?: 0) else 0,
                        fallbackSex = if (isPeekingSelf) (userProfile?.sexEnum() ?: com.example.data.UserSex.UNSPECIFIED) else com.example.data.UserSex.UNSPECIFIED,
                        currentUserId = currentUserId,
                        isViewerStaff = staffCapabilities.isStaff,
                        friendship = peekFriendship,
                        activeStories = activeStories,
                        recentPosts = combinedPostsPool,
                        onLoadRecentPosts = mainViewModel::fetchRecentPostsForUser,
                        onOpenPost = { post ->
                            globalProfilePeekUserId = null
                            notifViewerStory = null
                            notifViewerStoryOpenComments = false
                            notifViewerOpenComments = false
                            notifViewerPost = post
                        },
                        showMessageButton = !isPeekingSelf,
                        onWatchStory = { group ->
                            globalProfilePeekUserId = null
                            val firstStory = group.stories.firstOrNull()
                            if (firstStory != null) {
                                notifViewerStoryOpenComments = false
                                notifViewerStory = firstStory
                            } else {
                                openUserProfile(peekUid)
                            }
                        },
                        onAddFriend = { entry -> mainViewModel.sendFriendRequest(entry) },
                        onAcceptFriendRequest = { f -> handleAcceptFriendRequest(f) },
                        onMessageUser = {
                            globalProfilePeekUserId = null
                            mainViewModel.startPrivateChat(
                                otherUserId = peekUid,
                                otherName = fallbackName,
                                otherColorHex = fallbackColor,
                                otherTier = fallbackTier,
                                onThreadReady = { threadId ->
                                    navigateForward("dm/$threadId")
                                }
                            )
                        },
                        onOpenFullProfile = {
                            globalProfilePeekUserId = null
                            openUserProfile(peekUid)
                        },
                        onDismiss = { globalProfilePeekUserId = null }
                    )
                }

                addUserToPttThreadTarget?.let { targetThread ->
                    AddUserToDirectThreadDialog(
                        thread = targetThread,
                        currentUserId = currentUserId,
                        directoryUsers = visibleDirectoryEntries,
                        onDismiss = { addUserToPttThreadTarget = null },
                        onSelectUser = { candidate ->
                            addUserToPttThreadTarget = null
                            mainViewModel.addUserToPrivateChat(
                                currentThread = targetThread,
                                addedUser = candidate,
                                preservePttSession = true,
                                appContext = context,
                                onOpenThread = { nextThreadId ->
                                    navController.navigate(dmRoute(nextThreadId)) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    )
                }

                addUserToVoiceCallThreadTarget?.let { targetThread ->
                    AddUserToDirectThreadDialog(
                        thread = targetThread,
                        currentUserId = currentUserId,
                        directoryUsers = visibleDirectoryEntries,
                        onDismiss = { addUserToVoiceCallThreadTarget = null },
                        onSelectUser = { candidate ->
                            addUserToVoiceCallThreadTarget = null
                            mainViewModel.addUserToPrivateChat(
                                currentThread = targetThread,
                                addedUser = candidate,
                                preserveVoiceCall = true,
                                appContext = context,
                                onOpenThread = { nextThreadId ->
                                    navController.navigate(dmRoute(nextThreadId)) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    )
                }

                StaffUserQuickControlsDialogHost(controller = staffUserQuickController)

                val volVttBannerSenderPhoto = remember(
                    activeVolVttIncomingBanner?.senderUserId,
                    visibleDirectoryEntries
                ) {
                    val uid = activeVolVttIncomingBanner?.senderUserId.orEmpty()
                    if (uid.isBlank()) "" else {
                        visibleDirectoryEntries.firstOrNull { it.userId == uid }?.photoBase64.orEmpty()
                    }
                }
                com.example.ui.components.VolVttIncomingMessageBanner(
                    event = if (!isSuspendedNow && !isReturningDeviceFlagged && !isLockScreenOpen) {
                        activeVolVttIncomingBanner
                    } else null,
                    senderPhotoBase64 = volVttBannerSenderPhoto,
                    isVoiceNotePlaying = isBannerVoiceNotePlaying,
                    isVoiceNoteLoading = isBannerVoiceNoteLoading,
                    voiceNoteProgress = if (isBannerVoiceNotePlaying) bannerVoiceProgress else 0f,
                    onTogglePlayVoiceNote = { bannerEvent ->
                        startOrToggleBannerVoiceNote(bannerEvent)
                    },
                    onOpenDm = { tid ->
                        bannerVoicePlayer.stop()
                        isBannerVoiceNoteLoading = false
                        pendingAutoPlayBannerMsgKey = null
                        activeVolVttIncomingBanner = null
                        DirectMessageNotificationHelper.cancelThreadNotification(context, tid)
                        if (tid.isNotBlank()) {
                            navController.navigate(dmRoute(tid)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onDismiss = {
                        bannerVoicePlayer.stop()
                        isBannerVoiceNoteLoading = false
                        pendingAutoPlayBannerMsgKey = null
                        activeVolVttIncomingBanner = null
                    },
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                TopSnackbarOverlay(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlobalQuickCreateSheetHost(
    initialMode: QuickCreateMode,
    isPublishingPost: Boolean,
    viewerIsAdultVerified: Boolean,
    userProfile: UserProfile?,
    staffTier: StaffTier,
    onRequestAgeVerification: () -> Unit,
    onCreatePost: (
        text: String,
        imageBase64: String,
        locked: Boolean,
        boostToTop: Boolean,
        onInsufficientPoints: () -> Unit,
        onPosted: () -> Unit
    ) -> Unit,
    onInsufficientPointsForBoost: () -> Unit,
    onCreateStory: (
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        preparedVideo: PreparedReelVideo?,
        onPosted: () -> Unit
    ) -> Unit,
    reelCreateConfig: QuickCreateReelConfig,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val popupStyle = com.example.ui.theme.LocalAppLayout.current.popupStyle()
    val vox = VoxTheme.colors
    ModalBottomSheet(
        onDismissRequest = {
            if (!reelCreateConfig.isPreparingMedia) onDismiss()
        },
        sheetState = sheetState,
        shape = popupStyle.sheetShape,
        containerColor = popupStyle.surfaceColor(vox),
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) }
    ) {
        com.example.ui.components.VoxLayoutTopAccentStrip()
        QuickCreatePostSheet(
            isPublishingPost = isPublishingPost,
            viewerIsAdultVerified = viewerIsAdultVerified,
            onRequestAgeVerification = onRequestAgeVerification,
            onCreatePost = onCreatePost,
            onInsufficientPointsForBoost = onInsufficientPointsForBoost,
            onDismiss = onDismiss,
            initialMode = initialMode,
            userProfile = userProfile,
            staffTier = staffTier,
            onCreateStory = onCreateStory,
            reelCreateConfig = reelCreateConfig
        )
    }
}

@Composable
private fun CenterCreateReelNavButton(
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val buttonSize = if (compact) 40.dp else 46.dp
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Create Post, Story, or Reel" }
            .testTag("nav_create_reel_plus"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = if (compact) 4.dp else 7.dp,
            modifier = Modifier.size(buttonSize)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(vox.signatureBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create Post, Story, or Reel",
                    tint = vox.signatureGradientStart.contrastingForeground(),
                    modifier = Modifier.size(if (compact) 22.dp else 26.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactPhoneSideRail(
    destinations: List<TopDestination>,
    isSelected: (TopDestination) -> Boolean,
    badgeCountFor: (TopDestination) -> Int,
    onSelect: (TopDestination) -> Unit,
    dividerOnEnd: Boolean,
    onCreateReel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val createInsertIndex = destinations.size / 2
    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(vox.navBarSurface)
    ) {
        if (!dividerOnEnd) {
            VerticalDivider(
                thickness = 0.8.dp,
                color = vox.navBarBorder
            )
        }
        Column(
            modifier = Modifier
                .width(58.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top)
        ) {
            destinations.forEachIndexed { index, dest ->
                if (onCreateReel != null && index == createInsertIndex) {
                    CenterCreateReelNavButton(
                        onClick = onCreateReel,
                        compact = true
                    )
                }
                val selected = isSelected(dest)
                val badgeCount = badgeCountFor(dest)
                val tint = if (selected) vox.navSelectedContent else vox.navUnselectedContent
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            else Color.Transparent
                        )
                        .clickable { onSelect(dest) }
                        .padding(horizontal = 2.dp, vertical = 6.dp)
                        .testTag(dest.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                ) {
                    if (badgeCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = LiveCoral,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                                        fontSize = 8.5.sp
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            letterSpacing = (-0.2).sp
                        ),
                        color = tint,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        if (dividerOnEnd) {
            VerticalDivider(
                thickness = 0.8.dp,
                color = vox.navBarBorder
            )
        }
    }
}

private data class AlwaysPttConflictPrompt(
    val thread: DirectThread,
    val triggerUserName: String,
    val threadTitle: String,
    val currentSessionLabel: String
)


