package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.SubAccountLoginPrefs
import com.example.billing.PlayBillingManager
import com.example.data.AdminNotification
import com.example.data.AdminPreviewMode
import com.example.data.AppBroadcast
import com.example.data.AppConfig
import com.example.data.BannedDevice
import com.example.data.ChatRoom
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.GlobalChatNotice
import com.example.data.MinutePackType
import com.example.data.ProfilePost
import com.example.data.ReferralTrialClaim
import com.example.data.ReportStatus
import com.example.data.StaffTier
import com.example.data.UserSex
import com.example.data.RestrictableFeature
import com.example.data.RoomTransfer
import com.example.data.SafetyReport
import com.example.data.StaffCapabilities
import com.example.data.StaffRole
import com.example.data.SupportTicket
import com.example.data.UrgentDmBannerAlert
import com.example.data.SuspensionRequest
import com.example.data.SuspensionRequestStatus
import com.example.data.UiState
import com.example.data.UserAlert
import com.example.data.UserFollow
import com.example.data.UserModerationFile
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.media.ActiveRoomSessionManager
import com.example.media.AppConnectionShutdownManager
import com.example.media.GlobalFloatingVideoManager
import com.example.media.LivePttSessionManager
import com.example.media.PreparedReelVideo
import com.example.media.PrivateVoiceCallSessionManager
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.IncomingInvitePopupEvent
import com.example.notifications.VolVttIncomingDmBannerEvent
import com.example.security.DeviceBanManager
import com.example.security.DeviceIdHelper
import com.example.ui.components.MiniUserPhotosTarget
import com.example.ui.components.MiniUserPostsTarget
import com.example.ui.components.MinutePackGiftTarget
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.showTopMessage
import com.example.ui.navigation.NavOriginIcon
import com.example.ui.navigation.NavigationBreadcrumbManager
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppLayoutPreferences
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.AppThemePreferences
import com.example.viewmodel.DmVideoJoinMode
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.PendingDmVideoJoinStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal fun dmRoute(threadId: String, invisible: Boolean = false): String =
    "dm/${android.net.Uri.encode(threadId.trim())}?invisible=$invisible"

internal data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

internal val topDestinations: List<TopDestination> by lazy {
    listOf(
        TopDestination(ROUTE_CHATS, "Chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
        TopDestination(ROUTE_DISCOVER_USERS, "Discover", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover_users"),
        TopDestination(ROUTE_REELS, "Reels", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_reels"),
        TopDestination(ROUTE_DISCOVER, "Rooms", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_discover"),
        TopDestination(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
    )
}

internal data class AlwaysPttConflictPrompt(
    val thread: DirectThread,
    val triggerUserName: String,
    val threadTitle: String,
    val currentSessionLabel: String
)

internal fun triggerUrgentBuzzVibration(context: Context) {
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
        Log.e("VoxAppState", "Buzz vibration failed", e)
    }
}

@Stable
internal class VoxAppState(
    val context: Context,
    val scope: CoroutineScope,
    val credentialManager: CredentialManager,
    val playBillingManager: PlayBillingManager,
    val mainViewModel: MainViewModel,
    val navController: NavHostController,
    val snackbarHostState: SnackbarHostState,
    val currentUserId: String,
    val initialDisplayName: String,
    val initialEmail: String,
    val initialEmailVerified: Boolean,
    val firestoreDatabaseId: String,
    val deviceHash: String,
    val referralDeviceId: String,
    val isInPipModeState: State<Boolean>,
    val onEnterPipMode: () -> Unit,
    val onRequestAdminRelogin: () -> Unit,
    val pendingDmThreadIdState: State<String?>,
    val onConsumePendingDmThread: () -> Unit,
    val pendingUserProfileIdState: State<String?>,
    val onConsumePendingUserProfile: () -> Unit,
    val pendingRoomIdState: State<String?>,
    val onConsumePendingRoom: () -> Unit,
    val pendingAddUserPttThreadIdState: State<String?>,
    val onConsumePendingAddUserPttThread: () -> Unit,
    val pendingAddUserVoiceCallThreadIdState: State<String?>,
    val onConsumePendingAddUserVoiceCallThread: () -> Unit,
    val pendingAcceptVoiceCallThreadIdState: State<String?>,
    val onConsumePendingAcceptVoiceCallThread: () -> Unit,
    val pendingAcceptLivePttInviteThreadIdState: State<String?>,
    val onConsumePendingAcceptLivePttInviteThread: () -> Unit,
    private val _backStackEntry: State<NavBackStackEntry?>,
    private val _isClearingOnLogin: State<Boolean>,
    private val _realStaffCapabilities: State<StaffCapabilities>,
    private val _staffCapabilities: State<StaffCapabilities>,
    private val _adminPreviewMode: State<AdminPreviewMode>,
    private val _realUserProfileState: State<UiState<UserProfile?>>,
    private val _userProfileState: State<UiState<UserProfile?>>,
    private val _directThreadsState: State<UiState<List<DirectThread>>>,
    private val _friendships: State<List<Friendship>>,
    private val _friendshipsLoadedFromServer: State<Boolean>,
    private val _directoryEntries: State<List<DirectoryEntry>>,
    private val _activeStories: State<List<ProfilePost>>,
    private val _myFollowing: State<List<UserFollow>>,
    private val _isPublishingPost: State<Boolean>,
    private val _isUpdatingProfilePhoto: State<Boolean>,
    private val _isWalletBusy: State<Boolean>,
    private val _isUploadingReel: State<Boolean>,
    private val _isNewAccountSession: State<Boolean>,
    private val _publicRoomsState: State<UiState<List<ChatRoom>>>,
    private val _safetyReportsState: State<UiState<List<SafetyReport>>>,
    private val _unreadAlerts: State<List<UserAlert>>,
    private val _staffRoles: State<List<StaffRole>>,
    private val _appConfig: State<AppConfig>,
    private val _globalChatNotice: State<GlobalChatNotice?>,
    private val _allUsers: State<List<UserProfile>>,
    private val _appBroadcasts: State<List<AppBroadcast>>,
    private val _pendingRoomTransfer: State<RoomTransfer?>,
    private val _myModerationFile: State<UserModerationFile?>,
    private val _allModerationFiles: State<List<UserModerationFile>>,
    private val _suspensionRequests: State<List<SuspensionRequest>>,
    private val _adminNotifications: State<List<AdminNotification>>,
    private val _allDeviceRecords: State<List<BannedDevice>>,
    private val _supportTickets: State<List<SupportTicket>>,
    private val _businessHelpThreads: State<List<DirectThread>>,
    private val _bannedDevice: State<BannedDevice?>,
    private val _deviceReferralTrialClaim: State<ReferralTrialClaim?>,
    private val _isLockScreenDndOn: State<Boolean>,
    private val _selectedAppTheme: State<AppThemeOption?>,
    private val _pttAccentOverrideEnabled: State<Boolean>,
    private val _selectedAppLayout: State<AppLayoutOption>,
    private val _userHiddenNavTabs: State<Set<String>>,
    private val _nowClockMs: State<Long>
) {
    val activeSessionRepo: VoxStageRepository by lazy {
        VoxStageRepository(resolveFirestoreInstance(context, firestoreDatabaseId))
    }

    val isInPipMode: Boolean get() = isInPipModeState.value
    val backStackEntry: NavBackStackEntry? get() = _backStackEntry.value
    val currentRoute: String? get() = backStackEntry?.destination?.route
    val isClearingOnLogin: Boolean get() = _isClearingOnLogin.value
    val realStaffCapabilities: StaffCapabilities get() = _realStaffCapabilities.value
    val staffCapabilities: StaffCapabilities get() = _staffCapabilities.value
    val adminPreviewMode: AdminPreviewMode get() = _adminPreviewMode.value
    val realUserProfileState: UiState<UserProfile?> get() = _realUserProfileState.value
    val userProfileState: UiState<UserProfile?> get() = _userProfileState.value
    val realUserProfile: UserProfile? get() = (realUserProfileState as? UiState.Success)?.data
    val userProfile: UserProfile? get() = (userProfileState as? UiState.Success)?.data
    val directThreadsState: UiState<List<DirectThread>> get() = _directThreadsState.value
    val allDirectThreads: List<DirectThread> get() = (directThreadsState as? UiState.Success)?.data.orEmpty()
    val friendships: List<Friendship> get() = _friendships.value
    val friendshipsLoadedFromServer: Boolean get() = _friendshipsLoadedFromServer.value
    val directoryEntries: List<DirectoryEntry> get() = _directoryEntries.value
    val activeStories: List<ProfilePost> get() = _activeStories.value
    val myFollowing: List<UserFollow> get() = _myFollowing.value
    val isPublishingPost: Boolean get() = _isPublishingPost.value
    val isUpdatingProfilePhoto: Boolean get() = _isUpdatingProfilePhoto.value
    val isWalletBusy: Boolean get() = _isWalletBusy.value
    val isUploadingReel: Boolean get() = _isUploadingReel.value
    val isNewAccountSession: Boolean get() = _isNewAccountSession.value
    val publicRoomsState: UiState<List<ChatRoom>> get() = _publicRoomsState.value
    val safetyReportsState: UiState<List<SafetyReport>> get() = _safetyReportsState.value
    val unreadAlerts: List<UserAlert> get() = _unreadAlerts.value
    val staffRoles: List<StaffRole> get() = _staffRoles.value
    val appConfig: AppConfig get() = _appConfig.value
    val globalChatNotice: GlobalChatNotice? get() = _globalChatNotice.value
    val allUsers: List<UserProfile> get() = _allUsers.value
    val appBroadcasts: List<AppBroadcast> get() = _appBroadcasts.value
    val pendingRoomTransfer: RoomTransfer? get() = _pendingRoomTransfer.value
    val myModerationFile: UserModerationFile? get() = _myModerationFile.value
    val allModerationFiles: List<UserModerationFile> get() = _allModerationFiles.value
    val suspensionRequests: List<SuspensionRequest> get() = _suspensionRequests.value
    val adminNotifications: List<AdminNotification> get() = _adminNotifications.value
    val allDeviceRecords: List<BannedDevice> get() = _allDeviceRecords.value
    val supportTickets: List<SupportTicket> get() = _supportTickets.value
    val businessHelpThreads: List<DirectThread> get() = _businessHelpThreads.value
    val bannedDevice: BannedDevice? get() = _bannedDevice.value
    val deviceReferralTrialClaim: ReferralTrialClaim? get() = _deviceReferralTrialClaim.value
    val hasDeviceClaimedInviteTrial: Boolean get() = deviceReferralTrialClaim != null
    val isLockScreenDndOn: Boolean get() = _isLockScreenDndOn.value
    val selectedAppTheme: AppThemeOption? get() = _selectedAppTheme.value
    val usePttAccentOverride: Boolean get() = _pttAccentOverrideEnabled.value
    val selectedAppLayout: AppLayoutOption get() = _selectedAppLayout.value
    val nowClockMs: Long get() = _nowClockMs.value

    val isSubAccount: Boolean = false
    val isBusinessAccount: Boolean = false
    val canManageCompany: Boolean = false
    val isCompanySupervisor: Boolean = false
    val unackWorkOrdersCount: Int = 0
    val businessUserIds: Set<String> = emptySet()

    // Mutable UI / dialog states
    var dismissedGlobalNoticeAtMillis by mutableLongStateOf(0L)
    var globalVipProExpiryTick by mutableIntStateOf(0)
    var activePendingBizReg by mutableStateOf<SubAccountLoginPrefs.PendingBusinessRegistration?>(null)
    var notifViewerPost by mutableStateOf<ProfilePost?>(null)
    var notifViewerOpenComments by mutableStateOf(false)
    var notifViewerStory by mutableStateOf<ProfilePost?>(null)
    var notifViewerStoryOpenComments by mutableStateOf(false)
    var globalProfilePeekUserId by mutableStateOf<String?>(null)
    var addUserToPttThreadTarget by mutableStateOf<DirectThread?>(null)
    var addUserToVoiceCallThreadTarget by mutableStateOf<DirectThread?>(null)
    var showAgeVerificationDialog by mutableStateOf(false)
    var pendingOpenReelId by mutableStateOf<String?>(null)
    var showGlobalQuickCreateSheet by mutableStateOf(false)
    var globalQuickCreateMode by mutableStateOf(QuickCreateMode.POST)
    var showReelCameraRecorder by mutableStateOf(false)
    var pendingCreateReelMedia by mutableStateOf<PreparedReelVideo?>(null)
    var isPreparingReelMedia by mutableStateOf(false)
    var dismissedQuickPermissionsThisSession by mutableStateOf(false)
    var showNewUserPermissionsSetup by mutableStateOf(computeInitialNeedsPermissionsSetup(context, currentUserId))
    var lastAckBuzzMillis by mutableLongStateOf(System.currentTimeMillis() - 120_000L)
    var activeBuzzAlert by mutableStateOf<Triple<String, String, Long>?>(null)
    var profileInitialTab by mutableIntStateOf(0)
    var showAge13PurchaseGate by mutableStateOf(false)
    var incomingFriendAlertThread by mutableStateOf<DirectThread?>(null)
    var incomingGroupUrgentAlertThread by mutableStateOf<DirectThread?>(null)
    var incomingUrgentBannerAlert by mutableStateOf<UrgentDmBannerAlert?>(null)
    var incomingInvitePopup by mutableStateOf<IncomingInvitePopupEvent?>(null)
    var canDrawSystemOverlay by mutableStateOf(
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
    )
    val installNotifBaselineMs: Long =
        DirectMessageNotificationPrefs.getOrInitInstallBaselineMillis(context, currentUserId)
    var dismissedNonUrgentAlertKeys by mutableStateOf(
        DirectMessageNotificationPrefs.getDismissedNonUrgentAlertKeys(context, currentUserId)
    )
    var activePopupAlert by mutableStateOf<UserAlert?>(null)
    var dismissedBroadcastIds by mutableStateOf(
        DirectMessageNotificationPrefs.getDismissedBroadcastIds(context, currentUserId)
    )
    var activePopupBroadcast by mutableStateOf<AppBroadcast?>(null)
    var showGiftMinutePackDialog by mutableStateOf(false)
    var giftMinutePackTarget by mutableStateOf<MinutePackGiftTarget?>(null)
    var giftMinutePackInitialPack by mutableStateOf(MinutePackType.PTT_100)
    val topTabHistory = mutableStateListOf<String>()
    var pendingFamilyFriendAccept by mutableStateOf<Friendship?>(null)
    var familyFriendAgreementChecked by mutableStateOf(false)
    var discoverPostsResetToken by mutableIntStateOf(0)
    var pendingAlwaysPttConflictPrompt by mutableStateOf<AlwaysPttConflictPrompt?>(null)
    var pendingAcceptIncomingThread by mutableStateOf<DirectThread?>(null)
    var pendingAcceptLivePttInviteThread by mutableStateOf<DirectThread?>(null)
    val dismissedLiveVideoKeys = mutableStateListOf<String>()
    var pendingVideoAudioOnlyThread by mutableStateOf<DirectThread?>(null)
    var pendingVideoAndAudioInvite by mutableStateOf<Triple<DirectThread, String, String>?>(null)
    var pttSpamAlertDialogEvent by mutableStateOf<LivePttSessionManager.PttSpamAlertEvent?>(null)
    var miniUserPostsTarget by mutableStateOf<MiniUserPostsTarget?>(null)
    var miniUserPhotosTarget by mutableStateOf<MiniUserPhotosTarget?>(null)
    var activeVolVttIncomingBanner by mutableStateOf<VolVttIncomingDmBannerEvent?>(null)
    var isBannerVoiceNoteLoading by mutableStateOf(false)
    var pendingAutoPlayBannerMsgKey by mutableStateOf<String?>(null)
    var isSavingPolicyAcceptance by mutableStateOf(false)
    var policyAcceptanceError by mutableStateOf<String?>(null)
    var localPolicyAcceptedThisSession by mutableStateOf(false)

    // Action hooks bound by ActivityResultLaunchers inside side-effects composable
    var launchReelVideoPicker: (() -> Unit)? = null
    var launchReelPhotosPicker: (() -> Unit)? = null
    var requestAcceptIncomingCallAction: ((DirectThread) -> Unit)? = null
    var requestAcceptIncomingLivePttInviteAction: ((DirectThread) -> Unit)? = null
    var requestJoinVideoAudioOnlyAction: ((DirectThread, String) -> Unit)? = null
    var requestJoinVideoAndAudioAction: ((DirectThread, String, String) -> Unit)? = null
    var openVideoWithModeFromPromptAction: ((DirectThread, String, String, DmVideoJoinMode) -> Unit)? = null

    val isDndActive: Boolean
        get() = (userProfile?.doNotDisturb == true) || isLockScreenDndOn

    val isAppOwner: Boolean by derivedStateOf {
        val _tier = realStaffCapabilities
        mainViewModel.isCurrentUserAppOwner()
    }

    val isGlobalVipProEventActive: Boolean by derivedStateOf {
        val _tick = globalVipProExpiryTick
        appConfig.isGlobalVipProActive(nowClockMs)
    }

    val allowCustomAppThemes: Boolean by derivedStateOf {
        val _global = isGlobalVipProEventActive
        userProfile?.hasCustomAppThemes(staffCapabilities.tier) ?: staffCapabilities.isStaff
    }

    val allowCustomAppLayouts: Boolean by derivedStateOf {
        val _global = isGlobalVipProEventActive
        userProfile?.canCustomizeAppLayout(staffCapabilities.tier) ?: staffCapabilities.isStaff
    }

    val allowVipProTabHiding: Boolean by derivedStateOf {
        val _global = isGlobalVipProEventActive
        userProfile?.canHideTabsAndDiscovery(staffCapabilities.tier) ?: staffCapabilities.isStaff
    }

    val userHiddenNavTabs: Set<String> get() = _userHiddenNavTabs.value

    val activeAppTheme: AppThemeOption by derivedStateOf {
        val nightMode = userProfile?.nightModeEnabled ?: false
        AppThemePreferences.resolveTheme(selectedAppTheme, nightMode, allowCustomAppThemes)
    }

    val activeAppLayout: AppLayoutOption by derivedStateOf {
        AppLayoutPreferences.resolveLayout(selectedAppLayout, allowCustomAppLayouts)
    }

    val effectiveDarkTheme: Boolean get() = activeAppTheme.isDark

    val viewerIsAdultVerified: Boolean get() = userProfile?.isAdult18Plus() == true
    val viewerIsAdult18Plus: Boolean get() = userProfile?.isAdultViewer18Plus() == true

    val showTopNav: Boolean
        get() = currentRoute in setOf(
            ROUTE_CHATS,
            ROUTE_DISCOVER_USERS,
            ROUTE_REELS,
            ROUTE_FRIENDS,
            ROUTE_DISCOVER,
            ROUTE_PROFILE
        )

    val unreadChatsCount: Int by derivedStateOf {
        allDirectThreads.count { it.isUnreadFor(currentUserId) }
    }

    val incomingRequestsCount: Int by derivedStateOf {
        friendships.count { it.isIncomingFor(currentUserId) }
    }

    val liveRoomsCount: Int by derivedStateOf {
        (publicRoomsState as? UiState.Success)?.data?.size ?: 0
    }

    val directoryPhotoByUid: Map<String, String> by derivedStateOf {
        directoryEntries.associate { it.userId to it.photoBase64 }
    }

    val acceptedFriendIds: Set<String> by derivedStateOf {
        friendships
            .filter { it.isAccepted() }
            .mapNotNull { it.otherUserId(currentUserId).takeIf { id -> id.isNotBlank() } }
            .toSet()
    }

    val visibleDirectoryEntries: List<DirectoryEntry> by derivedStateOf {
        val adult = viewerIsAdult18Plus
        val isStaff = staffCapabilities.isStaff
        val accepted = acceptedFriendIds
        val allUsersByUid = if (allUsers.isNotEmpty()) {
            allUsers.filter { it.userId.isNotBlank() }.associateBy { it.userId }
        } else {
            emptyMap()
        }
        val staffRoleByUid = if (staffRoles.isNotEmpty()) {
            staffRoles.filter { it.userId.isNotBlank() }.associateBy { it.userId }
        } else {
            emptyMap()
        }
        val merged = buildList {
            val seenUids = HashSet<String>(directoryEntries.size + allUsersByUid.size)
            directoryEntries.forEach { rawEntry ->
                val uid = rawEntry.userId.ifBlank { rawEntry.id }
                if (uid.isBlank() || !seenUids.add(uid)) return@forEach
                val profile = allUsersByUid[uid]
                val roleTier = staffRoleByUid[uid]?.tierEnum()
                val enriched = if (profile != null || (roleTier != null && roleTier.isStaff() && rawEntry.effectiveStaffRole() != roleTier)) {
                    rawEntry.copy(
                        userId = uid,
                        id = rawEntry.id.ifBlank { uid },
                        staffTier = if (roleTier != null && roleTier.isStaff()) {
                            roleTier.name
                        } else {
                            rawEntry.staffTier
                        },
                        globallyBanned = rawEntry.globallyBanned || (profile?.globallyBanned == true),
                        hiddenFromDiscovery = rawEntry.hiddenFromDiscovery || (profile?.hiddenFromDiscovery == true),
                        createdAt = rawEntry.createdAt ?: profile?.createdAt,
                        age = if (rawEntry.age in 13L..120L) rawEntry.age else (profile?.effectiveAge()?.toLong() ?: 0L),
                        sex = if (rawEntry.sexEnum() != UserSex.UNSPECIFIED) rawEntry.sex else (profile?.sexEnum()?.name ?: rawEntry.sex)
                    )
                } else {
                    rawEntry
                }
                add(enriched)
            }
            allUsersByUid.values.forEach { profile ->
                val uid = profile.userId
                if (uid.isBlank() || !seenUids.add(uid)) return@forEach
                val resolvedTier = staffRoleByUid[uid]?.tierEnum() ?: StaffTier.USER
                add(
                    DirectoryEntry(
                        id = uid,
                        userId = uid,
                        displayName = profile.displayName.trim().ifBlank { profile.handle.trim().ifBlank { "Member" } },
                        handle = profile.handle,
                        bio = profile.bio,
                        avatarColorHex = profile.avatarColorHex.ifBlank { "#0088FF" },
                        photoBase64 = profile.photoBase64,
                        staffTier = resolvedTier.name,
                        proMember = profile.proMember,
                        proExpiresAtMillis = profile.proExpiresAtMillis,
                        proLifetime = profile.proLifetime,
                        proTier = profile.proTier,
                        priorityChirpOptIn = profile.priorityChirpOptIn,
                        profileBoostedUntilMillis = profile.profileBoostedUntilMillis,
                        spotlightFrameUntilMillis = profile.spotlightFrameUntilMillis,
                        spotlightFrameColorHex = profile.spotlightFrameColorHex,
                        referralCode = profile.referralCode,
                        hasClaimedInviteTrial = profile.hasClaimedInviteTrial,
                        inviteTrialExpiresAt = profile.inviteTrialExpiresAt,
                        dmPolicy = profile.dmPolicy,
                        storyFriendsOnly = profile.storyFriendsOnly,
                        hiddenFromDiscovery = profile.hiddenFromDiscovery,
                        globallyBanned = profile.globallyBanned,
                        sex = profile.sex,
                        age = profile.effectiveAge().toLong(),
                        appearanceStatus = profile.appearanceStatus,
                        totalTimeSpentSec = profile.totalTimeSpentSec,
                        disableMessaging = profile.disableMessaging,
                        customDisplayName = profile.customDisplayName,
                        customNameColorHex = profile.customNameColorHex,
                        adminUsernameColor = profile.adminUsernameColor,
                        customMembershipTier = profile.customMembershipTier,
                        tempNameColorUntilMillis = profile.tempNameColorUntilMillis,
                        tempVipBadgeUntilMillis = profile.tempVipBadgeUntilMillis,
                        companySubAccount = profile.companySubAccount,
                        parentCompanyOwnerId = profile.parentCompanyOwnerId,
                        doNotDisturb = profile.doNotDisturb,
                        createdAt = profile.createdAt,
                        updatedAt = profile.updatedAt
                    )
                )
            }
            staffRoleByUid.values.forEach { staffRole ->
                val uid = staffRole.userId.ifBlank { staffRole.id }
                val roleTier = staffRole.tierEnum()
                if (uid.isBlank() || !roleTier.isStaff() || !seenUids.add(uid)) return@forEach
                add(
                    DirectoryEntry(
                        id = uid,
                        userId = uid,
                        displayName = staffRole.displayName.trim().ifBlank {
                            if (roleTier == StaffTier.ADMIN) "Admin" else "Support"
                        },
                        staffTier = roleTier.name,
                        createdAt = staffRole.createdAt,
                        updatedAt = staffRole.updatedAt
                    )
                )
            }
        }
        merged.filter { entry ->
            entry.userId == currentUserId ||
                entry.userId in accepted ||
                entry.isVisibleToViewer(
                    viewerIsAdult18Plus = adult,
                    viewerIsStaff = isStaff
                )
        }
    }

    val openSafetyReportsByUserId: Map<String, List<SafetyReport>> by derivedStateOf {
        if (!staffCapabilities.isStaff) {
            emptyMap()
        } else {
            (safetyReportsState as? UiState.Success)?.data.orEmpty()
                .filter { it.statusEnum() == ReportStatus.OPEN && it.targetUserId.isNotBlank() }
                .groupBy { it.targetUserId }
        }
    }

    val openReportedUserIds: Set<String> by derivedStateOf { openSafetyReportsByUserId.keys }

    val visibleAdminNotifications: List<AdminNotification> by derivedStateOf {
        if (isAppOwner) adminNotifications
        else adminNotifications.filter {
            it.typeEnum() != com.example.data.AdminNotificationType.OWNER_PROTECTION_ALERT
        }
    }

    val safetyBadgeCount: Int by derivedStateOf {
        val openReports = (safetyReportsState as? UiState.Success)?.data?.count { it.statusEnum() == ReportStatus.OPEN } ?: 0
        val activeInv = allModerationFiles.count { !it.deletedAccount && (it.investigationActive || it.suspendedUntilInvestigationResolved) }
        val pendingSuspReq = suspensionRequests.count { it.statusEnum() == SuspensionRequestStatus.PENDING }
        val pendingAppeals = supportTickets.count { it.isSuspensionAppeal() && it.staffResponse.isBlank() }
        val unreadAdmin = visibleAdminNotifications.count { !it.read }
        val pendingDevices = allDeviceRecords.count { it.isPendingStaffReview() || it.isTimedSuspended(nowClockMs) }
        val pendingDeleted = allModerationFiles.count { it.deletedAccount && !it.deletedFileDecision.equals("KEPT", ignoreCase = true) }
        val unreadStaffSafety = visibleAdminNotifications.count {
            !it.read && it.typeEnum() in setOf(
                com.example.data.AdminNotificationType.ADULT_TO_MINOR_DM,
                com.example.data.AdminNotificationType.BOUNCE_EVASION_DEVICE_SUSPENSION,
                com.example.data.AdminNotificationType.AUTOMOD_ROOM_FLOOD_SUSPENSION,
                com.example.data.AdminNotificationType.RETURNING_REPORTED_DEVICE,
                com.example.data.AdminNotificationType.DELETED_ACCOUNT_WITH_REPORTS
            )
        }
        when {
            staffCapabilities.isAdmin ->
                openReports + activeInv + pendingSuspReq + pendingAppeals + unreadAdmin + pendingDevices + pendingDeleted + businessHelpThreads.size + unreadAlerts.size
            staffCapabilities.isStaff ->
                openReports + activeInv + pendingAppeals + unreadStaffSafety + pendingDevices + businessHelpThreads.size + unreadAlerts.size
            else ->
                unreadAlerts.size + if (myModerationFile?.hasUnacknowledgedWarning() == true) 1 else 0
        }
    }

    val isDeviceBannedNow: Boolean
        get() = !realStaffCapabilities.isAdmin && (
            bannedDevice?.active == true ||
                (bannedDevice == null && DeviceBanManager.isLocallyDeviceBanned(context))
            )

    val effectiveDeviceBanReason: String
        get() = bannedDevice?.reason?.ifBlank {
            DeviceBanManager.getLocalDeviceBanReason(context)
        } ?: DeviceBanManager.getLocalDeviceBanReason(context)

    val isCompanySubAccountLockedOut: Boolean = false

    val isLoginFeatureRestricted: Boolean
        get() = !realStaffCapabilities.isAdmin &&
            userProfile?.isFeatureRestricted(RestrictableFeature.LOGIN, nowClockMs) == true

    val isReturningDeviceFlagged: Boolean
        get() = !realStaffCapabilities.isStaff &&
            bannedDevice?.isFlaggedForUser(currentUserId) == true

    val isDeviceTimedSuspendedNow: Boolean
        get() = !realStaffCapabilities.isAdmin &&
            bannedDevice?.isTimedSuspended(nowClockMs) == true

    val isSuspendedNow: Boolean
        get() = !realStaffCapabilities.isAdmin && (
            isDeviceBannedNow ||
                isDeviceTimedSuspendedNow ||
                userProfile?.globallyBanned == true ||
                userProfile?.currentlySuspended(nowClockMs) == true ||
                myModerationFile?.isCurrentlySuspended(nowClockMs) == true ||
                isLoginFeatureRestricted
            )

    val isSubPttBlocked: Boolean
        get() = !realStaffCapabilities.isAdmin &&
            userProfile?.isFeatureRestricted(RestrictableFeature.PTT, nowClockMs) == true

    val currentViewedDmThreadId: String?
        get() = if (currentRoute == ROUTE_DM) backStackEntry?.arguments?.getString("threadId") else null

    val currentViewedRoomId: String?
        get() = if (currentRoute == ROUTE_ROOM) backStackEntry?.arguments?.getString("roomId") else null

    val proUserIds: Set<String> by derivedStateOf {
        buildSet {
            directoryEntries.forEach { entry ->
                if (entry.isProActive()) add(entry.userId)
            }
            val myDisguiseTier = realUserProfile?.customMembershipTier?.uppercase().orEmpty()
            val showMeAsPro = when {
                adminPreviewMode == AdminPreviewMode.FREE || adminPreviewMode == AdminPreviewMode.SUPPORT -> false
                adminPreviewMode == AdminPreviewMode.VOX_PRO || adminPreviewMode == AdminPreviewMode.VIP_PRO -> true
                myDisguiseTier in listOf("PRO", "VIP_PRO", "BUSINESS") -> true
                myDisguiseTier in listOf("FREE", "SUPPORT", "ADMIN") -> false
                else -> userProfile?.isProSubscriberOnly() == true || userProfile?.hasActiveInviteTrial(nowClockMs) == true
            }
            if (showMeAsPro) add(currentUserId) else remove(currentUserId)
        }
    }

    val customNameColorsByUserId: Map<String, String> by derivedStateOf {
        buildMap {
            directoryEntries.forEach { entry ->
                val adminAssignedHex = entry.adminUsernameColor.trim().uppercase()
                val disguiseHex = if (entry.isAdminIdentityDisguised()) {
                    entry.customNameColorHex.trim().uppercase()
                } else {
                    ""
                }
                val resolvedHex = adminAssignedHex.ifBlank { disguiseHex }
                if (resolvedHex.isNotBlank()) {
                    put(entry.userId, resolvedHex)
                }
            }
            val myAdminAssignedHex = realUserProfile?.adminUsernameColor?.trim()?.uppercase().orEmpty()
            val myDisguiseHex = if (
                realStaffCapabilities.isAdmin &&
                realUserProfile?.isAdminIdentityDisguised(realStaffCapabilities.tier) == true
            ) {
                realUserProfile?.customNameColorHex?.trim()?.uppercase().orEmpty()
            } else {
                ""
            }
            val resolvedMyHex = myAdminAssignedHex.ifBlank { myDisguiseHex }
            if (resolvedMyHex.isNotBlank() && currentUserId.isNotBlank()) {
                put(currentUserId, resolvedMyHex)
            } else if (currentUserId.isNotBlank()) {
                remove(currentUserId)
            }
        }
    }

    val vipBadgeUserIds: Set<String> by derivedStateOf {
        val _global = isGlobalVipProEventActive
        val nowMs = System.currentTimeMillis()
        buildSet {
            directoryEntries.forEach { entry ->
                if (entry.hasVipProfileBadge(nowMs)) add(entry.userId)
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
            if (showMeAsVip && currentUserId.isNotBlank()) add(currentUserId)
            else if (currentUserId.isNotBlank()) remove(currentUserId)
        }
    }

    val activeSpotlightFramesByUserId: Map<String, String> by derivedStateOf {
        val nowMs = System.currentTimeMillis()
        buildMap {
            directoryEntries.forEach { entry ->
                entry.activeSpotlightColorHex(nowMs)?.let { put(entry.userId, it) }
            }
            userProfile?.activeSpotlightColorHex(nowMs)?.let { put(currentUserId, it) }
        }
    }

    fun openGlobalCreateHub(mode: QuickCreateMode) {
        globalQuickCreateMode = mode
        showGlobalQuickCreateSheet = true
    }

    fun handleToggleDoNotDisturb(enabled: Boolean) {
        mainViewModel.setDoNotDisturb(enabled)
        LivePttSessionManager.setLockScreenDndEnabled(context, enabled)
    }

    fun handleAcceptFriendRequest(friendship: Friendship) {
        val viewerIsMinor = userProfile?.isMinor13To17() == true && !staffCapabilities.isStaff
        val requesterDir = directoryEntries.firstOrNull { it.userId == friendship.requesterId }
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

    fun resolveCurrentOrigin(): Pair<String, NavOriginIcon> {
        val activeEntry = backStackEntry
        val route = activeEntry?.destination?.route
        return when (route) {
            ROUTE_DM -> {
                val tid = activeEntry.arguments?.getString("threadId").orEmpty()
                val thread = allDirectThreads.firstOrNull { it.id == tid }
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
            else -> "Chats" to NavOriginIcon.CHATS
        }
    }

    fun navigateForward(targetRoute: String, replaceRoom: Boolean = false) {
        val cleanRoute = targetRoute.trim()
        if (cleanRoute.isBlank()) return
        if (cleanRoute.startsWith("dm/") && !realStaffCapabilities.isAdmin) {
            userProfile?.featureRestrictionNotice(RestrictableFeature.VIEW_DMS, nowClockMs)?.let { notice ->
                scope.launch { snackbarHostState.showTopMessage(notice) }
                return
            }
        }
        val hasPendingStoryHop = NavigationBreadcrumbManager.pendingStoryResume.value != null &&
            NavigationBreadcrumbManager.currentOrigin.value?.isStoryOrigin == true
        if (!hasPendingStoryHop) {
            runCatching {
                val (originLabel, originIcon) = resolveCurrentOrigin()
                NavigationBreadcrumbManager.pushOrigin(originLabel, originIcon)
            }
        }
        runCatching {
            navController.navigate(cleanRoute) {
                if (replaceRoom) {
                    popUpTo(ROUTE_ROOM) { inclusive = true }
                }
                launchSingleTop = true
            }
        }.onFailure { err ->
            Log.e("VoxAppState", "Navigation failed for route: $cleanRoute", err)
            scope.launch {
                snackbarHostState.showTopMessage("Could not open screen (${err.javaClass.simpleName})")
            }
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
                    ROUTE_PROFILE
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

    fun openPostViewer(post: ProfilePost, openComments: Boolean = false) {
        notifViewerStory = null
        notifViewerStoryOpenComments = false
        notifViewerOpenComments = openComments
        notifViewerPost = post
    }

    fun openStoryViewer(story: ProfilePost, openComments: Boolean = false) {
        notifViewerPost = null
        notifViewerOpenComments = false
        notifViewerStoryOpenComments = openComments
        notifViewerStory = story
    }

    companion object {
        private fun computeInitialNeedsPermissionsSetup(context: Context, currentUserId: String): Boolean {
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
            return missingMicOrVideo || needsFirstSetup
        }
    }
}

@Composable
internal fun rememberVoxAppState(
    mainViewModel: MainViewModel,
    currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialEmailVerified: Boolean,
    firestoreDatabaseId: String,
    pendingDmThreadId: String?,
    onConsumePendingDmThread: () -> Unit,
    pendingUserProfileId: String?,
    onConsumePendingUserProfile: () -> Unit,
    pendingRoomId: String?,
    onConsumePendingRoom: () -> Unit,
    pendingAddUserPttThreadId: String?,
    onConsumePendingAddUserPttThread: () -> Unit,
    pendingAddUserVoiceCallThreadId: String?,
    onConsumePendingAddUserVoiceCallThread: () -> Unit,
    pendingAcceptVoiceCallThreadId: String?,
    onConsumePendingAcceptVoiceCallThread: () -> Unit,
    pendingAcceptLivePttInviteThreadId: String?,
    onConsumePendingAcceptLivePttInviteThread: () -> Unit,
    isInPipMode: Boolean,
    onEnterPipMode: () -> Unit,
    onRequestAdminRelogin: () -> Unit
): VoxAppState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val playBillingManager = remember(context) { PlayBillingManager(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val deviceHash = remember(context) {
        try {
            DeviceBanManager.getDeviceHash(context)
        } catch (e: Exception) {
            Log.e("VoxAppState", "getDeviceHash failed", e)
            "unknown_device"
        }
    }
    val referralDeviceId = remember(context) {
        try {
            DeviceIdHelper.getDeviceId(context)
        } catch (e: Exception) {
            Log.e("VoxAppState", "getDeviceId failed", e)
            ""
        }
    }

    val isInPipModeState = androidx.compose.runtime.rememberUpdatedState(isInPipMode)
    val pendingDmThreadIdState = androidx.compose.runtime.rememberUpdatedState(pendingDmThreadId)
    val pendingUserProfileIdState = androidx.compose.runtime.rememberUpdatedState(pendingUserProfileId)
    val pendingRoomIdState = androidx.compose.runtime.rememberUpdatedState(pendingRoomId)
    val pendingAddUserPttThreadIdState = androidx.compose.runtime.rememberUpdatedState(pendingAddUserPttThreadId)
    val pendingAddUserVoiceCallThreadIdState = androidx.compose.runtime.rememberUpdatedState(pendingAddUserVoiceCallThreadId)
    val pendingAcceptVoiceCallThreadIdState = androidx.compose.runtime.rememberUpdatedState(pendingAcceptVoiceCallThreadId)
    val pendingAcceptLivePttInviteThreadIdState = androidx.compose.runtime.rememberUpdatedState(pendingAcceptLivePttInviteThreadId)

    val backStackEntryState = navController.currentBackStackEntryAsState()
    val isClearingOnLoginState = AppConnectionShutdownManager.isClearingOnLogin.collectAsStateWithLifecycle()
    val realStaffCapabilitiesState = mainViewModel.realStaffCapabilities.collectAsStateWithLifecycle()
    val staffCapabilitiesState = mainViewModel.staffCapabilities.collectAsStateWithLifecycle()
    val adminPreviewModeState = mainViewModel.adminPreviewMode.collectAsStateWithLifecycle()
    val realUserProfileState = mainViewModel.realUserProfileState.collectAsStateWithLifecycle()
    val userProfileState = mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val directThreadsState = mainViewModel.directThreadsState.collectAsStateWithLifecycle()
    val friendshipsState = mainViewModel.friendshipsState.collectAsStateWithLifecycle()
    val friendshipsLoadedFromServerState = mainViewModel.friendshipsLoadedFromServer.collectAsStateWithLifecycle()
    val directoryEntriesState = mainViewModel.userDirectoryState.collectAsStateWithLifecycle()
    val activeStoriesState = mainViewModel.activeStoriesState.collectAsStateWithLifecycle()
    val myFollowingState = mainViewModel.myFollowingState.collectAsStateWithLifecycle()
    val isPublishingPostState = mainViewModel.isPublishingPost.collectAsStateWithLifecycle()
    val isUpdatingProfilePhotoState = mainViewModel.isUpdatingPhoto.collectAsStateWithLifecycle()
    val isWalletBusyState = mainViewModel.isProcessingWallet.collectAsStateWithLifecycle()
    val isUploadingReelState = mainViewModel.isUploadingReel.collectAsStateWithLifecycle()
    val isNewAccountSessionState = mainViewModel.isNewAccountSession.collectAsStateWithLifecycle()
    val publicRoomsState = mainViewModel.publicRoomsState.collectAsStateWithLifecycle()
    val safetyReportsState = mainViewModel.safetyReportsState.collectAsStateWithLifecycle()
    val unreadAlertsState = mainViewModel.unreadAlertsState.collectAsStateWithLifecycle()
    val staffRolesState = mainViewModel.staffRolesState.collectAsStateWithLifecycle()
    val appConfigState = mainViewModel.appConfigState.collectAsStateWithLifecycle()
    val globalChatNoticeState = mainViewModel.globalChatNoticeState.collectAsStateWithLifecycle()
    val allUsersState = mainViewModel.allUsersState.collectAsStateWithLifecycle()
    val appBroadcastsState = mainViewModel.appBroadcastsState.collectAsStateWithLifecycle()
    val pendingRoomTransferState = mainViewModel.pendingRoomTransferState.collectAsStateWithLifecycle()
    val myModerationFileState = mainViewModel.myModerationFileState.collectAsStateWithLifecycle()
    val allModerationFilesState = mainViewModel.allModerationFilesState.collectAsStateWithLifecycle()
    val suspensionRequestsState = mainViewModel.suspensionRequestsState.collectAsStateWithLifecycle()
    val adminNotificationsState = mainViewModel.adminNotificationsState.collectAsStateWithLifecycle()
    val allDeviceRecordsState = mainViewModel.allDeviceRecordsState.collectAsStateWithLifecycle()
    val supportTicketsState = mainViewModel.supportTicketsState.collectAsStateWithLifecycle()
    val businessHelpThreadsState = mainViewModel.businessHelpThreadsState.collectAsStateWithLifecycle()
    val bannedDeviceFlow = remember(deviceHash, currentUserId) {
        mainViewModel.observeBannedDevice(deviceHash)
    }
    val bannedDeviceState = bannedDeviceFlow.collectAsStateWithLifecycle(initialValue = null)
    val deviceReferralTrialClaimFlow = remember(referralDeviceId, currentUserId) {
        mainViewModel.observeDeviceReferralTrialClaim(referralDeviceId)
    }
    val deviceReferralTrialClaimState = deviceReferralTrialClaimFlow.collectAsStateWithLifecycle(initialValue = null)
    val isLockScreenDndOnState = LivePttSessionManager.isLockScreenDndEnabled.collectAsStateWithLifecycle()
    val selectedAppThemeState = AppThemePreferences.selectedTheme.collectAsStateWithLifecycle()
    val pttAccentOverrideEnabledState = AppThemePreferences.pttAccentOverrideEnabled.collectAsStateWithLifecycle()
    val selectedAppLayoutState = AppLayoutPreferences.selectedLayout.collectAsStateWithLifecycle()
    val userHiddenNavTabsState = AppLayoutPreferences.hiddenNavTabs.collectAsStateWithLifecycle()
    val nowClockMs = rememberPresenceClockMillis()
    val nowClockMsState = androidx.compose.runtime.rememberUpdatedState(nowClockMs)

    return remember(mainViewModel, currentUserId) {
        VoxAppState(
            context = context,
            scope = scope,
            credentialManager = credentialManager,
            playBillingManager = playBillingManager,
            mainViewModel = mainViewModel,
            navController = navController,
            snackbarHostState = snackbarHostState,
            currentUserId = currentUserId,
            initialDisplayName = initialDisplayName,
            initialEmail = initialEmail,
            initialEmailVerified = initialEmailVerified,
            firestoreDatabaseId = firestoreDatabaseId,
            deviceHash = deviceHash,
            referralDeviceId = referralDeviceId,
            isInPipModeState = isInPipModeState,
            onEnterPipMode = onEnterPipMode,
            onRequestAdminRelogin = onRequestAdminRelogin,
            pendingDmThreadIdState = pendingDmThreadIdState,
            onConsumePendingDmThread = onConsumePendingDmThread,
            pendingUserProfileIdState = pendingUserProfileIdState,
            onConsumePendingUserProfile = onConsumePendingUserProfile,
            pendingRoomIdState = pendingRoomIdState,
            onConsumePendingRoom = onConsumePendingRoom,
            pendingAddUserPttThreadIdState = pendingAddUserPttThreadIdState,
            onConsumePendingAddUserPttThread = onConsumePendingAddUserPttThread,
            pendingAddUserVoiceCallThreadIdState = pendingAddUserVoiceCallThreadIdState,
            onConsumePendingAddUserVoiceCallThread = onConsumePendingAddUserVoiceCallThread,
            pendingAcceptVoiceCallThreadIdState = pendingAcceptVoiceCallThreadIdState,
            onConsumePendingAcceptVoiceCallThread = onConsumePendingAcceptVoiceCallThread,
            pendingAcceptLivePttInviteThreadIdState = pendingAcceptLivePttInviteThreadIdState,
            onConsumePendingAcceptLivePttInviteThread = onConsumePendingAcceptLivePttInviteThread,
            _backStackEntry = backStackEntryState,
            _isClearingOnLogin = isClearingOnLoginState,
            _realStaffCapabilities = realStaffCapabilitiesState,
            _staffCapabilities = staffCapabilitiesState,
            _adminPreviewMode = adminPreviewModeState,
            _realUserProfileState = realUserProfileState,
            _userProfileState = userProfileState,
            _directThreadsState = directThreadsState,
            _friendships = friendshipsState,
            _friendshipsLoadedFromServer = friendshipsLoadedFromServerState,
            _directoryEntries = directoryEntriesState,
            _activeStories = activeStoriesState,
            _myFollowing = myFollowingState,
            _isPublishingPost = isPublishingPostState,
            _isUpdatingProfilePhoto = isUpdatingProfilePhotoState,
            _isWalletBusy = isWalletBusyState,
            _isUploadingReel = isUploadingReelState,
            _isNewAccountSession = isNewAccountSessionState,
            _publicRoomsState = publicRoomsState,
            _safetyReportsState = safetyReportsState,
            _unreadAlerts = unreadAlertsState,
            _staffRoles = staffRolesState,
            _appConfig = appConfigState,
            _globalChatNotice = globalChatNoticeState,
            _allUsers = allUsersState,
            _appBroadcasts = appBroadcastsState,
            _pendingRoomTransfer = pendingRoomTransferState,
            _myModerationFile = myModerationFileState,
            _allModerationFiles = allModerationFilesState,
            _suspensionRequests = suspensionRequestsState,
            _adminNotifications = adminNotificationsState,
            _allDeviceRecords = allDeviceRecordsState,
            _supportTickets = supportTicketsState,
            _businessHelpThreads = businessHelpThreadsState,
            _bannedDevice = bannedDeviceState,
            _deviceReferralTrialClaim = deviceReferralTrialClaimState,
            _isLockScreenDndOn = isLockScreenDndOnState,
            _selectedAppTheme = selectedAppThemeState,
            _pttAccentOverrideEnabled = pttAccentOverrideEnabledState,
            _selectedAppLayout = selectedAppLayoutState,
            _userHiddenNavTabs = userHiddenNavTabsState,
            _nowClockMs = nowClockMsState
        )
    }
}
