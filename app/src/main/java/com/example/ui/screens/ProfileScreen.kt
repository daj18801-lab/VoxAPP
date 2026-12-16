package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockPerson
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.VoxChatBlockRow
import com.example.ui.components.VoxChatBlockSectionHeader
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CreatorSubscription
import com.example.data.DirectoryEntry
import com.example.data.DmAccessPass
import android.widget.Toast
import com.example.data.AdminPreviewMode
import com.example.data.DmPolicy
import com.example.data.Friendship
import com.example.data.PointTransaction
import com.example.data.PointTransactionType
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.ProfilePost
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.ReferralRecord
import com.example.data.ReportCategory
import com.example.data.SpotlightFrameColor
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserFollow
import com.example.data.UserProfile
import com.example.data.UserSex
import com.example.data.formatLastSeenMinutesAgo
import com.example.data.UsernamePolicy
import com.example.data.formatUsdCents
import com.example.media.LivePttSessionManager
import com.example.media.LockScreenPttActivity
import com.example.media.PrivateCallForegroundService
import com.example.media.UsageQuotaManager
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.DirectMessageSyncWorker
import com.example.notifications.LockScreenBackgroundPreset
import com.example.notifications.LockScreenLayoutOption
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.MinutePackType
import com.example.ui.components.DailyLoginStreakCard
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.FullScreenPhotoDialog
import com.example.ui.components.GiftedProPassStoreCard
import com.example.ui.components.InviteFriendReferralCard
import com.example.ui.components.MinutePacksStoreCard
import com.example.ui.components.MyPhotoLightboxDialog
import com.example.ui.components.MyProfileFeedModeToggle
import com.example.ui.components.MyProfilePhotoGridTile
import com.example.ui.components.MyProfilePhotosEmptyState
import com.example.ui.components.PostCommentsDialog
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.ProMemberBadge
import com.example.ui.components.EditProfilePostDialog
import com.example.ui.components.ProfilePostCard
import com.example.ui.components.PttCustomizationShopCard
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.SharePostDialog
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.SpotlightFrameShopCard
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.TopBarSafetyShieldButton
import com.example.ui.components.UserConnectionItem
import com.example.ui.components.UserConnectionRowCard
import com.example.ui.components.UserConnectionsListDialog
import com.example.ui.components.VipProTabsAndDiscoveryCard
import com.example.ui.components.VipProUsernameColorCard
import com.example.ui.components.VipProfileBadge
import com.example.ui.components.VoxProfileCoverBanner
import com.example.ui.components.VoxWelcomeGuideDialog
import com.example.ui.components.encodeImageUriToBase64Jpeg
import com.example.ui.components.parseHexColor
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.resolveConnectionItemsFromUserIds
import com.example.ui.components.usernameColor
import com.example.widget.VoxPttWidgetHelper
import com.example.ui.theme.AvatarAccentHexPalette
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppLayoutPreferences
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.AppThemePreferences
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.RoomLeaderPurpleDark
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.readableOnCurrentTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    userEmail: String,
    staffCapabilities: StaffCapabilities,
    friendsCount: Int,
    followersCount: Int = 0,
    followingCount: Int = 0,
    myFollowers: List<UserFollow> = emptyList(),
    myFollowing: List<UserFollow> = emptyList(),
    acceptedFriendships: List<Friendship> = emptyList(),
    myPostsState: UiState<List<ProfilePost>>,
    mySubscriptions: List<CreatorSubscription>,
    myTransactions: List<PointTransaction>,
    allTransactionsForAdmin: List<PointTransaction>,
    paidDmMembersForMe: List<DmAccessPass>,
    isPublishingPost: Boolean,
    isUpdatingPhoto: Boolean,
    isProcessingWallet: Boolean,
    initialTabIndex: Int = 0,
    onUpdateProfilePhoto: (String) -> Unit,
    onCreatePost: (
        text: String,
        imageBase64: String,
        locked: Boolean,
        boostToTop: Boolean,
        onInsufficientPoints: () -> Unit,
        onPosted: () -> Unit
    ) -> Unit,
    onBoostPost: (ProfilePost, onInsufficientPoints: () -> Unit) -> Unit,
    onObservePostComments: (String) -> Flow<List<PostComment>>,
    onAddPostComment: (ProfilePost, String, () -> Unit) -> Unit,
    onEditPostComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    onDeletePostComment: (String, String) -> Unit,
    onSharePostToFeed: (ProfilePost, String, () -> Unit) -> Unit,
    onExternalSharePost: (ProfilePost) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onPeekUserProfile: (String) -> Unit = onOpenUserProfile,
    onToggleLikePost: (ProfilePost) -> Unit,
    onEditPost: (ProfilePost, String, String?, () -> Unit) -> Unit = { _, _, _, _ -> },
    onDeletePost: (ProfilePost) -> Unit,
    onBuyPoints: (Long) -> Unit,
    onBuyMinutePackPoints: (MinutePackType, onInsufficientPoints: () -> Unit) -> Unit = { _, _ -> },
    onBuyMinutePackPlay: (MinutePackType) -> Unit = {},
    onOpenGiftMinutePack: (MinutePackType) -> Unit = {},
    onUpgradeToProPlay: () -> Unit = {},
    onUpgradeToVipProPlay: () -> Unit = {},
    onActivateProWithPoints: () -> Unit = {},
    onActivateVipProWithPoints: () -> Unit = {},
    onCancelOwnMembership: (reason: String, onCompleted: () -> Unit) -> Unit = { _, _ -> },
    onBoostMyProfile: (onInsufficientPoints: () -> Unit) -> Unit = {},
    onSelectOrBuyPttTheme: (PttThemeStyle, onInsufficientPoints: () -> Unit) -> Unit = { _, _ -> },
    onSelectOrBuyPttChirp: (PttChirpStyle, onInsufficientPoints: () -> Unit) -> Unit = { _, _ -> },
    onBuySpotlightFrame: (SpotlightFrameColor, onInsufficientPoints: () -> Unit) -> Unit = { _, _ -> },
    profileViews: List<com.example.data.ProfileViewRecord> = emptyList(),
    onUnlockProfileViewers: (onInsufficientPoints: () -> Unit) -> Unit = {},
    onSetPriorityChirpOptIn: (Boolean) -> Unit = {},
    incomingReferral: ReferralRecord? = null,
    invitedReferrals: List<ReferralRecord> = emptyList(),
    userEmailVerified: Boolean = false,
    onRedeemReferralCode: (String) -> Unit = {},
    onClaimReferralProMilestone: (Int) -> Unit = {},
    playBillingManager: com.example.billing.PlayBillingManager? = null,
    onSetDmPolicy: (DmPolicy) -> Unit,
    onSetStoryFriendsOnly: (Boolean) -> Unit = {},
    onSetHiddenFromDiscovery: (Boolean) -> Unit = {},
    vipHiddenNavTabs: Set<String> = emptySet(),
    appConfigHiddenTabs: Set<String> = emptySet(),
    onToggleVipProHiddenTab: (String, Boolean) -> Unit = { _, _ -> },
    onKickPaidDmMember: (senderId: String, senderName: String) -> Unit,
    onRequestAgeVerification: () -> Unit,
    onSaveProfile: (
        displayName: String,
        handle: String,
        bio: String,
        avatarColorHex: String,
        pushToTalkPreferred: Boolean,
        darkThemePreferred: Boolean,
        invisibleModePreferred: Boolean,
        sex: UserSex,
        age: Long
    ) -> Unit,
    onSelectVipProNameColor: (String) -> Unit = {},
    onSaveBio: (String, () -> Unit) -> Unit = { _, _ -> },
    onChangeAppearanceStatus: (PresenceStatus) -> Unit = {},
    onSignOut: () -> Unit,
    safetyBadgeCount: Int = 0,
    onOpenSafety: () -> Unit = {},
    realStaffCapabilities: StaffCapabilities = staffCapabilities,
    realUserProfile: UserProfile? = userProfile,
    adminPreviewMode: AdminPreviewMode = AdminPreviewMode.ADMIN,
    onSelectAdminPreviewMode: (AdminPreviewMode) -> Unit = {},
    onSaveAdminCustomIdentity: (String, String, String) -> Unit = { _, _, _ -> },
    canManageCompany: Boolean = false,
    isCompanySupervisor: Boolean = false,
    onOpenCompanyConsole: () -> Unit = {},
    onJoinCompanySubAccount: (subName: String, accessCode: String) -> Unit = { _, _ -> },
    directoryEntries: List<DirectoryEntry> = emptyList(),
    acceptedFriendIds: Set<String> = emptySet(),
    liveRoomHostIds: Set<String> = emptySet(),
    onGiftProPass: (
        targetUserId: String,
        targetName: String,
        giftNote: String,
        onInsufficientPoints: () -> Unit,
        onGifted: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteAccount: (
        onCompleted: (hadReports: Boolean) -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _ -> },
    onTogglePostReaction: (ProfilePost, String) -> Unit = { _, _ -> },
    isRoomsTabHidden: Boolean = true,
    onReplyPostComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)? = null,
    onTogglePostCommentReaction: ((String, String, String) -> Unit)? = null,
    onReportContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)? = null,
    canNavigateBackTab: Boolean = false,
    onNavigateBackTab: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex) } // 0 = My Posts, 1 = Settings & Points, 2 = My Friends
    var activeConnectionsPopup by remember { mutableStateOf<String?>(null) } // "FOLLOWERS" or "FOLLOWING"
    var showJoinCompanyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var showFullAvatar by remember { mutableStateOf(false) }
    var showEditBioDialog by remember { mutableStateOf(false) }
    var bioDialogDraft by remember { mutableStateOf("") }
    var reportTarget by remember { mutableStateOf<ReportContentTarget?>(null) }
    val nowPresenceMs = rememberPresenceClockMillis(intervalMs = 15_000L)
    val myDirectoryEntry = remember(directoryEntries, currentUserId) {
        directoryEntries.firstOrNull { it.userId == currentUserId }
    }
    val effectiveFollowersCount = maxOf(followersCount, myFollowers.size)
    val effectiveFollowingCount = maxOf(followingCount, myFollowing.size)
    val myFriendConnectionItems = remember(
        acceptedFriendIds,
        acceptedFriendships,
        directoryEntries,
        currentUserId,
        staffCapabilities.isStaff,
        nowPresenceMs
    ) {
        val dirByUid = directoryEntries.associateBy { it.userId }
        val friendshipByOtherUid = acceptedFriendships
            .filter { it.isAccepted() }
            .associateBy { it.otherUserId(currentUserId) }
        val allFriendUids = (acceptedFriendIds + friendshipByOtherUid.keys)
            .filter { it.isNotBlank() && it != currentUserId }
            .distinct()
        allFriendUids.map { uid ->
            val entry = dirByUid[uid]
            val f = friendshipByOtherUid[uid]
            if (entry != null) {
                UserConnectionItem(
                    userId = uid,
                    displayName = entry.effectiveDisplayName().ifBlank { f?.otherName(currentUserId)?.ifBlank { "Friend" } ?: "Friend" },
                    handle = entry.handle,
                    bio = entry.bio,
                    colorHex = entry.avatarColorHex.ifBlank { f?.otherColorHex(currentUserId)?.ifBlank { "#0088FF" } ?: "#0088FF" },
                    photoBase64 = entry.photoBase64,
                    tier = entry.tierEnum(),
                    isPro = entry.isProActive(nowPresenceMs) && !entry.tierEnum().isStaff(),
                    presenceStatus = entry.displayedStatusFor(
                        viewerIsStaff = staffCapabilities.isStaff,
                        nowMillis = nowPresenceMs
                    )
                )
            } else {
                UserConnectionItem(
                    userId = uid,
                    displayName = f?.otherName(currentUserId)?.ifBlank { "VOX Friend" } ?: "VOX Friend",
                    handle = f?.otherHandle(currentUserId).orEmpty(),
                    colorHex = f?.otherColorHex(currentUserId)?.ifBlank { "#0088FF" } ?: "#0088FF",
                    tier = f?.otherTier(currentUserId) ?: StaffTier.USER
                )
            }
        }.sortedWith(
            compareByDescending<UserConnectionItem> { it.presenceStatus == PresenceStatus.ONLINE }
                .thenBy { it.displayName.lowercase() }
        )
    }
    val effectiveFriendsCount = maxOf(friendsCount, myFriendConnectionItems.size)
    var showNeedPointsForBoostDialog by remember { mutableStateOf(false) }
    var activeCommentsPost by remember { mutableStateOf<ProfilePost?>(null) }
    var editingPost by remember { mutableStateOf<ProfilePost?>(null) }
    var activeSharePost by remember { mutableStateOf<ProfilePost?>(null) }
    var reactionUsersTarget by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var settingsSubTab by remember { mutableIntStateOf(0) } // 0=Profile, 1=VIP & Points, 2=PTT & Alerts, 3=Privacy & Team
    var activeLegalPolicySheet by remember { mutableStateOf<com.example.ui.components.LegalPolicyType?>(null) }
    var vipSectionTab by remember { mutableIntStateOf(0) } // 0=Membership, 1=Wallet & Shop, 2=Rewards
    var walletShopSubTab by remember { mutableIntStateOf(0) } // 0=Buy Points, 1=Shop & Boost, 2=Gift Pro, 3=Activity
    var pttAlertsSectionTab by remember { mutableIntStateOf(0) } // 0=PTT Controls, 1=Alerts, 2=Themes & Sounds
    var expandLockScreenLayoutSection by remember { mutableStateOf(false) }
    var expandLockScreenBgSection by remember { mutableStateOf(false) }
    var expandKeepAwakeSection by remember { mutableStateOf(false) }

    var dmNotificationsEnabled by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isDmNotificationsEnabled(context))
    }
    var smartwatchDmEnabled by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isSmartwatchDmEnabled(context))
    }
    var friendAttentionAlertsEnabled by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isFriendAttentionAlertsEnabled(context))
    }
    var friendOnlineNotifyEnabled by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isFriendOnlineNotifyEnabled(context))
    }
    var readReceiptsEnabled by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isReadReceiptsEnabled(context))
    }
    val volumeDownPttEnabled by LivePttSessionManager.isVolumeDownPttEnabled.collectAsStateWithLifecycle()
    val volumeDownVoiceNoteEnabled by LivePttSessionManager.isVolumeDownVoiceNoteEnabled.collectAsStateWithLifecycle()
    val lockScreenPttEnabled by LivePttSessionManager.isLockScreenPttEnabled.collectAsStateWithLifecycle()
    var lockScreenRecentDmEnabled by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isLockScreenRecentDmEnabled(context))
    }
    var lockScreenBgPresetId by remember {
        mutableStateOf(DirectMessageNotificationPrefs.getLockScreenBgPresetId(context))
    }
    var lockScreenLayoutId by remember {
        mutableStateOf(DirectMessageNotificationPrefs.getLockScreenLayoutId(context))
    }
    var lockScreenBgPhotoBase64 by remember {
        mutableStateOf(DirectMessageNotificationPrefs.getLockScreenBgPhotoBase64(context))
    }
    var isEncodingLockScreenBg by remember { mutableStateOf(false) }
    var keepCpuAwakeEnabled by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isKeepCpuAwakeEnabled(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(
            runCatching {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                pm?.isIgnoringBatteryOptimizations(context.packageName) == true
            }.getOrDefault(false)
        )
    }
    val backgroundFloatingPttBubbleEnabled by LivePttSessionManager.isBackgroundFloatingPttBubbleEnabled.collectAsStateWithLifecycle()
    var canDrawOverlayPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        )
    }
    var pendingEnableBgFloatingPttAfterOverlay by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                lockScreenLayoutId = DirectMessageNotificationPrefs.getLockScreenLayoutId(context)
                isBatteryUnrestricted = runCatching {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    pm?.isIgnoringBatteryOptimizations(context.packageName) == true
                }.getOrDefault(false)
                val overlayNow = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                    runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
                canDrawOverlayPermission = overlayNow
                if (pendingEnableBgFloatingPttAfterOverlay) {
                    pendingEnableBgFloatingPttAfterOverlay = false
                    LivePttSessionManager.setBackgroundFloatingPttBubbleEnabled(context, overlayNow)
                } else if (LivePttSessionManager.isBackgroundFloatingPttBubbleEnabled.value && !overlayNow) {
                    LivePttSessionManager.setBackgroundFloatingPttBubbleEnabled(context, false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var pttBeepSilenced by remember {
        mutableStateOf(DirectMessageNotificationPrefs.isPttBeepSilenced(context))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(DirectMessageNotificationHelper.hasNotificationPermission(context))
    }
    val dmNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            dmNotificationsEnabled = true
            DirectMessageNotificationPrefs.setDmNotificationsEnabled(context, true)
            DirectMessageNotificationHelper.ensureChannel(context)
            DirectMessageSyncWorker.schedule(context)
        }
    }

    // Post composer state
    var postText by remember { mutableStateOf("") }
    var postBgColorHex by remember { mutableStateOf("") }
    var postTextColorHex by remember { mutableStateOf("") }
    var draftPostPhotoBase64 by remember { mutableStateOf("") }
    var boostPostOnCreate by remember { mutableStateOf(false) }
    var isEncodingPostPhoto by remember { mutableStateOf(false) }

    // Profile editor state
    var displayName by remember { mutableStateOf(userProfile?.displayName ?: "") }
    var handle by remember { mutableStateOf(userProfile?.handle ?: "") }
    var bio by remember { mutableStateOf(userProfile?.bio ?: "") }
    var avatarColorHex by remember { mutableStateOf(userProfile?.avatarColorHex ?: "#0088FF") }
    var pushToTalkPreferred by remember { mutableStateOf(userProfile?.pushToTalkPreferred ?: true) }
    var nightModeEnabled by remember { mutableStateOf(userProfile?.nightModeEnabled ?: false) }
    LaunchedEffect(Unit) {
        AppThemePreferences.ensureLoaded(context)
        AppLayoutPreferences.ensureLoaded(context)
    }
    val selectedAppTheme by AppThemePreferences.selectedTheme.collectAsStateWithLifecycle()
    val canUseCustomThemes = userProfile?.hasCustomAppThemes(staffCapabilities.tier) ?: staffCapabilities.isStaff
    val activeAppTheme = remember(selectedAppTheme, nightModeEnabled, canUseCustomThemes) {
        AppThemePreferences.resolveTheme(selectedAppTheme, nightModeEnabled, canUseCustomThemes)
    }
    val selectedAppLayout by AppLayoutPreferences.selectedLayout.collectAsStateWithLifecycle()
    val canUseCustomAppLayouts = userProfile?.canCustomizeAppLayout(staffCapabilities.tier) ?: staffCapabilities.isStaff
    val activeAppLayout = remember(selectedAppLayout, canUseCustomAppLayouts) {
        AppLayoutPreferences.resolveLayout(selectedAppLayout, canUseCustomAppLayouts)
    }
    var showVipLayoutUpgradeDialog by remember { mutableStateOf(false) }
    var showQuickLayoutDialog by remember { mutableStateOf(false) }
    var invisibleModePreferred by remember { mutableStateOf(userProfile?.invisibleModePreferred ?: false) }
    var selectedSex by remember { mutableStateOf(userProfile?.sexEnum() ?: UserSex.UNSPECIFIED) }
    var ageInput by remember {
        mutableStateOf(
            userProfile?.effectiveAge()?.takeIf { it in 13..120 }?.toString().orEmpty()
        )
    }

    LaunchedEffect(userProfile?.userId, userProfile?.updatedAt) {
        if (userProfile != null) {
            displayName = userProfile.displayName
            handle = userProfile.handle
            bio = userProfile.bio
            avatarColorHex = userProfile.avatarColorHex
            pushToTalkPreferred = userProfile.pushToTalkPreferred
            nightModeEnabled = userProfile.nightModeEnabled
            invisibleModePreferred = userProfile.invisibleModePreferred
            selectedSex = userProfile.sexEnum()
            ageInput = userProfile.effectiveAge().takeIf { it in 13..120 }?.toString().orEmpty()
        }
    }

    // Zero-permission Android Photo Picker for Profile Picture
    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeImageUriToBase64Jpeg(
                    context = context,
                    uri = uri,
                    squareCrop = true,
                    maxBase64Chars = 132_000
                )
                if (!encoded.isNullOrBlank()) {
                    onUpdateProfilePhoto(encoded)
                }
            }
        }
    }

    // Zero-permission Android Photo Picker for Post Picture
    val postPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingPostPhoto = true
                val encoded = encodeImageUriToBase64Jpeg(
                    context = context,
                    uri = uri,
                    squareCrop = false,
                    maxBase64Chars = 440_000
                )
                isEncodingPostPhoto = false
                if (!encoded.isNullOrBlank()) {
                    draftPostPhotoBase64 = encoded
                }
            }
        }
    }

    // Zero-permission Android Photo Picker for VOX Pro Custom Lock Screen Background
    val lockScreenBgPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingLockScreenBg = true
                val encoded = encodeImageUriToBase64Jpeg(
                    context = context,
                    uri = uri,
                    squareCrop = false,
                    maxBase64Chars = 900_000
                )
                isEncodingLockScreenBg = false
                if (!encoded.isNullOrBlank()) {
                    lockScreenBgPhotoBase64 = encoded
                    lockScreenBgPresetId = LockScreenBackgroundPreset.CUSTOM_PHOTO.id
                    DirectMessageNotificationPrefs.setLockScreenBgPhotoBase64(context, encoded)
                    DirectMessageNotificationPrefs.setLockScreenBgPresetId(
                        context,
                        LockScreenBackgroundPreset.CUSTOM_PHOTO.id
                    )
                    Toast.makeText(context, "Custom lock screen background saved!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not load photo. Please try another image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var camGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> micGranted = granted }

    val camLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> camGranted = granted }

    val myPosts = (myPostsState as? UiState.Success)?.data.orEmpty()
    val myPhotoPosts = remember(myPosts) {
        myPosts.filter { it.imageBase64.isNotBlank() && !it.isStory() }
    }
    var myFeedMode by remember { mutableIntStateOf(0) } // 0 = All Posts, 1 = My Photos
    var viewingPhotoPostId by remember { mutableStateOf<String?>(null) }
    val currentPhotoBase64 = userProfile?.photoBase64.orEmpty()
    val profileListState = rememberLazyListState()
    var optimisticAppearance by remember(userProfile?.appearanceStatus) {
        mutableStateOf<PresenceStatus?>(null)
    }
    val currentAppearanceStatus = optimisticAppearance
        ?: userProfile?.appearanceStatusEnum()
        ?: PresenceStatus.ONLINE
    val isAutoIdleActive = currentAppearanceStatus == PresenceStatus.ONLINE && myDirectoryEntry?.autoIdle == true
    val ownEffectiveStatus = if (isAutoIdleActive) PresenceStatus.IDLE else currentAppearanceStatus
    val ownIdleSinceMillis = remember(myDirectoryEntry?.idleSinceMillis, myDirectoryEntry?.autoIdle, currentUserId, currentAppearanceStatus) {
        when {
            currentAppearanceStatus == PresenceStatus.IDLE -> {
                val fromDir = myDirectoryEntry?.idleSinceMillis ?: 0L
                val fromPrefs = DirectMessageNotificationPrefs.getManualIdleSinceMillis(context, currentUserId)
                when {
                    fromDir > 0L -> fromDir
                    fromPrefs > 0L -> fromPrefs
                    else -> 0L
                }
            }
            isAutoIdleActive -> myDirectoryEntry?.idleSinceMillis ?: 0L
            else -> 0L
        }
    }
    val ownIdleLastSeenText = if (ownEffectiveStatus == PresenceStatus.IDLE && ownIdleSinceMillis > 0L) {
        formatLastSeenMinutesAgo(ownIdleSinceMillis, nowPresenceMs)
    } else {
        null
    }
    var showQuickStatusMenu by remember { mutableStateOf(false) }
    var showWelcomeGuide by remember { mutableStateOf(false) }
    val tabHistory = remember { mutableStateListOf<Pair<Int, Int>>() }

    fun navigateProfileSubTab(nextTab: Int, nextSubTab: Int = settingsSubTab) {
        if (nextTab != selectedTab || (nextTab == 1 && nextSubTab != settingsSubTab)) {
            tabHistory.add(selectedTab to settingsSubTab)
            if (tabHistory.size > 20) tabHistory.removeAt(0)
        }
        selectedTab = nextTab
        if (nextTab == 1) {
            settingsSubTab = nextSubTab
        }
    }

    val hasAnyOpenOverlay = reportTarget != null ||
        showFullAvatar ||
        viewingPhotoPostId != null ||
        reactionUsersTarget != null ||
        activeCommentsPost != null ||
        editingPost != null ||
        activeSharePost != null ||
        activeConnectionsPopup != null ||
        showEditBioDialog ||
        showDeleteAccountDialog ||
        showNeedPointsForBoostDialog ||
        showJoinCompanyDialog ||
        showWelcomeGuide ||
        showQuickStatusMenu ||
        showQuickLayoutDialog

    BackHandler(
        enabled = hasAnyOpenOverlay ||
            (selectedTab == 0 && myFeedMode == 1) ||
            tabHistory.isNotEmpty() ||
            canNavigateBackTab
    ) {
        when {
            reportTarget != null -> reportTarget = null
            showFullAvatar -> showFullAvatar = false
            reactionUsersTarget != null -> reactionUsersTarget = null
            activeCommentsPost != null -> activeCommentsPost = null
            editingPost != null -> editingPost = null
            activeSharePost != null -> activeSharePost = null
            viewingPhotoPostId != null -> viewingPhotoPostId = null
            activeConnectionsPopup != null -> activeConnectionsPopup = null
            showEditBioDialog -> showEditBioDialog = false
            showDeleteAccountDialog -> if (!isDeletingAccount) showDeleteAccountDialog = false
            showNeedPointsForBoostDialog -> showNeedPointsForBoostDialog = false
            showJoinCompanyDialog -> showJoinCompanyDialog = false
            showWelcomeGuide -> showWelcomeGuide = false
            showQuickStatusMenu -> showQuickStatusMenu = false
            showQuickLayoutDialog -> showQuickLayoutDialog = false
            selectedTab == 0 && myFeedMode == 1 -> myFeedMode = 0
            tabHistory.isNotEmpty() -> {
                val (prevTab, prevSub) = tabHistory.removeAt(tabHistory.lastIndex)
                selectedTab = prevTab
                settingsSubTab = prevSub
            }
            canNavigateBackTab -> onNavigateBackTab?.invoke()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val vox = VoxTheme.colors
        // Sticky Compact Profile Header & Single-Row Chat-Style Navigation Pills
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
        ) {
            val isNarrowPane = maxWidth < 355.dp
            Surface(
                color = vox.cardSurface,
                shadowElevation = if (vox.isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_sticky_header")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isNarrowPane) 10.dp else 16.dp,
                                vertical = if (isNarrowPane) 8.dp else 10.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isNarrowPane) 5.dp else 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isNarrowPane) "Profile" else "My Profile",
                                style = (if (isNarrowPane) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                                    .copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // Compact live status pill (tap to switch status from anywhere in Profile)
                            Box(modifier = Modifier.weight(1f, fill = false)) {
                                val statusColor = when (currentAppearanceStatus) {
                                    PresenceStatus.ONLINE -> SafetyEmerald
                                    PresenceStatus.IDLE -> ModAmber
                                    PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    onClick = { showQuickStatusMenu = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = statusColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                                    modifier = Modifier.testTag("profile_header_status_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (isNarrowPane) 6.dp else 8.dp,
                                            vertical = if (isNarrowPane) 3.dp else 4.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PresenceStatusDot(status = currentAppearanceStatus, size = 6.dp)
                                        Text(
                                            text = if (!isNarrowPane && !ownIdleLastSeenText.isNullOrBlank()) {
                                                "${currentAppearanceStatus.label} · $ownIdleLastSeenText"
                                            } else {
                                                currentAppearanceStatus.label
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (isNarrowPane) 10.sp else 11.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = statusColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                val statusMenuPopup = VoxTheme.popupStyle
                                androidx.compose.material3.DropdownMenu(
                                    expanded = showQuickStatusMenu,
                                    onDismissRequest = { showQuickStatusMenu = false },
                                    shape = statusMenuPopup.menuShape,
                                    containerColor = statusMenuPopup.surfaceColor(vox),
                                    shadowElevation = statusMenuPopup.shadowElevation,
                                    border = statusMenuPopup.borderStroke(vox)
                                ) {
                                    PresenceStatus.entries.forEach { option ->
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    PresenceStatusDot(status = option, size = 9.dp)
                                                    Text(
                                                        text = option.label,
                                                        fontWeight = if (currentAppearanceStatus == option) {
                                                            FontWeight.ExtraBold
                                                        } else {
                                                            FontWeight.Medium
                                                        }
                                                    )
                                                }
                                            },
                                            onClick = {
                                                showQuickStatusMenu = false
                                                optimisticAppearance = option
                                                onChangeAppearanceStatus(option)
                                            },
                                            modifier = Modifier.testTag("profile_quick_status_${option.name}")
                                        )
                                    }
                                }
                            }
                        }

                        val headerBtnSize = if (isNarrowPane) 32.dp else 38.dp
                        val headerIconSize = if (isNarrowPane) 16.dp else 19.dp
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isNarrowPane) 4.dp else 6.dp)
                        ) {
                            Surface(
                                onClick = { showQuickLayoutDialog = true },
                                shape = CircleShape,
                                color = if (canUseCustomAppLayouts && activeAppLayout != AppLayoutOption.FLOATING_PILL) {
                                    vox.activePillStart
                                } else {
                                    vox.iconCircleContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (canUseCustomAppLayouts && activeAppLayout != AppLayoutOption.FLOATING_PILL) {
                                        vox.activePillStart
                                    } else {
                                        vox.cardBorder
                                    }
                                ),
                                modifier = Modifier
                                    .size(headerBtnSize)
                                    .testTag("profile_top_layout_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = "Choose App Layout",
                                        tint = if (canUseCustomAppLayouts && activeAppLayout != AppLayoutOption.FLOATING_PILL) {
                                            vox.activePillContent
                                        } else if (canUseCustomAppLayouts) {
                                            vox.iconCircleContent
                                        } else {
                                            ModAmber
                                        },
                                        modifier = Modifier.size(headerIconSize)
                                    )
                                }
                            }
                            Surface(
                                onClick = { showWelcomeGuide = true },
                                shape = CircleShape,
                                color = vox.iconCircleContainer,
                                border = BorderStroke(1.dp, vox.cardBorder),
                                modifier = Modifier
                                    .size(headerBtnSize)
                                    .testTag("profile_top_help_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.HelpOutline,
                                        contentDescription = "Open VOX Quick Tour",
                                        tint = vox.iconCircleContent,
                                        modifier = Modifier.size(headerIconSize)
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    navigateProfileSubTab(nextTab = 1, nextSubTab = 0)
                                    scope.launch { profileListState.animateScrollToItem(0) }
                                },
                                shape = CircleShape,
                                color = if (selectedTab == 1) {
                                    vox.activePillStart
                                } else {
                                    vox.iconCircleContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedTab == 1) vox.activePillStart else vox.cardBorder
                                ),
                                modifier = Modifier
                                    .size(headerBtnSize)
                                    .testTag("profile_top_settings_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Open Profile Settings",
                                        tint = if (selectedTab == 1) vox.activePillContent else vox.iconCircleContent,
                                        modifier = Modifier.size(if (isNarrowPane) 16.dp else 18.dp)
                                    )
                                }
                            }
                            TopBarSafetyShieldButton(
                                badgeCount = safetyBadgeCount,
                                onClick = onOpenSafety,
                                circleSize = if (isNarrowPane) 32.dp else 36.dp,
                                iconSize = if (isNarrowPane) 16.dp else 18.dp,
                                touchWidth = if (isNarrowPane) 34.dp else 44.dp
                            )
                        }
                    }

                    // All 5 Profile Quick Navigation Buttons Fit Cleanly Side-by-Side (No Horizontal Scrolling)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isNarrowPane) 6.dp else 10.dp)
                            .padding(bottom = 10.dp)
                            .testTag("profile_top_icon_tabs"),
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrowPane) 3.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileNavPill(
                            label = "Posts",
                            count = myPosts.size,
                            icon = Icons.Rounded.DynamicFeed,
                            selected = selectedTab == 0,
                            compact = isNarrowPane,
                            onClick = {
                                navigateProfileSubTab(nextTab = 0)
                                scope.launch { profileListState.animateScrollToItem(0) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_top_my_posts_tab")
                        )
                        ProfileNavPill(
                            label = "Friends",
                            count = effectiveFriendsCount,
                            icon = Icons.Rounded.Groups,
                            selected = selectedTab == 2,
                            compact = isNarrowPane,
                            onClick = {
                                navigateProfileSubTab(nextTab = 2)
                                scope.launch { profileListState.animateScrollToItem(0) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_tab_friends")
                        )
                        ProfileNavPill(
                            label = "VIP",
                            icon = Icons.Rounded.Stars,
                            selected = selectedTab == 1 && settingsSubTab == 1,
                            compact = isNarrowPane,
                            onClick = {
                                navigateProfileSubTab(nextTab = 1, nextSubTab = 1)
                                scope.launch { profileListState.animateScrollToItem(0) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_top_vip_tab")
                        )
                        ProfileNavPill(
                            label = "PTT",
                            icon = Icons.Rounded.Palette,
                            selected = selectedTab == 1 && settingsSubTab == 2,
                            compact = isNarrowPane,
                            onClick = {
                                navigateProfileSubTab(nextTab = 1, nextSubTab = 2)
                                scope.launch { profileListState.animateScrollToItem(0) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_top_ptt_tab")
                        )
                        ProfileNavPill(
                            label = "Settings",
                            icon = Icons.Rounded.Settings,
                            selected = selectedTab == 1 && (settingsSubTab == 0 || settingsSubTab == 3),
                            compact = isNarrowPane,
                            onClick = {
                                navigateProfileSubTab(
                                    nextTab = 1,
                                    nextSubTab = if (settingsSubTab != 3) 0 else 3
                                )
                                scope.launch { profileListState.animateScrollToItem(0) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_top_settings_tab")
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
        }

        LazyColumn(
            state = profileListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Profile Identity Card + Who Viewed Card shown cleanly on the Profile/Posts Overview tab
            if (selectedTab == 0) {
            item(key = "profile_hero") {
                VoxChatBlockRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            VoxProfileCoverBanner(
                                accentHex = avatarColorHex,
                                height = 72.dp
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 28.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.size(90.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Box(
                                            modifier = Modifier
                                                .size(84.dp)
                                                .clickable {
                                                    if (currentPhotoBase64.isNotBlank()) {
                                                        showFullAvatar = true
                                                    } else {
                                                        profilePhotoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                }
                                                .testTag("profile_avatar_box")
                                        ) {
                                            SpeakingAvatarCircle(
                                                displayName = displayName.ifBlank { "Host" },
                                                colorHex = avatarColorHex,
                                                speakingLevel = 0.35f,
                                                micActive = false,
                                                size = 80.dp,
                                                photoBase64 = currentPhotoBase64,
                                                userId = currentUserId
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(32.dp)
                                                    .clickable(enabled = !isUpdatingPhoto) {
                                                        profilePhotoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                    .testTag("change_profile_photo_fab")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (isUpdatingPhoto) {
                                                        CircularProgressIndicator(
                                                            color = Color.White,
                                                            strokeWidth = 2.dp,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CameraAlt,
                                                            contentDescription = "Change profile picture",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 48.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val isMyPro = userProfile?.isProSubscriberOnly() == true
                                        Text(
                                            text = displayName.ifBlank { "Studio Host" },
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = usernameColor(
                                                tier = staffCapabilities.tier,
                                                isPro = isMyPro,
                                                userId = currentUserId
                                            )
                                        )
                                        StaffTierBadge(tier = staffCapabilities.tier)
                                        if (userProfile?.hasVipProfileBadge(staffCapabilities.tier) == true) {
                                            VipProfileBadge(tier = staffCapabilities.tier)
                                        } else if (!staffCapabilities.isStaff && isMyPro) {
                                            ProMemberBadge(tier = staffCapabilities.tier)
                                        }
                                    }
                                    if (!staffCapabilities.isAdmin) {
                                        Text(
                                            text = "@${handle.ifBlank { "studio" }}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (userEmail.isNotBlank() && !staffCapabilities.isAdmin) {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val myDisplayedAge = userProfile?.effectiveAge() ?: 0
                                    val myDisplayedSex = userProfile?.sexEnum() ?: UserSex.UNSPECIFIED
                                    if (myDisplayedAge in 13..120 || myDisplayedSex != UserSex.UNSPECIFIED) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .testTag("profile_demographics_row")
                                        ) {
                                            if (myDisplayedAge in 13..120) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                                                    modifier = Modifier.testTag("profile_age_badge")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Cake,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = "Age $myDisplayedAge",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                            if (myDisplayedSex != UserSex.UNSPECIFIED) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                                                    modifier = Modifier.testTag("profile_gender_badge")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (myDisplayedSex == UserSex.FEMALE) Icons.Rounded.Female else Icons.Rounded.Male,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = myDisplayedSex.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.secondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                        // Dedicated Bio Section with Inline Edit Bio Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_bio_section")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Bio",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(
                                        onClick = {
                                            bioDialogDraft = bio
                                            showEditBioDialog = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("profile_edit_bio_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit bio",
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (bio.isBlank()) "Add Bio" else "Edit Bio",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                                Text(
                                    text = bio.ifBlank { "Write a short description about yourself…" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (bio.isBlank()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.testTag("profile_bio_text")
                                )
                            }
                        }

                        // Interactive Followers / Following / Posts / Friends Counts Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { activeConnectionsPopup = "FOLLOWERS" },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .testTag("profile_followers_count")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$effectiveFollowersCount",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Followers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                onClick = { activeConnectionsPopup = "FOLLOWING" },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .testTag("profile_following_count")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$effectiveFollowingCount",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Following",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    myFeedMode = 0
                                    navigateProfileSubTab(nextTab = 0)
                                    val targetIdx = if (myPhotoPosts.isNotEmpty() || currentPhotoBase64.isNotBlank()) 3 else 2
                                    scope.launch { profileListState.animateScrollToItem(targetIdx) }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selectedTab == 0) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    width = if (selectedTab == 0) 1.5.dp else 1.dp,
                                    color = if (selectedTab == 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .testTag("profile_posts_count")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${myPosts.size}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (selectedTab == 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = "Posts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedTab == 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    navigateProfileSubTab(nextTab = 2)
                                    scope.launch { profileListState.animateScrollToItem(0) }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selectedTab == 2) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    width = if (selectedTab == 2) 1.5.dp else 1.dp,
                                    color = if (selectedTab == 2) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .testTag("profile_friends_count")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$effectiveFriendsCount",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (selectedTab == 2) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Text(
                                        text = "Friends",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedTab == 2) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }

                        // Profile Views & Time Spent on App Strip
                        val totalProfileViewsCount = maxOf(
                            myDirectoryEntry?.profileViewCount ?: 0L,
                            profileViews.size.toLong()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_views_count_badge")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = "Profile views",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = "Profile Views",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = com.example.data.formatCompactViewCount(totalProfileViewsCount),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_time_spent_badge")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = "Time spent on app",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = "App Time",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = userProfile?.formattedTimeSpent() ?: "0s",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Appearance Status Picker (Online / Idle / Offline)
                        val selectedAppearance = currentAppearanceStatus
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_appearance_status_section")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Status",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        PresenceStatusDot(status = selectedAppearance, size = 9.dp)
                                        Text(
                                            text = if (!ownIdleLastSeenText.isNullOrBlank()) {
                                                "Appearing ${selectedAppearance.label} · $ownIdleLastSeenText"
                                            } else {
                                                "Appearing ${selectedAppearance.label}"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selectedAppearance == PresenceStatus.IDLE) {
                                                ModAmber
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.testTag("profile_idle_last_seen_timer")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PresenceStatus.entries.forEach { statusOption ->
                                        val isSelected = selectedAppearance == statusOption
                                        val activeAccent = when (statusOption) {
                                            PresenceStatus.ONLINE -> SafetyEmerald
                                            PresenceStatus.IDLE -> ModAmber
                                            PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Surface(
                                            onClick = {
                                                optimisticAppearance = statusOption
                                                onChangeAppearanceStatus(statusOption)
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isSelected) {
                                                activeAccent.copy(alpha = 0.18f)
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) activeAccent else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("profile_status_option_${statusOption.name}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 8.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                PresenceStatusDot(status = statusOption, size = 8.dp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = statusOption.label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                                    ),
                                                    color = if (isSelected) activeAccent else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "Choose how you appear to other members. Admins & Support always see your true status.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Points Pill + Change/Remove Photo Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SafetyEmerald.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        navigateProfileSubTab(nextTab = 1, nextSubTab = 1)
                                        scope.launch { profileListState.animateScrollToItem(0) }
                                    }
                                    .testTag("profile_points_pill")
                            ) {
                                Text(
                                    text = userProfile?.formattedPointsBalance() ?: "0 pts",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SafetyEmerald,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        profilePhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isUpdatingPhoto,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("change_profile_photo_button")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        if (currentPhotoBase64.isBlank()) "Add Photo" else "Change Photo",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                if (currentPhotoBase64.isNotBlank()) {
                                    TextButton(
                                        onClick = { onUpdateProfilePhoto("") },
                                        enabled = !isUpdatingPhoto,
                                        modifier = Modifier.testTag("remove_profile_photo_button")
                                    ) {
                                        Text("Remove", color = LiveCoral, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }

            // "Who Viewed My Profile" Teaser Card (Blurred for Free, Unlocked for VOX Pro / 2 pts)
            item(key = "who_viewed_my_profile_card") {
                com.example.ui.components.WhoViewedMyProfileCard(
                    userProfile = userProfile,
                    staffTier = staffCapabilities.tier,
                    profileViews = profileViews,
                    isProcessing = isProcessingWallet,
                    onUnlockWithPoints = {
                        onUnlockProfileViewers { showNeedPointsForBoostDialog = true }
                    },
                    onUpgradeToPro = {
                        navigateProfileSubTab(nextTab = 1, nextSubTab = 1)
                        scope.launch { profileListState.animateScrollToItem(0) }
                    },
                    onOpenUserProfile = onPeekUserProfile
                )
            }
            }

            if (selectedTab == 0) {
                // Posts / Photos Segmented Switcher
                item(key = "my_profile_feed_mode_toggle") {
                    MyProfileFeedModeToggle(
                        selectedMode = myFeedMode,
                        postsCount = myPosts.size,
                        photosCount = myPhotoPosts.size,
                        onSelectMode = { mode -> myFeedMode = mode }
                    )
                }

                // MY POSTS FEED OR MY PHOTOS GALLERY
                when (myPostsState) {
                    is UiState.Loading -> {
                        item(key = "my_posts_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "my_posts_error") {
                            VoxChatBlockRow {
                                Text(
                                    text = myPostsState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        if (myFeedMode == 1) {
                            // MY PHOTOS GALLERY GRID
                            if (myPhotoPosts.isEmpty()) {
                                item(key = "my_photos_empty") {
                                    MyProfilePhotosEmptyState(
                                        hasProfilePhoto = currentPhotoBase64.isNotBlank(),
                                        onViewProfilePhoto = { showFullAvatar = true }
                                    )
                                }
                            } else {
                                val photoRows = myPhotoPosts.chunked(3)
                                items(
                                    items = photoRows,
                                    key = { row -> "my_photo_row_${row.first().id}" }
                                ) { rowPosts ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowPosts.forEach { photoPost ->
                                            MyProfilePhotoGridTile(
                                                post = photoPost,
                                                onClick = { viewingPhotoPostId = photoPost.id },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowPosts.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else if (myPosts.isEmpty()) {
                            item(key = "my_posts_empty") {
                                VoxChatBlockRow(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DynamicFeed,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.empty_posts_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = stringResource(R.string.empty_posts_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(myPosts, key = { it.id }) { post ->
                                ProfilePostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    canDelete = true,
                                    latestAuthorPhotoBase64 = currentPhotoBase64,
                                    viewerIsAdultVerified = userProfile?.isAdult18Plus() == true,
                                    isProcessingUnlock = isProcessingWallet,
                                    onAuthorClick = null,
                                    onOriginalAuthorClick = onOpenUserProfile,
                                    onRequestAgeVerification = onRequestAgeVerification,
                                    onBoostPost = {
                                        onBoostPost(post) { showNeedPointsForBoostDialog = true }
                                    },
                                    onOpenComments = { activeCommentsPost = post },
                                    onSharePost = { activeSharePost = post },
                                    onToggleReaction = { emoji -> onTogglePostReaction(post, emoji) },
                                    onLongPressReaction = { emoji, uids -> reactionUsersTarget = emoji to uids },
                                    isStaffFreePerks = staffCapabilities.isStaff,
                                    onToggleLike = { onToggleLikePost(post) },
                                    canEdit = post.authorId == currentUserId,
                                    onEdit = { editingPost = post },
                                    onDelete = { onDeletePost(post) },
                                    edgeToEdge = true
                                )
                            }
                        }
                    }
                }
            } else if (selectedTab == 2) {
                // TAB 2: MY FRIENDS LIST
                item(key = "my_friends_header") {
                    VoxChatBlockSectionHeader(
                        title = "My Friends",
                        count = effectiveFriendsCount,
                        trailing = {
                            TextButton(
                                onClick = { navigateProfileSubTab(nextTab = 0) },
                                modifier = Modifier.testTag("profile_friends_back_to_posts")
                            ) {
                                Text("View My Posts")
                            }
                        }
                    )
                }
                if (myFriendConnectionItems.isEmpty()) {
                    item(key = "my_friends_empty") {
                        VoxChatBlockRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No friends yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (isRoomsTabHidden) {
                                        "Add friends from Discover or the Chat tab and they will appear here."
                                    } else {
                                        "Add friends from chat rooms, Discover, or the Chat tab and they will appear here."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(myFriendConnectionItems, key = { "my_friend_${it.userId}" }) { friendItem ->
                        UserConnectionRowCard(
                            item = friendItem,
                            currentUserId = currentUserId,
                            testTag = "profile_friend_row_${friendItem.userId}",
                            onClick = { onOpenUserProfile(friendItem.userId) }
                        )
                    }
                }
            } else {
                // TAB 1: SETTINGS & POINTS — ORGANIZED INTO 4 CLEAN SUB-TABS (ALL FIT WITHOUT SCROLLING)
                item(key = "settings_sub_tabs") {
                    val subTabs = listOf(
                        Triple(0, "Profile", Icons.Rounded.Person),
                        Triple(1, "VIP & Points", Icons.Rounded.Stars),
                        Triple(2, "PTT & Alerts", Icons.Rounded.RecordVoiceOver),
                        Triple(3, "Privacy", Icons.Rounded.Security)
                    )
                    ProfileCompactSegmentedBar(
                        tabs = subTabs,
                        selectedIndex = settingsSubTab,
                        onSelect = { navigateProfileSubTab(nextTab = 1, nextSubTab = it) },
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        containerTestTag = "profile_settings_sub_tabs",
                        itemTestTagPrefix = "profile_settings_subtab_"
                    )
                }

                when (settingsSubTab) {
                    0 -> {
                        // SUB-TAB 0: PROFILE, HARDWARE READINESS, 18+ VERIFICATION, RESTRICTIONS & SIGN OUT
                        if (!staffCapabilities.isAdmin && userProfile != null) {
                            val activeRestrictions = buildList {
                                if (userProfile.globallyBanned) add("Account Banned")
                                if (userProfile.currentlySuspended()) add("Suspended (${userProfile.remainingSuspensionLabel()} left)")
                                if (userProfile.disableCreateRoom) add("Creating Rooms Disabled")
                                if (userProfile.disableEnterRoom) add("Entering Rooms Disabled")
                                if (userProfile.disableMic) add("Microphone Disabled")
                                if (userProfile.disableVideo) add("Video Streaming Disabled")
                            }
                            if (activeRestrictions.isNotEmpty()) {
                                item(key = "restrictions_card") {
                                    VoxChatBlockRow(
                                        backgroundColor = LiveCoral.copy(alpha = 0.10f).compositeOver(vox.cardSurface),
                                        dividerColor = LiveCoral.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Active Account Restrictions",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = LiveCoral
                                            )
                                            Text(
                                                text = activeRestrictions.joinToString(" · "),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (staffCapabilities.isSupport && !staffCapabilities.canEnterInvisible) {
                            item(key = "support_inv_notice") {
                                val supportTint = usernameColor(StaffTier.SUPPORT)
                                VoxChatBlockRow(
                                    backgroundColor = supportTint.copy(alpha = 0.08f).compositeOver(vox.cardSurface),
                                    dividerColor = supportTint.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = "Invisible mode status",
                                            tint = usernameColor(StaffTier.SUPPORT)
                                        )
                                        Text(
                                            text = "Invisible room entry is currently off for your Support account. An Administrator can enable it for you anytime.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "edit_profile_identity_card") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = "Profile Identity",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Profile Identity",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                            )
                                            Text(
                                                text = "Name, handle, bio & Discovery details",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    val hasAdminStyledName = !staffCapabilities.isAdmin &&
                                        displayName == (userProfile?.displayName ?: "") &&
                                        (UsernamePolicy.containsSymbols(displayName) || displayName.length > UsernamePolicy.MAX_LENGTH)
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { raw ->
                                            displayName = if (staffCapabilities.isAdmin) {
                                                raw.take(UsernamePolicy.MAX_LENGTH)
                                            } else {
                                                UsernamePolicy.filterStandardInput(raw)
                                            }
                                        },
                                        label = { Text("Display Name") },
                                        supportingText = {
                                            Text(
                                                when {
                                                    staffCapabilities.isAdmin ->
                                                        "${displayName.length}/${UsernamePolicy.MAX_LENGTH} · Admin: symbols allowed"
                                                    hasAdminStyledName ->
                                                        "Admin-styled name · Editing enforces ${UsernamePolicy.MAX_LENGTH} chars max, no symbols"
                                                    else ->
                                                        "${displayName.length}/${UsernamePolicy.MAX_LENGTH} · Letters & numbers only (no symbols)"
                                                }
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profile_name_input")
                                    )

                                    OutlinedTextField(
                                        value = handle,
                                        onValueChange = { handle = it.replace(" ", "_").take(30) },
                                        label = { Text("Handle") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profile_handle_input")
                                    )

                                    OutlinedTextField(
                                        value = bio,
                                        onValueChange = { bio = it.take(200) },
                                        label = { Text("Bio") },
                                        minLines = 2,
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profile_bio_input")
                                    )

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                                    Text(
                                        text = "Discovery Info",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    OutlinedTextField(
                                        value = ageInput,
                                        onValueChange = { raw ->
                                            ageInput = raw.filter { it.isDigit() }.take(3)
                                        },
                                        label = { Text("Age (13+ · used for Discovery filters)") },
                                        placeholder = { Text("e.g. 22") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profile_age_input")
                                    )

                                    Text("Sex", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(UserSex.MALE, UserSex.FEMALE, UserSex.UNSPECIFIED).forEach { sexOption ->
                                            FilterChip(
                                                selected = selectedSex == sexOption,
                                                onClick = { selectedSex = sexOption },
                                                label = { Text(sexOption.label) },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier.testTag("profile_sex_chip_${sexOption.name}")
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                                    var isAvatarRingColorExpanded by rememberSaveable { mutableStateOf(false) }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { isAvatarRingColorExpanded = !isAvatarRingColorExpanded }
                                            .padding(vertical = 4.dp)
                                            .testTag("avatar_ring_color_collapsible_header")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(avatarColorHex))
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        )
                                        Text(
                                            text = "Avatar Ring Color",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (isAvatarRingColorExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isAvatarRingColorExpanded) "Collapse Avatar Ring Color" else "Expand Avatar Ring Color",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    AnimatedVisibility(visible = isAvatarRingColorExpanded) {
                                        FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AvatarAccentHexPalette.forEach { hex ->
                                                val swatch = parseHexColor(hex)
                                                val selected = avatarColorHex.equals(hex, ignoreCase = true)
                                                val checkTint = if (swatch.luminance() > 0.55f) Color.Black else Color.White
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .semantics { contentDescription = "Select avatar color $hex" }
                                                        .clip(CircleShape)
                                                        .clickable { avatarColorHex = hex }
                                                        .testTag("avatar_color_swatch_${hex.removePrefix("#")}"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(swatch)
                                                            .border(
                                                                width = if (selected) 3.dp else 1.dp,
                                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Black.copy(alpha = 0.18f),
                                                                shape = CircleShape
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = "Selected avatar color",
                                                                tint = checkTint,
                                                                modifier = Modifier.size(18.dp)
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

                        item(key = "settings_appearance_status_card") {
                            val selectedAppearance = currentAppearanceStatus
                            VoxChatBlockRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_appearance_status_section")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Presence Status",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            PresenceStatusDot(status = selectedAppearance, size = 9.dp)
                                            Text(
                                                text = if (!ownIdleLastSeenText.isNullOrBlank()) {
                                                    "Appearing ${selectedAppearance.label} · $ownIdleLastSeenText"
                                                } else {
                                                    "Appearing ${selectedAppearance.label}"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selectedAppearance == PresenceStatus.IDLE) {
                                                    ModAmber
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.testTag("settings_idle_last_seen_timer")
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PresenceStatus.entries.forEach { statusOption ->
                                            val isSelected = selectedAppearance == statusOption
                                            val activeAccent = when (statusOption) {
                                                PresenceStatus.ONLINE -> SafetyEmerald
                                                PresenceStatus.IDLE -> ModAmber
                                                PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            Surface(
                                                onClick = {
                                                    optimisticAppearance = statusOption
                                                    onChangeAppearanceStatus(statusOption)
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isSelected) {
                                                    activeAccent.copy(alpha = 0.18f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                },
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) activeAccent else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("settings_status_option_${statusOption.name}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 8.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    PresenceStatusDot(status = statusOption, size = 8.dp)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = statusOption.label,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                                        ),
                                                        color = if (isSelected) activeAccent else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Online enables automatic background & 15m screen-off idle tracking. Choosing Idle or Offline overrides all automatic status changes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item(key = "edit_profile_defaults_card") {
                            var isAppearanceDefaultsExpanded by rememberSaveable { mutableStateOf(false) }
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { isAppearanceDefaultsExpanded = !isAppearanceDefaultsExpanded }
                                            .testTag("appearance_stage_defaults_collapsible_header")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = "Appearance and Stage Defaults",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Appearance & Stage Defaults",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                            )
                                            Text(
                                                text = if (isAppearanceDefaultsExpanded) {
                                                    "Theme, layout, room entry & microphone defaults"
                                                } else {
                                                    "${activeAppTheme.label} · ${activeAppLayout.label} · Tap to expand"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isAppearanceDefaultsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (isAppearanceDefaultsExpanded) "Collapse Appearance and Stage Defaults" else "Expand Appearance and Stage Defaults",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    AnimatedVisibility(visible = isAppearanceDefaultsExpanded) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Palette,
                                                    contentDescription = "App Theme",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "App Theme",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = activeAppTheme.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (canUseCustomThemes) {
                                                "Pick a light or dark look for VOX — all custom themes unlocked"
                                            } else {
                                                "VOX Classic, Midnight & White/Black Blue are free · Upgrade to VOX Pro (\$7.99/mo) for all custom themes"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            contentPadding = PaddingValues(vertical = 2.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("app_theme_picker_row")
                                        ) {
                                            items(AppThemeOption.entries, key = { it.id }) { option ->
                                                val isSelected = activeAppTheme == option
                                                val isLocked = option.isProOnly && !canUseCustomThemes
                                                Surface(
                                                    onClick = {
                                                        if (isLocked) {
                                                            com.example.media.UsageQuotaManager.recordAndPromptLimitHit(
                                                                limitType = com.example.data.UsageLimitType.CUSTOM_THEME,
                                                                context = context,
                                                                showPopup = true,
                                                                customUsed = 0L,
                                                                customLimit = 0L
                                                            )
                                                        } else {
                                                            AppThemePreferences.setTheme(context, option)
                                                            nightModeEnabled = option.isDark
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                                        alpha = if (isSelected) 0.92f else if (isLocked) 0.32f else 0.45f
                                                    ),
                                                    border = BorderStroke(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outlineVariant
                                                        }
                                                    ),
                                                    modifier = Modifier
                                                        .width(126.dp)
                                                        .testTag("app_theme_option_${option.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(44.dp)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(option.previewBg)
                                                                .border(
                                                                    width = 1.dp,
                                                                    color = option.previewAccent.copy(alpha = 0.45f),
                                                                    shape = RoundedCornerShape(10.dp)
                                                                )
                                                                .padding(6.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxSize(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(22.dp)
                                                                        .clip(CircleShape)
                                                                        .background(option.previewAccent)
                                                                )
                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .height(7.dp)
                                                                            .clip(RoundedCornerShape(999.dp))
                                                                            .background(option.previewSurface)
                                                                    )
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth(0.68f)
                                                                            .height(5.dp)
                                                                            .clip(RoundedCornerShape(999.dp))
                                                                            .background(option.previewAccent.copy(alpha = 0.55f))
                                                                    )
                                                                }
                                                            }
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.CheckCircle,
                                                                    contentDescription = "${option.label} selected",
                                                                    tint = option.previewAccent,
                                                                    modifier = Modifier
                                                                        .align(Alignment.TopEnd)
                                                                        .size(16.dp)
                                                                )
                                                            } else if (isLocked) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(6.dp),
                                                                    color = Color.Black.copy(alpha = 0.72f),
                                                                    modifier = Modifier.align(Alignment.TopEnd)
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.Lock,
                                                                            contentDescription = "VOX Pro theme",
                                                                            tint = ModAmber,
                                                                            modifier = Modifier.size(10.dp)
                                                                        )
                                                                        Text(
                                                                            text = "PRO",
                                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                                            color = ModAmber
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        Text(
                                                            text = option.label,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.ExtraBold
                                                            ),
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (isLocked) "VOX Pro Theme" else if (option.isDark) "Dark · ${option.subtitle}" else "Light · ${option.subtitle}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isLocked) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Layers,
                                                    contentDescription = "App Layout",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "App Layout",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (canUseCustomAppLayouts) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    ModAmber.copy(alpha = 0.16f)
                                                }
                                            ) {
                                                Text(
                                                    text = if (canUseCustomAppLayouts) activeAppLayout.label else "VIP PRO",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (canUseCustomAppLayouts) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        ModAmber
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (canUseCustomAppLayouts) {
                                                "VIP Pro & Staff unlocked — switch how VOX navigates across screens"
                                            } else {
                                                "Floating Capsule & Classic Dock included — VIP Pro unlocks 6 extra layouts"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            contentPadding = PaddingValues(vertical = 2.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("app_layout_picker_row")
                                        ) {
                                            items(AppLayoutOption.entries, key = { it.id }) { layoutOption ->
                                                val isSelected = activeAppLayout == layoutOption
                                                val isLocked = layoutOption.isVipOrStaffOnly && !canUseCustomAppLayouts
                                                Surface(
                                                    onClick = {
                                                        if (isLocked) {
                                                            showVipLayoutUpgradeDialog = true
                                                        } else {
                                                            AppLayoutPreferences.setLayout(context, layoutOption)
                                                            Toast.makeText(
                                                                context,
                                                                "App layout switched to ${layoutOption.label}",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                                        alpha = if (isSelected) 0.92f else if (isLocked) 0.32f else 0.45f
                                                    ),
                                                    border = BorderStroke(
                                                        width = if (isSelected) 2.dp else 1.dp,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.outlineVariant
                                                        }
                                                    ),
                                                    modifier = Modifier
                                                        .width(136.dp)
                                                        .testTag("app_layout_option_${layoutOption.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        AppLayoutPreviewDiagram(
                                                            option = layoutOption,
                                                            isSelected = isSelected,
                                                            isLocked = isLocked
                                                        )
                                                        Text(
                                                            text = layoutOption.label,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.ExtraBold
                                                            ),
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (isLocked) "VIP Pro / Staff" else layoutOption.subtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isLocked) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    ToggleSettingRow(
                                        title = "Night Blue Dark Mode",
                                        subtitle = "Quick switch between light and dark themes",
                                        checked = activeAppTheme.isDark,
                                        onCheckedChange = { wantDark ->
                                            nightModeEnabled = wantDark
                                            val isBluePair = activeAppTheme == AppThemeOption.PURE_WHITE_BLUE ||
                                                activeAppTheme == AppThemeOption.PITCH_BLACK_BLUE
                                            val targetTheme = if (isBluePair) {
                                                if (wantDark) AppThemeOption.PITCH_BLACK_BLUE else AppThemeOption.PURE_WHITE_BLUE
                                            } else {
                                                if (wantDark) AppThemeOption.MIDNIGHT_DARK else AppThemeOption.CLASSIC_LIGHT
                                            }
                                            AppThemePreferences.setTheme(context, targetTheme)
                                        }
                                    )

                                    ToggleSettingRow(
                                        title = "Default to Push-to-Talk",
                                        subtitle = "Hold button to transmit voice on stage",
                                        checked = pushToTalkPreferred,
                                        onCheckedChange = { pushToTalkPreferred = it }
                                    )

                                    ToggleSettingRow(
                                        title = "Floating PTT Bubble in Background",
                                        subtitle = when {
                                            backgroundFloatingPttBubbleEnabled && canDrawOverlayPermission ->
                                                "Compact draggable PTT bubble shows over other apps only while a live PTT session is active in the background"
                                            canDrawOverlayPermission ->
                                                "Off — enable to show a compact edge-snapped PTT bubble over other apps during background PTT"
                                            else ->
                                                "Off — optional; prompts for 'Display over other apps' permission when turned on"
                                        },
                                        checked = backgroundFloatingPttBubbleEnabled && canDrawOverlayPermission,
                                        switchTestTag = "setting_floating_ptt_bubble_bg_toggle",
                                        onCheckedChange = { wantEnabled ->
                                            if (!wantEnabled) {
                                                pendingEnableBgFloatingPttAfterOverlay = false
                                                LivePttSessionManager.setBackgroundFloatingPttBubbleEnabled(context, false)
                                            } else {
                                                val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                                                    runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
                                                canDrawOverlayPermission = granted
                                                if (granted) {
                                                    pendingEnableBgFloatingPttAfterOverlay = false
                                                    LivePttSessionManager.setBackgroundFloatingPttBubbleEnabled(context, true)
                                                } else {
                                                    pendingEnableBgFloatingPttAfterOverlay = true
                                                    val overlayIntent = Intent(
                                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                        Uri.parse("package:${context.packageName}")
                                                    ).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    runCatching {
                                                        context.startActivity(overlayIntent)
                                                    }.onFailure {
                                                        pendingEnableBgFloatingPttAfterOverlay = false
                                                        Toast.makeText(
                                                            context,
                                                            "Open Android Settings > Display over other apps to enable",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            }
                                        }
                                    )

                                    ToggleSettingRow(
                                        title = "Only allow friends to see my story",
                                        subtitle = "Keep your 24-hour Stories private to accepted friends and hide them from public Discovery",
                                        checked = userProfile?.storyFriendsOnly == true,
                                        onCheckedChange = onSetStoryFriendsOnly
                                    )

                                    if (staffCapabilities.effectiveCanEnterInvisible) {
                                        ToggleSettingRow(
                                            title = "Default to Ghost Entry (Invisible Mode)",
                                            subtitle = if (staffCapabilities.isAdmin) {
                                                "Enter rooms unseen — Main Admin can still use the mic while invisible"
                                            } else {
                                                "Enter rooms unseen — switch to Visible inside a room to use the mic"
                                            },
                                            checked = invisibleModePreferred,
                                            onCheckedChange = { invisibleModePreferred = it }
                                        )
                                    }
                                    }
                                    }

                                    Button(
                                        onClick = {
                                            val parsedAge = ageInput.trim().toLongOrNull()
                                                ?.takeIf { it in 13L..120L } ?: 0L
                                            onSaveProfile(
                                                displayName,
                                                handle,
                                                bio,
                                                avatarColorHex,
                                                pushToTalkPreferred,
                                                nightModeEnabled,
                                                invisibleModePreferred,
                                                selectedSex,
                                                parsedAge
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("save_profile_button")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Save Profile Preferences")
                                    }
                                }
                            }
                        }

                        // VERIFICATION & DEVICE READINESS CARD (grouped cleanly)
                        item(key = "verification_and_readiness_card") {
                            val isAdultVerified = userProfile?.isAdult18Plus() == true
                            VoxChatBlockRow(
                                dividerColor = if (isAdultVerified) vox.cardBorder else ModAmber.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_age_verification_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Verification & Device Permissions",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isAdultVerified) SafetyEmerald.copy(alpha = 0.14f) else ModAmber.copy(alpha = 0.16f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VerifiedUser,
                                                    contentDescription = "18+ age verification status",
                                                    tint = if (isAdultVerified) SafetyEmerald else ModAmber,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isAdultVerified) "18+ Verified" else "18+ Verification Required",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isAdultVerified) SafetyEmerald else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (isAdultVerified) {
                                                    "Born ${userProfile?.birthYear} · Verified for 18+ features"
                                                } else {
                                                    "Verify 18+ via Google Account or Play Age Signals"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!isAdultVerified) {
                                            Button(
                                                onClick = onRequestAgeVerification,
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ModAmber,
                                                    contentColor = Color.Black
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.testTag("settings_verify_age_button")
                                            ) {
                                                Text(
                                                    text = "Verify 18+",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                                    HardwarePermissionRow(
                                        icon = Icons.Rounded.Mic,
                                        title = "Microphone (Voice Stage)",
                                        granted = micGranted,
                                        onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                    )
                                    HardwarePermissionRow(
                                        icon = Icons.Rounded.Videocam,
                                        title = "Camera (Live Video Stream)",
                                        granted = camGranted,
                                        onRequest = { camLauncher.launch(Manifest.permission.CAMERA) }
                                    )
                                }
                            }
                        }

                        // LEGAL & POLICIES CARD (Terms of Service, Privacy Policy, VOX Policy)
                        item(key = "legal_policies_card") {
                            VoxChatBlockRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_legal_policies_card")
                            ) {
                                com.example.ui.components.SettingsLegalPoliciesCard(
                                    acceptedPolicyVersion = userProfile?.acceptedPolicyVersion.orEmpty(),
                                    onOpenTerms = {
                                        activeLegalPolicySheet = com.example.ui.components.LegalPolicyType.TERMS_OF_SERVICE
                                    },
                                    onOpenPrivacy = {
                                        activeLegalPolicySheet = com.example.ui.components.LegalPolicyType.PRIVACY_POLICY
                                    }
                                )
                            }
                        }

                        // ACCOUNT ACTIONS CARD
                        item(key = "account_actions_card") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Account",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCoral),
                                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                                            contentDescription = "Sign Out",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Sign Out")
                                    }
                                    if (!realStaffCapabilities.isAdmin) {
                                        Button(
                                            onClick = { showDeleteAccountDialog = true },
                                            enabled = !isDeletingAccount,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = LiveCoral.copy(alpha = 0.14f),
                                                contentColor = LiveCoral
                                            ),
                                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("delete_account_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteForever,
                                                contentDescription = "Delete Account",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Delete Account",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Admin accounts are protected from self-deletion. Regular members see the Delete Account button here.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("admin_delete_account_protected_note")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // SUB-TAB 1: VIP & POINTS — SUMMARY STRIP + 3 FOCUSED SECTIONS
                        item(key = "vip_points_summary_strip") {
                            val currentTier = userProfile?.effectiveProTier(staffCapabilities.tier) ?: ProTier.FREE
                            val balancePts = userProfile?.pointsBalance ?: 0L
                            val streakDays = userProfile?.loginStreakDays ?: 0
                            VoxChatBlockRow(
                                backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f).compositeOver(vox.cardSurface),
                                dividerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vip_points_summary_strip")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { vipSectionTab = 0 }
                                    ) {
                                        Text(
                                            text = when (currentTier) {
                                                ProTier.BUSINESS -> "Business"
                                                ProTier.VIP_PRO -> "VIP Pro"
                                                ProTier.PRO -> "VOX Pro"
                                                ProTier.FREE -> "Free"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Tier",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { vipSectionTab = 1 }
                                    ) {
                                        Text(
                                            text = "$balancePts pts",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = SafetyEmerald
                                        )
                                        Text(
                                            text = "Balance",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { vipSectionTab = 2 }
                                    ) {
                                        Text(
                                            text = "${streakDays}d",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ModAmber
                                        )
                                        Text(
                                            text = "Streak",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "vip_points_section_chips") {
                            val vipTabs = listOf(
                                Triple(0, "Membership", Icons.Rounded.CardMembership),
                                Triple(1, "Wallet & Shop", Icons.Rounded.AccountBalanceWallet),
                                Triple(2, "Rewards", Icons.Rounded.CardGiftcard)
                            )
                            ProfileCompactSegmentedBar(
                                tabs = vipTabs,
                                selectedIndex = vipSectionTab,
                                onSelect = { vipSectionTab = it },
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondary,
                                containerTestTag = "vip_points_section_chips",
                                itemTestTagPrefix = "vip_points_section_"
                            )
                        }

                        when (vipSectionTab) {
                            0 -> {
                                item(key = "pro_membership_card") {
                                    ProMembershipCard(
                                        userProfile = userProfile,
                                        staffCapabilities = staffCapabilities,
                                        isProcessingWallet = isProcessingWallet,
                                        playBillingManager = playBillingManager,
                                        isRoomsTabHidden = isRoomsTabHidden,
                                        onUpgradeToProPlay = onUpgradeToProPlay,
                                        onUpgradeToVipProPlay = onUpgradeToVipProPlay,
                                        onActivateProWithPoints = onActivateProWithPoints,
                                        onActivateVipProWithPoints = onActivateVipProWithPoints,
                                        onCancelOwnMembership = onCancelOwnMembership
                                    )
                                }
                                item(key = "vip_pro_username_color_card") {
                                    VipProUsernameColorCard(
                                        userProfile = userProfile,
                                        staffTier = staffCapabilities.tier,
                                        onSelectColorHex = onSelectVipProNameColor,
                                        onUpgradeToVipPro = onUpgradeToVipProPlay
                                    )
                                }
                                item(key = "vip_pro_tabs_and_discovery_card") {
                                    VipProTabsAndDiscoveryCard(
                                        userProfile = userProfile,
                                        staffTier = staffCapabilities.tier,
                                        hiddenNavTabs = vipHiddenNavTabs,
                                        appConfigHiddenTabs = appConfigHiddenTabs,
                                        onToggleHideTab = onToggleVipProHiddenTab,
                                        onSetHiddenFromDiscovery = onSetHiddenFromDiscovery,
                                        onUpgradeToVipPro = onUpgradeToVipProPlay,
                                        cardTestTag = "vip_pro_tabs_and_discovery_card"
                                    )
                                }
                            }
                            1 -> {
                                item(key = "wallet_shop_summary_header") {
                                    WalletShopSummaryHeaderCard(
                                        userProfile = userProfile,
                                        isAdmin = staffCapabilities.isAdmin,
                                        appOwnerRevenueCents = allTransactionsForAdmin.sumOf { it.platformShareCents },
                                        playBillingManager = playBillingManager
                                    )
                                }
                                item(key = "wallet_shop_sub_tabs") {
                                    val walletSections = listOf(
                                        Triple(0, "Minutes & Points", Icons.Rounded.AccountBalanceWallet),
                                        Triple(1, "Boost & Frames", Icons.Rounded.ShoppingBag),
                                        Triple(2, "Gift Perks", Icons.Rounded.CardGiftcard),
                                        Triple(3, "Activity", Icons.Rounded.History)
                                    )
                                    VoxChatBlockRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("wallet_shop_sub_tabs")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            walletSections.chunked(2).forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    rowItems.forEach { (idx, label, icon) ->
                                                        val selected = walletShopSubTab == idx
                                                        Surface(
                                                            onClick = { walletShopSubTab = idx },
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = if (selected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.surface
                                                            },
                                                            border = if (selected) {
                                                                null
                                                            } else {
                                                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                                            },
                                                            shadowElevation = if (selected) 2.dp else 0.dp,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .testTag("wallet_shop_sub_tab_$idx")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                                horizontalArrangement = Arrangement.Center,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Icon(
                                                                    imageVector = icon,
                                                                    contentDescription = label,
                                                                    tint = if (selected) {
                                                                        MaterialTheme.colorScheme.onPrimary
                                                                    } else {
                                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                                    },
                                                                    modifier = Modifier.size(17.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text(
                                                                    text = label,
                                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                                                    ),
                                                                    color = if (selected) {
                                                                        MaterialTheme.colorScheme.onPrimary
                                                                    } else {
                                                                        MaterialTheme.colorScheme.onSurface
                                                                    },
                                                                    maxLines = 1,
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
                                when (walletShopSubTab) {
                                    0 -> {
                                        item(key = "minute_packs_store_card") {
                                            MinutePacksStoreCard(
                                                userProfile = userProfile,
                                                isStaffFreePerks = staffCapabilities.isStaff,
                                                isProcessingWallet = isProcessingWallet,
                                                playBillingManager = playBillingManager,
                                                onBuyWithPoints = { pack ->
                                                    onBuyMinutePackPoints(pack) {
                                                        showNeedPointsForBoostDialog = true
                                                    }
                                                },
                                                onBuyWithPlay = onBuyMinutePackPlay,
                                                onOpenGiftPack = onOpenGiftMinutePack
                                            )
                                        }
                                        item(key = "points_wallet_card") {
                                            PointsWalletSettingsCard(
                                                currentUserId = currentUserId,
                                                userProfile = userProfile,
                                                isAdmin = staffCapabilities.isAdmin,
                                                isStaffFreePerks = staffCapabilities.isStaff,
                                                activeSubscriptions = mySubscriptions.filter { it.isCurrentlyActive() },
                                                recentTransactions = myTransactions.take(6),
                                                appOwnerRevenueCents = allTransactionsForAdmin.sumOf { it.platformShareCents },
                                                isProcessingWallet = isProcessingWallet,
                                                playBillingManager = playBillingManager,
                                                sectionMode = 0,
                                                onBuyPoints = onBuyPoints,
                                                onBoostMyProfile = {
                                                    onBoostMyProfile { showNeedPointsForBoostDialog = true }
                                                }
                                            )
                                        }
                                    }
                                    1 -> {
                                        item(key = "points_wallet_promote_card") {
                                            PointsWalletSettingsCard(
                                                currentUserId = currentUserId,
                                                userProfile = userProfile,
                                                isAdmin = staffCapabilities.isAdmin,
                                                isStaffFreePerks = staffCapabilities.isStaff,
                                                activeSubscriptions = emptyList(),
                                                recentTransactions = emptyList(),
                                                appOwnerRevenueCents = 0L,
                                                isProcessingWallet = isProcessingWallet,
                                                playBillingManager = playBillingManager,
                                                sectionMode = 1,
                                                onBuyPoints = onBuyPoints,
                                                onBoostMyProfile = {
                                                    onBoostMyProfile { showNeedPointsForBoostDialog = true }
                                                }
                                            )
                                        }
                                        item(key = "spotlight_frame_shop_card") {
                                            SpotlightFrameShopCard(
                                                userProfile = userProfile,
                                                isProcessingWallet = isProcessingWallet,
                                                isStaffFreePerks = staffCapabilities.isStaff,
                                                onBuySpotlightFrame = { color ->
                                                    onBuySpotlightFrame(color) { showNeedPointsForBoostDialog = true }
                                                }
                                            )
                                        }
                                    }
                                    2 -> {
                                        item(key = "gifted_pro_pass_store_card") {
                                            GiftedProPassStoreCard(
                                                currentUserId = currentUserId,
                                                userProfile = userProfile,
                                                directoryEntries = directoryEntries,
                                                acceptedFriendIds = acceptedFriendIds,
                                                liveRoomHostIds = liveRoomHostIds,
                                                isProcessingWallet = isProcessingWallet,
                                                onGiftProPass = { targetUserId, targetName, giftNote, onFinished ->
                                                    onGiftProPass(
                                                        targetUserId,
                                                        targetName,
                                                        giftNote,
                                                        {
                                                            onFinished()
                                                            showNeedPointsForBoostDialog = true
                                                        },
                                                        onFinished
                                                    )
                                                }
                                            )
                                        }
                                        item(key = "gift_minute_packs_banner") {
                                            VoxChatBlockRow(
                                                backgroundColor = ModAmber.copy(alpha = 0.08f).compositeOver(vox.cardSurface),
                                                dividerColor = ModAmber.copy(alpha = 0.45f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("store_gift_minute_packs_card")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Gift PTT or Voice Call Minutes",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Send 100, 200, or 500 PTT/Voice minutes (+ 7-day Custom Name Color & VIP Badge bundles) to any member. You can also long-press any username anywhere in VOX!",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Button(
                                                        onClick = { onOpenGiftMinutePack(MinutePackType.PTT_100) },
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = ModAmber,
                                                            contentColor = Color.Black
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .testTag("store_gift_minute_packs_button")
                                                    ) {
                                                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Gift Minutes to a Member", fontWeight = FontWeight.ExtraBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    else -> {
                                        item(key = "points_wallet_activity_card") {
                                            PointsWalletSettingsCard(
                                                currentUserId = currentUserId,
                                                userProfile = userProfile,
                                                isAdmin = staffCapabilities.isAdmin,
                                                isStaffFreePerks = staffCapabilities.isStaff,
                                                activeSubscriptions = mySubscriptions.filter { it.isCurrentlyActive() },
                                                recentTransactions = myTransactions.take(10),
                                                appOwnerRevenueCents = allTransactionsForAdmin.sumOf { it.platformShareCents },
                                                isProcessingWallet = isProcessingWallet,
                                                playBillingManager = playBillingManager,
                                                sectionMode = 3,
                                                onBuyPoints = onBuyPoints,
                                                onBoostMyProfile = {
                                                    onBoostMyProfile { showNeedPointsForBoostDialog = true }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                item(key = "daily_login_streak_card") {
                                    DailyLoginStreakCard(
                                        userProfile = userProfile,
                                        staffTier = staffCapabilities.tier
                                    )
                                }
                                item(key = "invite_friend_referral_card") {
                                    InviteFriendReferralCard(
                                        currentUserId = currentUserId,
                                        userProfile = userProfile,
                                        isEmailVerified = userEmailVerified,
                                        incomingReferral = incomingReferral,
                                        invitedReferrals = invitedReferrals,
                                        onRedeemReferralCode = onRedeemReferralCode,
                                        onClaimReferralProMilestone = onClaimReferralProMilestone
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        // SUB-TAB 2: PTT & ALERTS — ORGANIZED INTO 3 CLEAN SECTIONS
                        item(key = "ptt_alerts_section_chips") {
                            val pttTabs = listOf(
                                Triple(0, "PTT Controls", Icons.Rounded.RecordVoiceOver),
                                Triple(1, "Alerts", Icons.Rounded.NotificationsActive),
                                Triple(2, "Themes & Sounds", Icons.Rounded.Palette)
                            )
                            ProfileCompactSegmentedBar(
                                tabs = pttTabs,
                                selectedIndex = pttAlertsSectionTab,
                                onSelect = { pttAlertsSectionTab = it },
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedContentColor = MaterialTheme.colorScheme.onSecondary,
                                containerTestTag = "ptt_alerts_section_chips",
                                itemTestTagPrefix = "ptt_alerts_section_"
                            )
                        }

                        when (pttAlertsSectionTab) {
                            0 -> {
                                // 1. Compact Quick Toggles Card (Hardware + Lock Screen)
                                item(key = "user_ptt_volume_key_settings_card") {
                                    VoxChatBlockRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("user_ptt_hardware_settings_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VolumeUp,
                                                    contentDescription = "Quick PTT Controls",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = "Radio & Lock-Screen Toggles",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Box(modifier = Modifier.testTag("toggle_volume_down_ptt")) {
                                                ToggleSettingRow(
                                                    title = "Volume Key Push-to-Talk",
                                                    subtitle = if (volumeDownPttEnabled) "Hold Volume Down to talk" else "Volume keys control audio normally",
                                                    checked = volumeDownPttEnabled,
                                                    onCheckedChange = { enable ->
                                                        LivePttSessionManager.setVolumeDownPttEnabled(context, enable)
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                            Box(modifier = Modifier.testTag("toggle_volume_down_voice_note")) {
                                                ToggleSettingRow(
                                                    title = "Volume Down PTT Voice Note",
                                                    subtitle = if (volumeDownVoiceNoteEnabled) {
                                                        "Vol Down sends voice notes anywhere on app or lock screen (paused in PTT/calls/video)"
                                                    } else {
                                                        "Send voice notes with Volume Down when not on PTT, voice, or video"
                                                    },
                                                    checked = volumeDownVoiceNoteEnabled,
                                                    onCheckedChange = { enable ->
                                                        LivePttSessionManager.setVolumeDownVoiceNoteEnabled(context, enable)
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                            Box(modifier = Modifier.testTag("toggle_silence_ptt_beep")) {
                                                ToggleSettingRow(
                                                    title = "Silence PTT Beep",
                                                    subtitle = "Mute incoming walkie-talkie beep pings",
                                                    checked = pttBeepSilenced,
                                                    onCheckedChange = { silence ->
                                                        pttBeepSilenced = silence
                                                        LivePttSessionManager.setBeepSilenced(context, silence)
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                            Box(modifier = Modifier.testTag("toggle_lock_screen_ptt")) {
                                                ToggleSettingRow(
                                                    title = "Lock-Screen Push-to-Talk",
                                                    subtitle = "Show VOX radio over your lock screen",
                                                    checked = lockScreenPttEnabled,
                                                    onCheckedChange = { enable ->
                                                        LivePttSessionManager.setLockScreenPttEnabled(context, enable)
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                            Box(modifier = Modifier.testTag("toggle_lock_screen_recent_dm")) {
                                                ToggleSettingRow(
                                                    title = "Recent DM on Lock Screen",
                                                    subtitle = "Tap last DM & hold PTT to voice-reply",
                                                    checked = lockScreenRecentDmEnabled,
                                                    onCheckedChange = { enable ->
                                                        lockScreenRecentDmEnabled = enable
                                                        DirectMessageNotificationPrefs.setLockScreenRecentDmEnabled(context, enable)
                                                    }
                                                )
                                            }

                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                            // Compact 2-up Quick Actions Row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        if (!LockScreenPttActivity.launchPreview(context)) {
                                                            Toast.makeText(
                                                                context,
                                                                "Unable to open Lock Screen right now.",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("profile_preview_lock_screen_ptt_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Lock,
                                                        contentDescription = "Open Lock-Screen PTT",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = "Lock Screen",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = {
                                                        val msg = VoxPttWidgetHelper.requestPinPttWidget(context)
                                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("profile_add_ptt_widget_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Mic,
                                                        contentDescription = "Add Home Screen PTT Widget",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = "Home Widget",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 1b. Collapsible Lock Screen Layout Card (Same as App + VIP Pro / Staff layouts)
                                item(key = "user_ptt_lock_screen_layout_card") {
                                    val canChooseLockLayouts = userProfile?.canCustomizeLockScreenLayout(staffCapabilities.tier)
                                        ?: staffCapabilities.isStaff
                                    val requestedLockLayout = LockScreenLayoutOption.fromId(lockScreenLayoutId)
                                    val effectiveLockLayout = if (requestedLockLayout.requiresVipProOrStaff && !canChooseLockLayouts) {
                                        LockScreenLayoutOption.CLASSIC_WALKIE
                                    } else {
                                        requestedLockLayout
                                    }
                                    val vipColor = Color(0xFF7C3AED).readableOnCurrentTheme()

                                    VoxChatBlockRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("user_ptt_lock_screen_layout_card")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("lock_screen_layout_customization_section")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { expandLockScreenLayoutSection = !expandLockScreenLayoutSection }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                    .testTag("toggle_expand_lock_screen_layout"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(vipColor.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Tune,
                                                        contentDescription = "Lock Screen Layout",
                                                        tint = vipColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Lock Screen Layout",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = if (effectiveLockLayout == LockScreenLayoutOption.MATCH_APP_LAYOUT) {
                                                            "Style: Same as App (${activeAppLayout.label})"
                                                        } else {
                                                            "Style: ${effectiveLockLayout.label}"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (canChooseLockLayouts) {
                                                        vipColor.copy(alpha = 0.14f)
                                                    } else {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    }
                                                ) {
                                                    Text(
                                                        text = if (canChooseLockLayouts) {
                                                            if (staffCapabilities.isStaff) "Staff ✓" else "VIP Pro ✓"
                                                        } else {
                                                            "VIP Pro"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (canChooseLockLayouts) {
                                                            vipColor
                                                        } else {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        },
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (expandLockScreenLayoutSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = if (expandLockScreenLayoutSection) "Collapse layout options" else "Expand layout options",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            AnimatedVisibility(visible = expandLockScreenLayoutSection) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                                    Text(
                                                        text = if (canChooseLockLayouts) {
                                                            "Match your active App Layout automatically or pick a dedicated lock-screen layout."
                                                        } else {
                                                            "Match your active App Layout automatically, or upgrade to VIP Pro for dedicated lock-screen studio decks."
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )

                                                    LockScreenLayoutOption.entries.forEach { option ->
                                                        val isSelected = effectiveLockLayout == option
                                                        val isLocked = option.requiresVipProOrStaff && !canChooseLockLayouts
                                                        val isMatchAppOption = option == LockScreenLayoutOption.MATCH_APP_LAYOUT
                                                        val resolvedSubtitle = if (isMatchAppOption) {
                                                            "Auto-matches ${activeAppLayout.label} whenever you change your app layout."
                                                        } else {
                                                            option.description
                                                        }
                                                        Surface(
                                                            onClick = {
                                                                if (isLocked) {
                                                                    Toast.makeText(
                                                                        context,
                                                                        "VIP Pro membership or Staff/Admin access is required for ${option.label}.",
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                } else {
                                                                    if (isMatchAppOption) {
                                                                        AppLayoutPreferences.setResolvedLayoutCache(context, activeAppLayout)
                                                                    }
                                                                    lockScreenLayoutId = option.id
                                                                    DirectMessageNotificationPrefs.setLockScreenLayoutId(context, option.id)
                                                                    Toast.makeText(
                                                                        context,
                                                                        if (isMatchAppOption) {
                                                                            "Lock screen now matches App Layout (${activeAppLayout.label})"
                                                                        } else {
                                                                            "Lock screen layout set to ${option.label}"
                                                                        },
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = when {
                                                                isSelected -> vipColor.copy(alpha = 0.12f)
                                                                isLocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                                                            },
                                                            border = BorderStroke(
                                                                width = if (isSelected) 2.dp else 1.dp,
                                                                color = if (isSelected) {
                                                                    vipColor
                                                                } else {
                                                                    MaterialTheme.colorScheme.outlineVariant
                                                                }
                                                            ),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .heightIn(min = 76.dp)
                                                                .testTag("lock_screen_layout_option_${option.id.lowercase()}")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                            ) {
                                                                // Miniature visual layout preview thumbnail
                                                                LockScreenLayoutMiniPreview(
                                                                    option = option,
                                                                    matchedAppLayout = activeAppLayout
                                                                )

                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = option.label,
                                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                                            color = MaterialTheme.colorScheme.onSurface,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis,
                                                                            modifier = Modifier.weight(1f, fill = false)
                                                                        )
                                                                        Surface(
                                                                            shape = RoundedCornerShape(999.dp),
                                                                            color = if (option.requiresVipProOrStaff) {
                                                                                vipColor.copy(alpha = 0.15f)
                                                                            } else {
                                                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                                            }
                                                                        ) {
                                                                            Text(
                                                                                text = when {
                                                                                    isMatchAppOption -> "Auto-Sync"
                                                                                    option.requiresVipProOrStaff -> "VIP Pro"
                                                                                    else -> "Default"
                                                                                },
                                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                                color = if (option.requiresVipProOrStaff) vipColor else MaterialTheme.colorScheme.primary,
                                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                                            )
                                                                        }
                                                                    }
                                                                    Text(
                                                                        text = resolvedSubtitle,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        maxLines = 2,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }

                                                                when {
                                                                    isLocked -> Icon(
                                                                        imageVector = Icons.Rounded.Lock,
                                                                        contentDescription = "Requires VIP Pro or Staff",
                                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        modifier = Modifier.size(18.dp)
                                                                    )
                                                                    isSelected -> Icon(
                                                                        imageVector = Icons.Rounded.CheckCircle,
                                                                        contentDescription = "${option.label} active",
                                                                        tint = vipColor,
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    OutlinedButton(
                                                        onClick = {
                                                            if (!LockScreenPttActivity.launchPreview(context)) {
                                                                Toast.makeText(
                                                                    context,
                                                                    "Unable to preview Lock Screen right now.",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .testTag("profile_preview_lock_screen_layout_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Lock,
                                                            contentDescription = "Preview selected lock screen layout",
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = if (effectiveLockLayout == LockScreenLayoutOption.MATCH_APP_LAYOUT) {
                                                                "Preview Same as App (${activeAppLayout.label})"
                                                            } else {
                                                                "Preview ${effectiveLockLayout.label}"
                                                            },
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. Collapsible Lock Screen Background Card
                                item(key = "user_ptt_lock_screen_card") {
                                    val isProForLockBg = userProfile?.isProActive(staffCapabilities.tier) == true
                                    val activeLockBgPreset = LockScreenBackgroundPreset.fromId(lockScreenBgPresetId)
                                    val lockBgPreviewBitmap = rememberBase64ImageBitmap(lockScreenBgPhotoBase64)

                                    VoxChatBlockRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("user_ptt_lock_screen_card")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("lock_screen_bg_customization_section")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { expandLockScreenBgSection = !expandLockScreenBgSection }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                    .testTag("toggle_expand_lock_screen_bg"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Palette,
                                                        contentDescription = "Lock Screen Background",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Lock Screen Background",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = if (activeLockBgPreset == LockScreenBackgroundPreset.MATCH_APP_THEME) {
                                                            "Theme: Same as App (${activeAppTheme.label})"
                                                        } else {
                                                            "Theme: ${activeLockBgPreset.label}"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isProForLockBg) {
                                                        Color(0xFF0A58CA).copy(alpha = 0.14f)
                                                    } else {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    }
                                                ) {
                                                    Text(
                                                        text = if (isProForLockBg) "Pro ✓" else "Pro",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isProForLockBg) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        },
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (expandLockScreenBgSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = if (expandLockScreenBgSection) "Collapse background options" else "Expand background options",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            AnimatedVisibility(visible = expandLockScreenBgSection) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                                    // Dedicated option: Same theme as active App Theme
                                                    val isMatchAppSelected = activeLockBgPreset == LockScreenBackgroundPreset.MATCH_APP_THEME
                                                    val (appGradTop, appGradMid, appGradBottom) = remember(activeAppTheme) {
                                                        activeAppTheme.lockScreenGradientColors()
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            AppThemePreferences.setResolvedThemeCache(context, activeAppTheme)
                                                            lockScreenBgPresetId = LockScreenBackgroundPreset.MATCH_APP_THEME.id
                                                            DirectMessageNotificationPrefs.setLockScreenBgPresetId(
                                                                context,
                                                                LockScreenBackgroundPreset.MATCH_APP_THEME.id
                                                            )
                                                            Toast.makeText(
                                                                context,
                                                                "Lock screen now matches App Theme (${activeAppTheme.label})",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = if (isMatchAppSelected) {
                                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                        },
                                                        border = BorderStroke(
                                                            width = if (isMatchAppSelected) 2.dp else 1.dp,
                                                            color = if (isMatchAppSelected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.outlineVariant
                                                            }
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 54.dp)
                                                            .testTag("lock_screen_bg_preset_match_app_theme")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(36.dp)
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .background(
                                                                        Brush.verticalGradient(
                                                                            colors = listOf(appGradTop, appGradMid, appGradBottom)
                                                                        )
                                                                    )
                                                                    .border(
                                                                        width = 1.dp,
                                                                        color = Color.White.copy(alpha = 0.35f),
                                                                        shape = RoundedCornerShape(10.dp)
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Palette,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = "Same as App Theme",
                                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                                Text(
                                                                    text = "Auto-matches ${activeAppTheme.label} whenever you change app theme",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 2
                                                                )
                                                            }
                                                            if (isMatchAppSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.CheckCircle,
                                                                    contentDescription = "Matching App Theme active",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    val gradientPresets = remember {
                                                        LockScreenBackgroundPreset.entries.filter {
                                                            it != LockScreenBackgroundPreset.CUSTOM_PHOTO &&
                                                                it != LockScreenBackgroundPreset.MATCH_APP_THEME
                                                        }
                                                    }
                                                    LazyRow(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("lock_screen_bg_preset_row")
                                                    ) {
                                                        items(gradientPresets, key = { it.id }) { preset ->
                                                            val isSelected = activeLockBgPreset == preset
                                                            val locked = preset.requiresPro && !isProForLockBg
                                                            Surface(
                                                                onClick = {
                                                                    if (locked) {
                                                                        Toast.makeText(
                                                                            context,
                                                                            "VOX Pro membership is required to customize your lock screen background.",
                                                                            Toast.LENGTH_SHORT
                                                                        ).show()
                                                                    } else {
                                                                        lockScreenBgPresetId = preset.id
                                                                        DirectMessageNotificationPrefs.setLockScreenBgPresetId(context, preset.id)
                                                                        Toast.makeText(
                                                                            context,
                                                                            "Lock screen set to ${preset.label}",
                                                                            Toast.LENGTH_SHORT
                                                                        ).show()
                                                                    }
                                                                },
                                                                shape = RoundedCornerShape(12.dp),
                                                                border = BorderStroke(
                                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                                    color = if (isSelected) {
                                                                        MaterialTheme.colorScheme.primary
                                                                    } else {
                                                                        MaterialTheme.colorScheme.outlineVariant
                                                                    }
                                                                ),
                                                                modifier = Modifier
                                                                    .width(74.dp)
                                                                    .height(58.dp)
                                                                    .testTag("lock_screen_bg_preset_${preset.id.lowercase()}")
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(
                                                                            Brush.verticalGradient(
                                                                                colors = listOf(
                                                                                    parseHexColor(preset.topHex, Color(0xFF060B18)),
                                                                                    parseHexColor(preset.midHex, Color(0xFF0B162C)),
                                                                                    parseHexColor(preset.bottomHex, Color(0xFF050A14))
                                                                                )
                                                                            )
                                                                        )
                                                                        .padding(6.dp)
                                                                ) {
                                                                    if (locked) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.Lock,
                                                                            contentDescription = "Requires VOX Pro",
                                                                            tint = Color.White.copy(alpha = 0.85f),
                                                                            modifier = Modifier
                                                                                .size(13.dp)
                                                                                .align(Alignment.TopEnd)
                                                                        )
                                                                    } else if (isSelected) {
                                                                        Icon(
                                                                            imageVector = Icons.Rounded.CheckCircle,
                                                                            contentDescription = "Selected",
                                                                            tint = Color(0xFF38BDF8),
                                                                            modifier = Modifier
                                                                                .size(15.dp)
                                                                                .align(Alignment.TopEnd)
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = preset.label,
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                        color = Color.White,
                                                                        maxLines = 2,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.align(Alignment.BottomStart)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    if (activeLockBgPreset == LockScreenBackgroundPreset.CUSTOM_PHOTO && lockBgPreviewBitmap != null && isProForLockBg) {
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(70.dp)
                                                                .testTag("lock_screen_bg_custom_preview")
                                                        ) {
                                                            Box(modifier = Modifier.fillMaxSize()) {
                                                                Image(
                                                                    bitmap = lockBgPreviewBitmap,
                                                                    contentDescription = "Selected custom lock screen background",
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize()
                                                                )
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(Color.Black.copy(alpha = 0.35f))
                                                                )
                                                                Row(
                                                                    modifier = Modifier
                                                                        .align(Alignment.BottomStart)
                                                                        .padding(8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.CheckCircle,
                                                                        contentDescription = null,
                                                                        tint = Color(0xFF34D399),
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                    Text(
                                                                        text = "Custom Photo Active",
                                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                        color = Color.White
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                if (!isProForLockBg) {
                                                                    Toast.makeText(
                                                                        context,
                                                                        "VOX Pro membership is required to set a custom lock screen photo.",
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                } else {
                                                                    lockScreenBgPhotoPicker.launch(
                                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                                    )
                                                                }
                                                            },
                                                            enabled = !isEncodingLockScreenBg,
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(48.dp)
                                                                .testTag("profile_choose_lock_screen_bg_photo_button")
                                                        ) {
                                                            if (isEncodingLockScreenBg) {
                                                                CircularProgressIndicator(
                                                                    strokeWidth = 2.dp,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                                Spacer(Modifier.width(6.dp))
                                                                Text("Saving…")
                                                            } else {
                                                                Icon(
                                                                    imageVector = if (isProForLockBg) Icons.Rounded.AddPhotoAlternate else Icons.Rounded.Lock,
                                                                    contentDescription = "Choose custom lock screen background photo",
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                                Spacer(Modifier.width(6.dp))
                                                                Text(
                                                                    text = if (isProForLockBg) "Custom Photo" else "Custom Photo (Pro)",
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }

                                                        if (activeLockBgPreset != LockScreenBackgroundPreset.MIDNIGHT_NAVY) {
                                                            OutlinedButton(
                                                                onClick = {
                                                                    lockScreenBgPresetId = LockScreenBackgroundPreset.MIDNIGHT_NAVY.id
                                                                    DirectMessageNotificationPrefs.setLockScreenBgPresetId(
                                                                        context,
                                                                        LockScreenBackgroundPreset.MIDNIGHT_NAVY.id
                                                                    )
                                                                    Toast.makeText(context, "Reset lock screen to default", Toast.LENGTH_SHORT).show()
                                                                },
                                                                shape = RoundedCornerShape(12.dp),
                                                                modifier = Modifier
                                                                    .height(48.dp)
                                                                    .testTag("profile_reset_lock_screen_bg_button")
                                                            ) {
                                                                Text("Reset")
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 3. Collapsible Keep App Awake & Battery Card
                                item(key = "user_keep_app_awake_card") {
                                    VoxChatBlockRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("user_keep_app_awake_card")
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { expandKeepAwakeSection = !expandKeepAwakeSection }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                    .testTag("toggle_expand_keep_awake"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isBatteryUnrestricted) {
                                                                SafetyEmerald.copy(alpha = 0.16f)
                                                            } else {
                                                                ModAmber.copy(alpha = 0.18f)
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Schedule,
                                                        contentDescription = "Keep App Awake",
                                                        tint = if (isBatteryUnrestricted) SafetyEmerald else ModAmber,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Background & Sleep Shield",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = if (keepCpuAwakeEnabled) "Wake shield active" else "Standard power mode",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isBatteryUnrestricted) {
                                                        SafetyEmerald.copy(alpha = 0.16f)
                                                    } else {
                                                        ModAmber.copy(alpha = 0.18f)
                                                    }
                                                ) {
                                                    Text(
                                                        text = if (isBatteryUnrestricted) "Unrestricted ✓" else "May Sleep",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isBatteryUnrestricted) SafetyEmerald else ModAmber,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (expandKeepAwakeSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = if (expandKeepAwakeSection) "Collapse sleep shield" else "Expand sleep shield",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            AnimatedVisibility(visible = expandKeepAwakeSection) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                                    Box(modifier = Modifier.testTag("toggle_keep_cpu_awake")) {
                                                        ToggleSettingRow(
                                                            title = "Keep App Awake (Never Sleep)",
                                                            subtitle = "Keeps CPU & Wi-Fi active so PTT & alerts never pause with screen off",
                                                            checked = keepCpuAwakeEnabled,
                                                            onCheckedChange = { enable ->
                                                                keepCpuAwakeEnabled = enable
                                                                DirectMessageNotificationPrefs.setKeepCpuAwakeEnabled(context, enable)
                                                                PrivateCallForegroundService.refreshWakeLock(context)
                                                                com.example.notifications.KeepAliveNotificationService.syncWithPrefs(context)
                                                            }
                                                        )
                                                    }

                                                    Button(
                                                        onClick = {
                                                            val openedAppDetails = runCatching {
                                                                val detailsIntent = Intent(
                                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                                    Uri.parse("package:${context.packageName}")
                                                                ).apply {
                                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                }
                                                                context.startActivity(detailsIntent)
                                                                true
                                                            }.getOrDefault(false)
                                                            if (!openedAppDetails) {
                                                                runCatching {
                                                                    context.startActivity(
                                                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                            Toast.makeText(
                                                                context,
                                                                "Open Battery → select Unrestricted to keep VOX awake.",
                                                                Toast.LENGTH_LONG
                                                            ).show()
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = if (isBatteryUnrestricted) {
                                                                MaterialTheme.colorScheme.secondaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.primary
                                                            },
                                                            contentColor = if (isBatteryUnrestricted) {
                                                                MaterialTheme.colorScheme.onSecondaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onPrimary
                                                            }
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .testTag("profile_open_battery_unrestricted_button")
                                                    ) {
                                                        Text(
                                                            text = if (isBatteryUnrestricted) {
                                                                "Battery Settings (Unrestricted ✓)"
                                                            } else {
                                                                "Set Battery to Unrestricted"
                                                            },
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                item(key = "dm_alerts_preferences_card") {
                                    VoxChatBlockRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dm_alerts_preferences_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.NotificationsActive,
                                                        contentDescription = "Message Notifications",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Private Message Notifications",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Background delivery, quick reply & read receipts",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            ToggleSettingRow(
                                                title = "Private Message Notifications",
                                                subtitle = if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    "Tap to grant phone notification permission for background private messages"
                                                } else {
                                                    "Send phone notifications for incoming private messages even in the background"
                                                },
                                                checked = dmNotificationsEnabled && hasNotificationPermission,
                                                onCheckedChange = { enable ->
                                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                        !DirectMessageNotificationHelper.hasNotificationPermission(context)
                                                    ) {
                                                        dmNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    } else {
                                                        dmNotificationsEnabled = enable
                                                        DirectMessageNotificationPrefs.setDmNotificationsEnabled(context, enable)
                                                        if (enable) {
                                                            DirectMessageNotificationHelper.ensureChannel(context)
                                                            DirectMessageSyncWorker.schedule(context)
                                                        }
                                                    }
                                                }
                                            )

                                            Box(modifier = Modifier.testTag("toggle_smartwatch_dm_forwarding")) {
                                                ToggleSettingRow(
                                                    title = "Send DMs to Smartwatch",
                                                    subtitle = "Forward incoming DMs to a connected Wear OS, Galaxy Watch, Pixel Watch, Garmin, or Fitbit smartwatch with quick replies & mark-as-read (also enable VOX inside your watch companion app)",
                                                    checked = smartwatchDmEnabled && dmNotificationsEnabled && hasNotificationPermission,
                                                    onCheckedChange = { enable ->
                                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                            !DirectMessageNotificationHelper.hasNotificationPermission(context)
                                                        ) {
                                                            dmNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        }
                                                        smartwatchDmEnabled = enable
                                                        DirectMessageNotificationPrefs.setSmartwatchDmEnabled(context, enable)
                                                        if (enable && !dmNotificationsEnabled) {
                                                            dmNotificationsEnabled = true
                                                            DirectMessageNotificationPrefs.setDmNotificationsEnabled(context, true)
                                                            DirectMessageNotificationHelper.ensureChannel(context)
                                                            DirectMessageSyncWorker.schedule(context)
                                                        }
                                                    }
                                                )
                                            }

                                            if (smartwatchDmEnabled) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                                !DirectMessageNotificationHelper.hasNotificationPermission(context)
                                                            ) {
                                                                dmNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                            } else {
                                                                DirectMessageNotificationHelper.sendTestSmartwatchNotification(context)
                                                            }
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 38.dp)
                                                            .testTag("test_smartwatch_dm_button")
                                                    ) {
                                                        Text(
                                                            text = "Test Watch Alert",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            runCatching {
                                                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                                }
                                                                context.startActivity(intent)
                                                            }
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 38.dp)
                                                            .testTag("open_dm_notif_settings_button")
                                                    ) {
                                                        Text(
                                                            text = "Notification Settings",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }

                                            Box(modifier = Modifier.testTag("toggle_dm_read_receipts")) {
                                                ToggleSettingRow(
                                                    title = "Private Message Read Receipts",
                                                    subtitle = "Let others see when you've read their private messages (can also be toggled per chat)",
                                                    checked = readReceiptsEnabled,
                                                    onCheckedChange = { enable ->
                                                        readReceiptsEnabled = enable
                                                        DirectMessageNotificationPrefs.setReadReceiptsEnabled(context, enable)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "friend_priority_alerts_card") {
                                    VoxChatBlockRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("friend_priority_alerts_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Campaign,
                                                        contentDescription = "Friend and Priority Alerts",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Friend & Priority Alerts",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Online notifications, attention rings & break-in chirps",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Box(modifier = Modifier.testTag("toggle_friend_online_notify")) {
                                                ToggleSettingRow(
                                                    title = "Notify When a Friend Comes Online",
                                                    subtitle = "Send a phone notification whenever one of your accepted friends signs on",
                                                    checked = friendOnlineNotifyEnabled,
                                                    onCheckedChange = { enable ->
                                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                            !DirectMessageNotificationHelper.hasNotificationPermission(context)
                                                        ) {
                                                            dmNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        }
                                                        friendOnlineNotifyEnabled = enable
                                                        DirectMessageNotificationPrefs.setFriendOnlineNotifyEnabled(context, enable)
                                                        if (enable) {
                                                            DirectMessageNotificationHelper.ensureChannel(context)
                                                        }
                                                    }
                                                )
                                            }

                                            Box(modifier = Modifier.testTag("toggle_friend_attention_alerts")) {
                                                ToggleSettingRow(
                                                    title = "Friend Attention Alerts (Ring & Vibrate)",
                                                    subtitle = "Allow accepted friends to ring and vibrate your phone from private chat (max 1 every 5 min)",
                                                    checked = friendAttentionAlertsEnabled,
                                                    onCheckedChange = { enable ->
                                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                            !DirectMessageNotificationHelper.hasNotificationPermission(context)
                                                        ) {
                                                            dmNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        }
                                                        friendAttentionAlertsEnabled = enable
                                                        DirectMessageNotificationPrefs.setFriendAttentionAlertsEnabled(context, enable)
                                                        if (enable) {
                                                            DirectMessageNotificationHelper.ensureChannel(context)
                                                        }
                                                    }
                                                )
                                            }

                                            Box(modifier = Modifier.testTag("toggle_priority_chirp_opt_in")) {
                                                ToggleSettingRow(
                                                    title = "Close Friends Priority Break-In Chirps",
                                                    subtitle = "Allow close friends to spend 1–2 points to send a two-tone radio alert pinned to the top of your Chats inbox",
                                                    checked = userProfile?.priorityChirpOptIn == true,
                                                    onCheckedChange = { enable ->
                                                        onSetPriorityChirpOptIn(enable)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                item(key = "ptt_customization_shop_card") {
                                    PttCustomizationShopCard(
                                        userProfile = userProfile,
                                        isProcessingWallet = isProcessingWallet,
                                        staffTier = realStaffCapabilities.tier,
                                        onSelectOrBuyTheme = { theme ->
                                            onSelectOrBuyPttTheme(theme) { showNeedPointsForBoostDialog = true }
                                        },
                                        onSelectOrBuyChirp = { chirp ->
                                            onSelectOrBuyPttChirp(chirp) { showNeedPointsForBoostDialog = true }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // SUB-TAB 3: VIP PRO DISCOVERY & TAB PRIVACY + STORY & PRIVATE MESSAGE PRIVACY
                        item(key = "privacy_vip_pro_tabs_and_discovery_card") {
                            VipProTabsAndDiscoveryCard(
                                userProfile = userProfile,
                                staffTier = staffCapabilities.tier,
                                hiddenNavTabs = vipHiddenNavTabs,
                                appConfigHiddenTabs = appConfigHiddenTabs,
                                onToggleHideTab = onToggleVipProHiddenTab,
                                onSetHiddenFromDiscovery = onSetHiddenFromDiscovery,
                                onUpgradeToVipPro = onUpgradeToVipProPlay,
                                cardTestTag = "privacy_vip_pro_tabs_and_discovery_card"
                            )
                        }

                        item(key = "story_privacy_settings_card") {
                            VoxChatBlockRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = LiveCoral.copy(alpha = 0.14f),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = "Story privacy",
                                                    tint = LiveCoral,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Story Privacy",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (userProfile?.storyFriendsOnly == true) {
                                                    "Friends Only · Hidden from public Discovery"
                                                } else {
                                                    "Public · Visible on Chats and Discovery Stories"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (userProfile?.storyFriendsOnly == true) ModAmber else SafetyEmerald
                                            )
                                        }
                                        Switch(
                                            checked = userProfile?.storyFriendsOnly == true,
                                            onCheckedChange = onSetStoryFriendsOnly,
                                            modifier = Modifier.testTag("story_friends_only_switch")
                                        )
                                    }
                                    Text(
                                        text = "Only allow friends to see my story. When turned on, only your accepted friends can view your 24-hour Stories on the DM bar and your Stories will never appear in public Discovery.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item(key = "private_message_privacy_card") {
                            PrivateMessageSettingsCard(
                                currentPolicy = userProfile?.dmPolicyEnum() ?: DmPolicy.OPEN,
                                paidMembers = paidDmMembersForMe,
                                onSelectPolicy = onSetDmPolicy,
                                onKickMember = onKickPaidDmMember
                            )
                        }

                        item(key = "privacy_legal_policies_card") {
                            VoxChatBlockRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_privacy_legal_policies_card")
                            ) {
                                com.example.ui.components.SettingsLegalPoliciesCard(
                                    acceptedPolicyVersion = userProfile?.acceptedPolicyVersion.orEmpty(),
                                    onOpenTerms = {
                                        activeLegalPolicySheet = com.example.ui.components.LegalPolicyType.TERMS_OF_SERVICE
                                    },
                                    onOpenPrivacy = {
                                        activeLegalPolicySheet = com.example.ui.components.LegalPolicyType.PRIVACY_POLICY
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "profile_bottom_spacer") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    if (showFullAvatar && currentPhotoBase64.isNotBlank()) {
        FullScreenPhotoDialog(
            photoBase64 = currentPhotoBase64,
            contentDescription = "My profile picture",
            onDismiss = { showFullAvatar = false }
        )
    }

    activeLegalPolicySheet?.let { policyType ->
        com.example.ui.components.LegalPolicyModalSheet(
            policyType = policyType,
            onSwitchPolicy = { activeLegalPolicySheet = it },
            onDismiss = { activeLegalPolicySheet = null }
        )
    }

    viewingPhotoPostId?.let { photoId ->
        MyPhotoLightboxDialog(
            photoPosts = myPhotoPosts,
            currentPostId = photoId,
            currentUserId = currentUserId,
            onSelectPostId = { nextId -> viewingPhotoPostId = nextId },
            onToggleLike = onToggleLikePost,
            onOpenComments = { post -> activeCommentsPost = post },
            onSharePost = { post -> activeSharePost = post },
            onEditPost = { post -> editingPost = post },
            onDeletePost = onDeletePost,
            onDismiss = { viewingPhotoPostId = null }
        )
    }

    if (showDeleteAccountDialog) {
        val hasActivePlan = userProfile?.isProActive(staffCapabilities.tier) == true ||
            mySubscriptions.any { it.isCurrentlyActive() }
        DeleteAccountConfirmDialog(
            hasActiveMembership = hasActivePlan,
            isDeleting = isDeletingAccount,
            onConfirmYes = {
                isDeletingAccount = true
                onDeleteAccount(
                    { _ ->
                        isDeletingAccount = false
                        showDeleteAccountDialog = false
                    },
                    { _ ->
                        isDeletingAccount = false
                    }
                )
            },
            onDismissNo = {
                showDeleteAccountDialog = false
            }
        )
    }

    activeCommentsPost?.let { post ->
        val commentsFlow = remember(post.id) { onObservePostComments(post.id) }
        PostCommentsDialog(
            post = post,
            commentsFlow = commentsFlow,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onAuthorClick = { uid ->
                activeCommentsPost = null
                onOpenUserProfile(uid)
            },
            onAddComment = { text, onSent ->
                onAddPostComment(post, text, onSent)
            },
            onReplyComment = onReplyPostComment?.let { replyHandler ->
                { text, targetComment, onSent ->
                    replyHandler(post, text, targetComment, onSent)
                }
            },
            onToggleCommentReaction = onTogglePostCommentReaction?.let { reactionHandler ->
                { commentId, emoji ->
                    reactionHandler(post.id, commentId, emoji)
                }
            },
            onReportComment = onReportContent?.let {
                { comment ->
                    activeCommentsPost = null
                    reportTarget = ReportContentTarget(
                        post = post,
                        contentTypeLabel = "Comment",
                        comment = comment
                    )
                }
            },
            onEditComment = onEditPostComment?.let { editHandler ->
                { comment, newText, onSaved ->
                    editHandler(post.id, comment, newText, onSaved)
                }
            },
            onDeleteComment = { commentId ->
                onDeletePostComment(post.id, commentId)
            },
            onDismiss = { activeCommentsPost = null }
        )
    }

    editingPost?.let { postToEdit ->
        EditProfilePostDialog(
            post = postToEdit,
            onSave = { newText, newImageBase64 ->
                onEditPost(postToEdit, newText, newImageBase64) {
                    editingPost = null
                }
            },
            onDelete = { onDeletePost(postToEdit) },
            onDismiss = { editingPost = null }
        )
    }

    reactionUsersTarget?.let { (emoji, uids) ->
        val directoryByUid = remember(directoryEntries) { directoryEntries.associateBy { it.userId } }
        val reactors = remember(emoji, uids, directoryByUid, userProfile) {
            com.example.ui.components.resolveReactionReactors(
                userIds = uids,
                currentUserId = currentUserId,
                myProfile = userProfile,
                directoryByUid = directoryByUid
            )
        }
        com.example.ui.components.ReactionUsersDialog(
            emoji = emoji,
            reactors = reactors,
            currentUserId = currentUserId,
            onDismiss = { reactionUsersTarget = null },
            onOpenUserProfile = onOpenUserProfile
        )
    }

    activeSharePost?.let { post ->
        SharePostDialog(
            post = post,
            onRepostToFeed = { note, onShared ->
                onSharePostToFeed(post, note, onShared)
            },
            onRecordExternalShare = {
                onExternalSharePost(post)
            },
            onDismiss = { activeSharePost = null }
        )
    }

    if (showEditBioDialog) {
        AlertDialog(
            onDismissRequest = { showEditBioDialog = false },
            title = { Text("Edit Bio") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bioDialogDraft,
                        onValueChange = { bioDialogDraft = it.take(200) },
                        label = { Text("Short Bio") },
                        placeholder = { Text("Tell everyone a little about yourself…") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_bio_dialog_input")
                    )
                    Text(
                        text = "${bioDialogDraft.length} / 200",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = bioDialogDraft.trim()
                        bio = trimmed
                        showEditBioDialog = false
                        onSaveBio(trimmed) {}
                    },
                    modifier = Modifier.testTag("profile_save_bio_dialog_button")
                ) {
                    Text("Save Bio")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditBioDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    activeConnectionsPopup?.let { mode ->
        val isFollowersMode = mode == "FOLLOWERS"
        val connectionUserIds = remember(mode, myFollowers, myFollowing) {
            if (isFollowersMode) {
                myFollowers.map { it.followerId }
            } else {
                myFollowing.map { it.followingId }
            }
        }
        val resolvedItems = remember(connectionUserIds, directoryEntries, staffCapabilities.isStaff, nowPresenceMs) {
            resolveConnectionItemsFromUserIds(
                userIds = connectionUserIds,
                directoryEntries = directoryEntries,
                viewerIsStaff = staffCapabilities.isStaff,
                nowMillis = nowPresenceMs
            )
        }
        UserConnectionsListDialog(
            title = if (isFollowersMode) "Followers (${resolvedItems.size})" else "Following (${resolvedItems.size})",
            emptyMessage = if (isFollowersMode) {
                "No one is following you yet."
            } else {
                "You are not following anyone yet."
            },
            items = resolvedItems,
            currentUserId = currentUserId,
            onOpenUserProfile = onOpenUserProfile,
            onDismiss = { activeConnectionsPopup = null }
        )
    }

    if (showNeedPointsForBoostDialog) {
        val currentPts = userProfile?.pointsBalance ?: 0L
        AlertDialog(
            onDismissRequest = { showNeedPointsForBoostDialog = false },
            title = { Text("Need 5 Points to Boost") },
            text = {
                Text(
                    "You currently have $currentPts pts. Boosting a post to the top of Discovery costs 5 points (\$5). Buy points in Settings & Points to promote your post!"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNeedPointsForBoostDialog = false
                        navigateProfileSubTab(nextTab = 1, nextSubTab = 1)
                        vipSectionTab = 1
                    },
                    modifier = Modifier.testTag("profile_boost_go_buy_points")
                ) {
                    Text("Buy Points")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNeedPointsForBoostDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showWelcomeGuide) {
        VoxWelcomeGuideDialog(
            onDismiss = { showWelcomeGuide = false }
        )
    }

    if (showVipLayoutUpgradeDialog) {
        AlertDialog(
            onDismissRequest = { showVipLayoutUpgradeDialog = false },
            modifier = Modifier.testTag("app_layout_vip_upgrade_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = "VIP Pro App Layouts",
                    tint = ModAmber,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Custom App Layouts",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Floating Capsule, Side Rail, Top Tabs, and Minimal Zen layouts are exclusive to VIP Pro members, Support Staff, and Admins. Upgrade to VIP Pro to customize how VOX is laid out!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVipLayoutUpgradeDialog = false
                        onUpgradeToVipProPlay()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ModAmber,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.testTag("app_layout_upgrade_vip_pro_button")
                ) {
                    Text("Upgrade to VIP Pro", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showVipLayoutUpgradeDialog = false },
                    modifier = Modifier.testTag("app_layout_upgrade_close_button")
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showQuickLayoutDialog) {
        val quickLayoutVox = VoxTheme.colors
        val quickLayoutPopup = VoxTheme.popupStyle
        Dialog(
            onDismissRequest = { showQuickLayoutDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = quickLayoutPopup.dialogShape,
                color = quickLayoutPopup.surfaceColor(quickLayoutVox),
                tonalElevation = if (quickLayoutPopup.useGlassSurface) 2.dp else 4.dp,
                shadowElevation = quickLayoutPopup.shadowElevation,
                border = quickLayoutPopup.borderStroke(quickLayoutVox),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .testTag("app_layout_quick_dialog")
            ) {
                com.example.ui.components.VoxLayoutAccentFrame {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "App Layouts",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Choose App Layout",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (canUseCustomAppLayouts) {
                                    "VIP Pro, Staff & Admin layouts — tap any style to switch immediately"
                                } else {
                                    "Custom navigation layouts are included with VIP Pro, Staff & Admin"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showQuickLayoutDialog = false },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("app_layout_quick_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close app layouts")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(AppLayoutOption.entries, key = { "quick_layout_${it.id}" }) { layoutOption ->
                            val isSelected = activeAppLayout == layoutOption
                            val isLocked = layoutOption.isVipOrStaffOnly && !canUseCustomAppLayouts
                            Surface(
                                onClick = {
                                    if (isLocked) {
                                        showQuickLayoutDialog = false
                                        showVipLayoutUpgradeDialog = true
                                    } else {
                                        AppLayoutPreferences.setLayout(context, layoutOption)
                                        Toast.makeText(
                                            context,
                                            "App layout switched to ${layoutOption.label}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        showQuickLayoutDialog = false
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (isSelected) 0.9f else if (isLocked) 0.35f else 0.5f
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_app_layout_option_${layoutOption.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(modifier = Modifier.width(86.dp)) {
                                        AppLayoutPreviewDiagram(
                                            option = layoutOption,
                                            isSelected = isSelected,
                                            isLocked = isLocked
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = layoutOption.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isLocked) {
                                                "${layoutOption.subtitle} · VIP Pro / Staff"
                                            } else {
                                                layoutOption.subtitle
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isLocked) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Active layout",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else if (isLocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "VIP Pro or Staff required",
                                            tint = ModAmber,
                                            modifier = Modifier.size(20.dp)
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
    }

    reportTarget?.let { target ->
        ReportContentDialog(
            contentTypeLabel = target.contentTypeLabel,
            targetAuthorName = target.targetAuthorName,
            contentPreview = target.contentPreview,
            onDismiss = { reportTarget = null },
            onSubmit = { category, details ->
                onReportContent?.invoke(
                    target.post,
                    target.contentTypeLabel,
                    category,
                    details,
                    target.comment
                ) {
                    reportTarget = null
                }
            }
        )
    }

}

@Composable
private fun HardwarePermissionRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (granted) SafetyEmerald else ModAmber,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (granted) "Ready for live stage" else "Permission needed before going live",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (granted) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Granted",
                tint = SafetyEmerald,
                modifier = Modifier.size(22.dp)
            )
        } else {
            OutlinedButton(onClick = onRequest) {
                Text("Enable")
            }
        }
    }
}

@Composable
private fun ProMembershipCard(
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    isProcessingWallet: Boolean,
    playBillingManager: com.example.billing.PlayBillingManager? = null,
    isRoomsTabHidden: Boolean = true,
    onUpgradeToProPlay: () -> Unit,
    onUpgradeToVipProPlay: () -> Unit = {},
    onActivateProWithPoints: () -> Unit,
    onActivateVipProWithPoints: () -> Unit = {},
    onCancelOwnMembership: (reason: String, onCompleted: () -> Unit) -> Unit = { _, _ -> }
) {
    val globalVipUntilMs by com.example.data.GlobalVipProEventState.untilMillis.collectAsStateWithLifecycle()
    val isGlobalVipEventActive = globalVipUntilMs > System.currentTimeMillis()
    val ownBaseTier = userProfile?.ownBaseProTier(staffCapabilities.tier) ?: ProTier.FREE
    val isProSubscriber = userProfile?.isProSubscriberOnly() == true
    val hasProAccess = userProfile?.isProActive(staffCapabilities.tier) == true
    val activeTier = userProfile?.effectiveProTier(staffCapabilities.tier) ?: ProTier.FREE
    val daysLeft = userProfile?.proDaysRemaining() ?: 0
    val pointsBalance = userProfile?.pointsBalance ?: 0L
    val isPlayInFlight = playBillingManager?.isPurchaseInFlight?.collectAsStateWithLifecycle()?.value ?: false
    val proPrice = playBillingManager?.formattedPriceForTier(ProTier.PRO) ?: ProTier.PRO.priceLabel
    val vipProPrice = playBillingManager?.formattedPriceForTier(ProTier.VIP_PRO) ?: ProTier.VIP_PRO.priceLabel
    val canClick = !isProcessingWallet && !isPlayInFlight
    val proBlue = usernameColor(StaffTier.USER, isPro = true)
    val vipAccent = MaterialTheme.colorScheme.secondary

    VoxChatBlockRow(
        dividerColor = proBlue.copy(alpha = if (hasProAccess) 0.65f else 0.40f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_membership_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stars,
                    contentDescription = "VOX Pro Plans",
                    tint = proBlue,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VOX Memberships",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = proBlue
                    )
                    Text(
                        text = if (isRoomsTabHidden) {
                            "Current: ${activeTier.label} · Group DM up to ${activeTier.maxGroupDmMembers}"
                        } else {
                            "Current: ${activeTier.label} · Group DM up to ${activeTier.maxGroupDmMembers} · Public/Private Chat up to ${activeTier.maxPrivateRoomUsers} users"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("active_membership_tier_label")
                    )
                }
                if (staffCapabilities.isStaff) {
                    val staffColor = usernameColor(staffCapabilities.tier)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = staffColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, staffColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = staffCapabilities.tier.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = staffColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                } else if (userProfile?.proLifetime == true) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = proBlue.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, proBlue.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "LIFETIME PRO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = proBlue,
                            modifier = Modifier
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("lifetime_pro_badge")
                        )
                    }
                } else if (isGlobalVipEventActive && ownBaseTier != ProTier.VIP_PRO) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ModAmber.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "ALL PERKS · ${com.example.data.GlobalVipProEventState.remainingLabel()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ModAmber,
                            modifier = Modifier
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("global_vip_pro_active_badge")
                        )
                    }
                } else if (isProSubscriber) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = proBlue.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${activeTier.label.uppercase()} · ${daysLeft}d",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = proBlue,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "FREE · Max 5 DM",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isGlobalVipEventActive) {
                com.example.ui.components.GlobalVipProEventBannerCard(
                    untilMillis = globalVipUntilMs,
                    note = com.example.data.GlobalVipProEventState.currentNote(),
                    isOwnTierAlreadyVipOrStaff = staffCapabilities.isStaff || ownBaseTier == ProTier.VIP_PRO
                )
            }

            if (staffCapabilities.isSupport && !staffCapabilities.isAdmin) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SafetyEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_staff_free_perks_banner")
                ) {
                    Text(
                        text = "Support Staff Full Perks Active — Free of Charge. All VOX Pro/VIP features, boosts, Spotlight Frames & PTT Themes are unlocked for you at 0 pts. All perk usage is logged for App Admins; abuse results in Support Staff removal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            val usageSnapshot by UsageQuotaManager.snapshot.collectAsStateWithLifecycle()
            val storiesUsedWeek = userProfile?.recentDiscoveryPhotosCount() ?: 0
            val hasUnlimitedStories = userProfile?.hasUnlimitedStories(staffCapabilities.tier) ?: staffCapabilities.isStaff

            // Live Plan Usage Meter Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_usage_summary_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Your Current Usage",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (usageSnapshot.isUnlimitedStaff) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SafetyEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "UNLIMITED · STAFF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SafetyEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        } else if (usageSnapshot.hasHdMediaPriority) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ModAmber.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "HD PRIORITY ACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ModAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (usageSnapshot.isUnlimitedStaff) {
                        Text(
                            text = "Admins and Support Staff get unlimited Voice Notes (duration & count), PTT Live, Phone Voice Calls, Video Calls, Stories, Custom App Themes, and HD Video/Audio Priority.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val vnDurLabel = usageSnapshot.voiceNoteMaxDurationSec?.let { sec ->
                            if (sec >= 60) "${sec / 60}m max" else "${sec}s max"
                        } ?: "Unlimited"
                        UsageQuotaProgressRow(
                            label = "Voice Notes ($vnDurLabel)",
                            valueLabel = usageSnapshot.voiceNotesMonthlyLimit?.let { limit ->
                                "${usageSnapshot.voiceNotesMonthCount} / $limit this month"
                            } ?: "Unlimited (${usageSnapshot.voiceNotesMonthCount} sent)",
                            progress = usageSnapshot.voiceNotesMonthlyLimit?.let { limit ->
                                (usageSnapshot.voiceNotesMonthCount.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                            },
                            accentColor = com.example.ui.theme.VoiceCyan
                        )
                        UsageQuotaProgressRow(
                            label = "PTT Live",
                            valueLabel = usageSnapshot.pttPassLabel()?.let { rem ->
                                "Unlimited · Pass ($rem)"
                            } ?: usageSnapshot.pttMonthlyLimitMin?.let { limit ->
                                "${usageSnapshot.pttMonthUsedMin} / $limit min this month"
                            } ?: "Unlimited",
                            progress = usageSnapshot.pttMonthlyLimitMin?.let { limit ->
                                (usageSnapshot.pttMonthUsedMin.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
                            },
                            accentColor = proBlue
                        )
                        UsageQuotaProgressRow(
                            label = "Phone Voice Calls",
                            valueLabel = when {
                                usageSnapshot.voicePassLabel() != null ->
                                    "Unlimited · Pass (${usageSnapshot.voicePassLabel()})"
                                usageSnapshot.voiceDailyLimitMin == null && usageSnapshot.voiceMonthlyLimitMin == null -> "Unlimited"
                                else -> buildString {
                                    usageSnapshot.voiceDailyLimitMin?.let { d ->
                                        append("${usageSnapshot.voiceDayUsedMin}/${d}m today")
                                    }
                                    usageSnapshot.voiceMonthlyLimitMin?.let { m ->
                                        if (isNotEmpty()) append(" · ")
                                        append("${usageSnapshot.voiceMonthUsedMin}/${m}m month")
                                    }
                                }
                            },
                            progress = run {
                                val dayRatio = usageSnapshot.voiceDailyLimitMin?.let {
                                    (usageSnapshot.voiceDayUsedMin.toFloat() / it.toFloat()).coerceIn(0f, 1f)
                                }
                                val monthRatio = usageSnapshot.voiceMonthlyLimitMin?.let {
                                    (usageSnapshot.voiceMonthUsedMin.toFloat() / it.toFloat()).coerceIn(0f, 1f)
                                }
                                listOfNotNull(dayRatio, monthRatio).maxOrNull()
                            },
                            accentColor = SafetyEmerald
                        )
                        UsageQuotaProgressRow(
                            label = "Video Calls",
                            valueLabel = when {
                                usageSnapshot.videoPassLabel() != null ->
                                    "Unlimited · Pass (${usageSnapshot.videoPassLabel()})"
                                usageSnapshot.videoDailyLimitMin != null ->
                                    "${usageSnapshot.videoDayUsedMin} / ${usageSnapshot.videoDailyLimitMin} min today"
                                usageSnapshot.videoMonthlyLimitMin != null ->
                                    "${usageSnapshot.videoMonthUsedMin} / ${usageSnapshot.videoMonthlyLimitMin} min this month"
                                else -> "Unlimited"
                            },
                            progress = when {
                                usageSnapshot.videoDailyLimitMin != null ->
                                    (usageSnapshot.videoDayUsedMin.toFloat() / usageSnapshot.videoDailyLimitMin!!.toFloat()).coerceIn(0f, 1f)
                                usageSnapshot.videoMonthlyLimitMin != null ->
                                    (usageSnapshot.videoMonthUsedMin.toFloat() / usageSnapshot.videoMonthlyLimitMin!!.toFloat()).coerceIn(0f, 1f)
                                else -> null
                            },
                            accentColor = vipAccent
                        )
                        UsageQuotaProgressRow(
                            label = "Stories (Discovery)",
                            valueLabel = if (hasUnlimitedStories) {
                                "Unlimited"
                            } else {
                                "$storiesUsedWeek / ${UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK} this week"
                            },
                            progress = if (hasUnlimitedStories) {
                                null
                            } else {
                                (storiesUsedWeek.toFloat() / UserProfile.FREE_MAX_DISCOVERY_PHOTOS_PER_WEEK.toFloat()).coerceIn(0f, 1f)
                            },
                            accentColor = ModAmber
                        )
                    }
                }
            }

            // Easy Self-Cancel & Refund Card (Active paid members; 1x/month limit, frequent cancels alert Admins)
            if (isProSubscriber && !staffCapabilities.isStaff && userProfile != null) {
                var showCancelMembershipDialog by remember { mutableStateOf(false) }
                var cancelReasonDraft by remember { mutableStateOf("") }
                val canceledThisMonth = userProfile.hasCanceledMembershipThisMonth()
                val cooldownDaysLeft = userProfile.daysUntilNextMembershipCancelAllowed()

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LiveCoral.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_cancel_membership_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Active ${ownBaseTier.label} Membership",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (userProfile.proLifetime) "Lifetime" else "${daysLeft}d left",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = proBlue
                            )
                        }
                        Text(
                            text = if (canceledThisMonth) {
                                "Self-cancel & refund limit reached for this month ($cooldownDaysLeft day(s) remaining). Trying again notifies Admins for review."
                            } else {
                                "Need to cancel? Canceling refunds your membership and immediately removes membership perks. Limited to 1 time per month."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                cancelReasonDraft = ""
                                showCancelMembershipDialog = true
                            },
                            enabled = canClick,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, LiveCoral.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cancel_own_membership_button")
                        ) {
                            Text(
                                text = if (canceledThisMonth) {
                                    "Cancel Membership (1/mo Limit Active)"
                                } else {
                                    "Cancel Membership & Request Refund"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = LiveCoral,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (showCancelMembershipDialog) {
                    AlertDialog(
                        onDismissRequest = { showCancelMembershipDialog = false },
                        title = {
                            Text(
                                text = "Cancel ${ownBaseTier.label} Membership?",
                                fontWeight = FontWeight.ExtraBold
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (canceledThisMonth) {
                                        "You have already self-canceled and refunded a membership this month ($cooldownDaysLeft day(s) remaining). Submitting another request will notify Admins for review."
                                    } else {
                                        "Canceling will issue a refund and immediately end your ${ownBaseTier.label} membership benefits. You can only self-cancel once per month; frequent cancellations notify Admins for action."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = cancelReasonDraft,
                                    onValueChange = { cancelReasonDraft = it.take(240) },
                                    label = { Text("Reason (Optional)") },
                                    placeholder = { Text("e.g., Changed my mind or signed up by mistake") },
                                    minLines = 2,
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cancel_membership_reason_input")
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val reason = cancelReasonDraft
                                    showCancelMembershipDialog = false
                                    onCancelOwnMembership(reason) {}
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiveCoral,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("confirm_cancel_own_membership_button")
                            ) {
                                Text(
                                    text = if (canceledThisMonth) "Submit Anyway" else "Cancel & Refund",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showCancelMembershipDialog = false }) {
                                Text("Keep Membership")
                            }
                        }
                    )
                }
            }

            // Free Tier Summary
            if (!hasProAccess && !staffCapabilities.isStaff) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Free Tier (Current Plan)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Voice Notes: 15s max · 500 voice notes/month\n" +
                                "• PTT Live: 500 min/month\n" +
                                "• Phone Voice Calls: 30 min/day (150 min/month)\n" +
                                "• Video Calls: 15 min/day\n" +
                                "• Stories: 3 Stories per week · Standard Light & Dark themes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Tier 1: VOX Pro ($7.99/mo or 10 pts)
            val proButtonBg = VoxTheme.colors.primaryButtonStart
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoxTheme.colors.cardSurface,
                border = BorderStroke(1.5.dp, proBlue.copy(alpha = 0.55f)),
                shadowElevation = if (VoxTheme.colors.isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vox_pro_plan_box")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VOX Pro",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "or ${UserProfile.PRO_REDEEM_POINTS} pts / 30 days",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = proButtonBg,
                            modifier = Modifier.testTag("vox_pro_cost_pill")
                        ) {
                            Text(
                                text = proPrice,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = VoxTheme.colors.primaryButtonContent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    val proRoomSuffix = if (isRoomsTabHidden) "" else " · Public/Private Chat up to 50 users"
                    Text(
                        text = "• Voice Notes: 1 min max · 1,500 voice notes/month\n" +
                            "• Unlimited PTT Live (Free gets 500 min/month)\n" +
                            "• Phone Voice Calls: 600 min/month (60 min/day)\n" +
                            "• Video Calls: 120 min/month\n" +
                            "• Unlimited Stories + all Custom App Themes & Lock Screen Backgrounds\n" +
                            "• 1 Group DM up to 10 users (others max 5)$proRoomSuffix · Blue PRO badge",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onUpgradeToProPlay,
                            enabled = canClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = proButtonBg,
                                contentColor = VoxTheme.colors.primaryButtonContent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pro_subscribe_play_button")
                        ) {
                            Text(
                                text = if (activeTier == ProTier.PRO) "Renew VOX Pro · $proPrice" else "Get VOX Pro · $proPrice",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = VoxTheme.colors.primaryButtonContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val hasEnoughProPoints = pointsBalance >= UserProfile.PRO_REDEEM_POINTS
                        OutlinedButton(
                            onClick = onActivateProWithPoints,
                            enabled = canClick && hasEnoughProPoints,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (hasEnoughProPoints) proBlue else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("pro_activate_with_points_button")
                        ) {
                            Text(
                                text = if (hasEnoughProPoints) {
                                    "Activate with ${UserProfile.PRO_REDEEM_POINTS} pts (You have $pointsBalance pts)"
                                } else {
                                    "Use ${UserProfile.PRO_REDEEM_POINTS} pts ($pointsBalance/${UserProfile.PRO_REDEEM_POINTS} pts)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (hasEnoughProPoints) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Tier 2: VIP Pro ($15.99/mo or 20 pts / 30 days)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.5.dp, vipAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vip_pro_plan_box")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VIP Pro",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "or ${UserProfile.VIP_PRO_REDEEM_POINTS} pts / 30 days",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vipAccent,
                            modifier = Modifier.testTag("vip_pro_cost_pill")
                        ) {
                            Text(
                                text = vipProPrice,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    val vipRoomSuffix = if (isRoomsTabHidden) "" else " · Public/Private Chat up to 75 users"
                    Text(
                        text = "• Voice Notes: 2 min max · Unlimited voice notes\n" +
                            "• Unlimited PTT Live & Phone Voice Calls\n" +
                            "• 500 min/month of Video Calls + HD Video/Audio Priority\n" +
                            "• 3 Lock Screen Layouts (incl. Clean Studio Glass) + VIP Badge & 12 name colors\n" +
                            "• Hide Reels, Discovery & Rooms tabs + Hide Me from Discovery\n" +
                            "• 1 Group DM up to 20 users (others max 10)$vipRoomSuffix · All VOX Pro perks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onUpgradeToVipProPlay,
                            enabled = canClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = vipAccent,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vip_pro_subscribe_play_button")
                        ) {
                            Text(
                                text = if (ownBaseTier == ProTier.VIP_PRO) "Renew VIP Pro · $vipProPrice" else "Upgrade to VIP Pro · $vipProPrice",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val hasEnoughVipPoints = pointsBalance >= UserProfile.VIP_PRO_REDEEM_POINTS
                        OutlinedButton(
                            onClick = onActivateVipProWithPoints,
                            enabled = canClick && hasEnoughVipPoints,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (hasEnoughVipPoints) vipAccent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("vip_pro_activate_with_points_button")
                        ) {
                            Text(
                                text = if (hasEnoughVipPoints) {
                                    "Activate 30d with ${UserProfile.VIP_PRO_REDEEM_POINTS} pts ($pointsBalance pts)"
                                } else {
                                    "Use ${UserProfile.VIP_PRO_REDEEM_POINTS} pts for 30d ($pointsBalance/${UserProfile.VIP_PRO_REDEEM_POINTS} pts)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (hasEnoughVipPoints) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageQuotaProgressRow(
    label: String,
    valueLabel: String,
    progress: Float?,
    accentColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = when {
                    progress == null -> SafetyEmerald
                    progress >= 0.95f -> LiveCoral
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                color = if (progress >= 0.95f) LiveCoral else accentColor,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun WalletShopSummaryHeaderCard(
    userProfile: UserProfile?,
    isAdmin: Boolean,
    appOwnerRevenueCents: Long,
    playBillingManager: com.example.billing.PlayBillingManager? = null
) {
    val billingState = playBillingManager?.connectionState?.collectAsStateWithLifecycle()?.value
        ?: com.example.billing.PlayBillingConnectionState.DISCONNECTED
    val billingBanner = playBillingManager?.statusBanner?.collectAsStateWithLifecycle()?.value

    VoxChatBlockRow(
        dividerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_shop_summary_header_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = "Points wallet",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Wallet & Shop",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when (billingState) {
                        com.example.billing.PlayBillingConnectionState.CONNECTED -> SafetyEmerald.copy(alpha = 0.16f)
                        com.example.billing.PlayBillingConnectionState.CONNECTING -> ModAmber.copy(alpha = 0.16f)
                        else -> LiveCoral.copy(alpha = 0.14f)
                    }
                ) {
                    Text(
                        text = when (billingState) {
                            com.example.billing.PlayBillingConnectionState.CONNECTED -> "Play Ready"
                            com.example.billing.PlayBillingConnectionState.CONNECTING -> "Connecting…"
                            com.example.billing.PlayBillingConnectionState.UNAVAILABLE -> "Play Unavailable"
                            com.example.billing.PlayBillingConnectionState.DISCONNECTED -> "Play Offline"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when (billingState) {
                            com.example.billing.PlayBillingConnectionState.CONNECTED -> SafetyEmerald
                            com.example.billing.PlayBillingConnectionState.CONNECTING -> ModAmber
                            else -> LiveCoral
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_shop_points_balance_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Points Balance",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = userProfile?.formattedPointsBalance() ?: "0 pts",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            val bonusPttMin = userProfile?.bonusPttMinutesRemaining() ?: 0L
            val bonusVoiceMin = userProfile?.bonusVoiceMinutesRemaining() ?: 0L
            if (bonusPttMin > 0L || bonusVoiceMin > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = com.example.ui.theme.VoiceCyan.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Bonus PTT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$bonusPttMin min",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = com.example.ui.theme.VoiceCyan
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SafetyEmerald.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Bonus Voice",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$bonusVoiceMin min",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = SafetyEmerald
                            )
                        }
                    }
                }
            }

            if (isAdmin) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ModAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_app_owner_revenue_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Owner Revenue",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ModAmber
                        )
                        Text(
                            text = formatUsdCents(appOwnerRevenueCents),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ModAmber
                        )
                    }
                }
            }

            if (!billingBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ModAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = billingBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PointsWalletSettingsCard(
    currentUserId: String,
    userProfile: UserProfile?,
    isAdmin: Boolean,
    isStaffFreePerks: Boolean = false,
    activeSubscriptions: List<CreatorSubscription>,
    recentTransactions: List<PointTransaction>,
    appOwnerRevenueCents: Long,
    isProcessingWallet: Boolean,
    playBillingManager: com.example.billing.PlayBillingManager? = null,
    sectionMode: Int = 0, // 0=Buy Points, 1=Promote Profile, 3=Activity
    onBuyPoints: (Long) -> Unit,
    onBoostMyProfile: () -> Unit = {}
) {
    val isPlayInFlight = playBillingManager?.isPurchaseInFlight?.collectAsStateWithLifecycle()?.value ?: false
    val playProducts = playBillingManager?.productDetailsByPoints?.collectAsStateWithLifecycle()?.value.orEmpty()
    val buyEnabled = !isProcessingWallet && !isPlayInFlight
    fun priceLabelFor(points: Long): String {
        return playProducts[points]?.oneTimePurchaseOfferDetails?.formattedPrice
            ?: playBillingManager?.formattedPriceFor(points)
            ?: formatUsdCents(points * 100L)
    }

    VoxChatBlockRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("points_wallet_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (sectionMode == 0) {
                Text(
                    text = "Buy Points",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Spend points on VOX Pro (10 pts), profile boosts, Spotlight Frames & PTT themes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Compact Buy Points Packages via Google Play Store Billing
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(2L, 5L, 10L, 20L, 50L).forEach { pts ->
                        BuyPointsPackageButton(
                            points = pts,
                            priceLabel = priceLabelFor(pts),
                            enabled = buyEnabled,
                            onClick = { onBuyPoints(pts) },
                            modifier = Modifier.testTag("buy_points_$pts")
                        )
                    }
                }
            }

            if (sectionMode == 1) {
                // Promote Profile to Top of Discovery (5 pts / 24h — FREE for Staff)
                val isProfileBoosted = userProfile?.isProfileBoosted() == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promote_profile_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isProfileBoosted) SafetyEmerald.copy(alpha = 0.16f) else ModAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = "Promote profile to top of Discovery",
                            tint = if (isProfileBoosted) SafetyEmerald else ModAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isProfileBoosted) {
                                "Profile Boosted · ${userProfile?.profileBoostRemainingLabel()}"
                            } else {
                                "Boost Profile to Top (24h)"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isProfileBoosted) SafetyEmerald else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isStaffFreePerks) {
                                "Pin at top of Discover · FREE Staff Perk"
                            } else {
                                "Pin at top of Discover → People (5 pts)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onBoostMyProfile,
                        enabled = !isProcessingWallet,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isProfileBoosted || isStaffFreePerks) SafetyEmerald else ModAmber,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("promote_profile_button")
                    ) {
                        Text(
                            text = when {
                                isStaffFreePerks && isProfileBoosted -> "Extend · FREE"
                                isStaffFreePerks -> "FREE"
                                isProfileBoosted -> "Extend · 5 pts"
                                else -> "5 pts"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }
            }

            if (sectionMode == 3) {
                // Active $15/mo Subscriptions
                if (activeSubscriptions.isNotEmpty()) {
                    Text(
                        text = "Active Creator Subscriptions (\$15/mo)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    activeSubscriptions.forEach { sub ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardMembership,
                                    contentDescription = null,
                                    tint = SafetyEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = sub.creatorName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            Text(
                                text = "${sub.daysRemaining()}d left",
                                style = MaterialTheme.typography.labelSmall,
                                color = SafetyEmerald
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // Recent Points & Earnings Activity
                Text(
                    text = "Recent Points Activity",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
                if (recentTransactions.isEmpty()) {
                    Text(
                        text = "No points transactions yet. Buy points, keep your daily streak, or earn points from paid DMs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    recentTransactions.forEach { tx ->
                    val isCreatorCredit = tx.creatorId == currentUserId
                    val summary = when (tx.typeEnum()) {
                        PointTransactionType.BUY_POINTS ->
                            "Bought +${tx.pointsDelta} pts (${formatUsdCents(tx.grossCents)})"
                        PointTransactionType.UNLOCK_PHOTO ->
                            if (isCreatorCredit) {
                                "${tx.buyerName} unlocked your photo (+1 usable point earned)"
                            } else {
                                "Unlocked ${tx.creatorName}'s photo (-2 pts)"
                            }
                        PointTransactionType.SUBSCRIBE_CREATOR ->
                            if (isCreatorCredit) {
                                "${tx.buyerName} subscribed (+8 usable points earned)"
                            } else {
                                "Subscribed to ${tx.creatorName} (\$15.00/mo)"
                            }
                        PointTransactionType.BOOST_POST ->
                            "Promoted photo post to top of Discovery (-5 pts)"
                        PointTransactionType.BOOST_REEL ->
                            "Promoted Reel video to top of Reels (-5 pts)"
                        PointTransactionType.BOOST_PROFILE ->
                            "Promoted profile to top of Discovery (-5 pts · 24h)"
                        PointTransactionType.BUY_PTT_ITEM ->
                            "Unlocked custom PTT item (${tx.postId.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }}) (${tx.pointsDelta} pts)"
                        PointTransactionType.PRO_MEMBERSHIP ->
                            if (tx.pointsDelta < 0) {
                                "Activated VOX Pro Membership (${tx.pointsDelta} pts · 30 days)"
                            } else {
                                "Activated VOX Pro Membership (${formatUsdCents(tx.grossCents)}/mo)"
                            }
                        PointTransactionType.VIP_PRO_MEMBERSHIP ->
                            "Activated VIP Pro Membership (${formatUsdCents(tx.grossCents)}/mo · up to 25 Group DM)"
                        PointTransactionType.BUSINESS_MEMBERSHIP ->
                            "Activated Business Account (${formatUsdCents(tx.grossCents)}/mo · up to 50 Sub-Accounts)"
                        PointTransactionType.UNLOCK_DM ->
                            if (isCreatorCredit) {
                                "${tx.buyerName} unlocked Private Messages (+1 usable point earned)"
                            } else {
                                "Unlocked Private Messages with ${tx.creatorName} (\$5.00)"
                            }
                        PointTransactionType.BUY_SPOTLIGHT_FRAME ->
                            "Activated 24-Hour Glowing Neon Spotlight Frame (-5 pts)"
                        PointTransactionType.DAILY_STREAK_BONUS ->
                            if (tx.pointsDelta >= 1L) {
                                "7-Day Login Streak Bonus (+0.5 pt → +1 full point)"
                            } else {
                                "7-Day Login Streak Bonus (+0.5 pt banked)"
                            }
                        PointTransactionType.DM_STREAK_BONUS ->
                            if (tx.pointsDelta >= 1L) {
                                "7-Day DM Streak Bonus (+0.5 pt → +1 full point · 1 DM limit)"
                            } else {
                                "7-Day DM Streak Bonus (+0.5 pt banked · 1 DM limit)"
                            }
                        PointTransactionType.REFERRAL_BONUS -> {
                            val pts = tx.pointsDelta.coerceAtLeast(1L)
                            val unit = if (pts == 1L) "pt" else "pts"
                            if (isCreatorCredit) {
                                "Invite-a-Friend Bonus: ${tx.buyerName} joined with your code (+$pts $unit)"
                            } else {
                                "Invite-a-Friend Bonus with ${tx.creatorName} (+$pts $unit)"
                            }
                        }
                        PointTransactionType.UNLOCK_PROFILE_VIEWERS ->
                            "Unlocked Who Viewed My Profile list for 24h (-2 pts)"
                        PointTransactionType.PRIORITY_CHIRP ->
                            "Sent Priority Break-In Chirp to ${tx.creatorName.ifBlank { "friend" }} (${tx.pointsDelta} pts)"
                        PointTransactionType.DM_SCROLLING_BANNER ->
                            "Set 24-Hour DM Scrolling Banner (${tx.pointsDelta} pt)"
                        PointTransactionType.GIFT_PRO_PASS ->
                            if (isCreatorCredit) {
                                val noteSuffix = tx.postId.takeIf { it.isNotBlank() && it != "GIFT_PRO_30D" }
                                    ?.let { " — \"$it\"" }
                                    .orEmpty()
                                "${tx.buyerName} gifted you a 1-Month VOX Pro Pass!$noteSuffix"
                            } else {
                                "Gifted 1-Month VOX Pro Pass to ${tx.creatorName.ifBlank { "friend" }} (${tx.pointsDelta} pts)"
                            }
                        PointTransactionType.BUY_PTT_MINUTES -> {
                            val packTitle = MinutePackType.fromRaw(tx.postId)?.title ?: "PTT Minutes Pack"
                            "Purchased $packTitle (${if (tx.pointsDelta < 0L) "${tx.pointsDelta} pts" else formatUsdCents(tx.grossCents)})"
                        }
                        PointTransactionType.BUY_VOICE_MINUTES -> {
                            val packTitle = MinutePackType.fromRaw(tx.postId)?.title ?: "Voice Call Minutes Pack"
                            "Purchased $packTitle (${if (tx.pointsDelta < 0L) "${tx.pointsDelta} pts" else formatUsdCents(tx.grossCents)})"
                        }
                        PointTransactionType.GIFT_PTT_MINUTES -> {
                            val packTitle = MinutePackType.fromRaw(tx.postId)?.title ?: "PTT Minutes Pack"
                            if (isCreatorCredit) {
                                "${tx.buyerName} gifted you $packTitle!"
                            } else {
                                "Gifted $packTitle to ${tx.creatorName.ifBlank { "member" }}"
                            }
                        }
                        PointTransactionType.GIFT_VOICE_MINUTES -> {
                            val packTitle = MinutePackType.fromRaw(tx.postId)?.title ?: "Voice Call Minutes Pack"
                            if (isCreatorCredit) {
                                "${tx.buyerName} gifted you $packTitle!"
                            } else {
                                "Gifted $packTitle to ${tx.creatorName.ifBlank { "member" }}"
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stars,
                            contentDescription = null,
                            tint = if (isCreatorCredit ||
                                tx.typeEnum() == PointTransactionType.BUY_POINTS ||
                                tx.typeEnum() == PointTransactionType.DAILY_STREAK_BONUS ||
                                tx.typeEnum() == PointTransactionType.DM_STREAK_BONUS ||
                                tx.typeEnum() == PointTransactionType.REFERRAL_BONUS
                            ) {
                                SafetyEmerald
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuyPointsPackageButton(
    points: Long,
    priceLabel: String = formatUsdCents(points * 100L),
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    }
    val contentColor = MaterialTheme.colorScheme.onPrimary
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$points pts",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = contentColor,
                maxLines = 1
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.75f),
                maxLines = 1
            )
            Text(
                text = priceLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor.copy(alpha = 0.92f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PrivateMessageSettingsCard(
    currentPolicy: DmPolicy,
    paidMembers: List<DmAccessPass>,
    onSelectPolicy: (DmPolicy) -> Unit,
    onKickMember: (senderId: String, senderName: String) -> Unit
) {
    var pendingKickPass by remember { mutableStateOf<DmAccessPass?>(null) }

    VoxChatBlockRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dm_privacy_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockPerson,
                    contentDescription = "Private message settings",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Private Messages Privacy & Paid DM",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "Control who can send you private messages. Lock DMs to paid users (\$5 to message you — full \$5 goes to the app owner and you earn +1 usable point per user; 10 points = Pro Membership) and kick any paid member anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            DmPolicyOptionRow(
                title = "Allow Private Messages (Everyone)",
                subtitle = "Anyone on VOX can start a private chat with you",
                icon = Icons.Rounded.ChatBubbleOutline,
                selected = currentPolicy == DmPolicy.OPEN,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = { onSelectPolicy(DmPolicy.OPEN) },
                testTag = "dm_policy_open"
            )

            DmPolicyOptionRow(
                title = "Friends Only",
                subtitle = "Only people on your accepted friends list can send you private messages",
                icon = Icons.Rounded.Groups,
                selected = currentPolicy == DmPolicy.FRIENDS_ONLY,
                accentColor = SafetyEmerald,
                onClick = { onSelectPolicy(DmPolicy.FRIENDS_ONLY) },
                testTag = "dm_policy_friends_only"
            )

            DmPolicyOptionRow(
                title = "Lock to Paid Users (\$5 to DM)",
                subtitle = "Users pay \$5 to message you (+1 usable in-app point per user; earn 10 pts for Pro or spend in-app). Kick anytime.",
                icon = Icons.Rounded.Lock,
                selected = currentPolicy == DmPolicy.PAID,
                accentColor = ModAmber,
                onClick = { onSelectPolicy(DmPolicy.PAID) },
                testTag = "dm_policy_paid"
            )

            DmPolicyOptionRow(
                title = "Turn Off Private Messages",
                subtitle = "Nobody can start new private messages with you",
                icon = Icons.Rounded.Block,
                selected = currentPolicy == DmPolicy.DISABLED,
                accentColor = LiveCoral,
                onClick = { onSelectPolicy(DmPolicy.DISABLED) },
                testTag = "dm_policy_disabled"
            )

            if (currentPolicy == DmPolicy.PAID || paidMembers.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Paid DM Members (${paidMembers.count { it.isCurrentlyAllowed() }} active)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (paidMembers.isEmpty()) {
                    Text(
                        text = "No paid DM members yet. When someone pays \$5 to message you, you earn +1 usable in-app point and they appear here so you can kick them anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    paidMembers.forEach { pass ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paid_dm_member_row_${pass.senderId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pass.senderName.ifBlank { "Member" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (pass.kicked || !pass.active) {
                                            "Kicked from messaging you"
                                        } else {
                                            "Paid \$5 (+1 usable point earned)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pass.kicked || !pass.active) LiveCoral else SafetyEmerald
                                    )
                                }

                                if (pass.isCurrentlyAllowed()) {
                                    OutlinedButton(
                                        onClick = { pendingKickPass = pass },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCoral),
                                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("kick_paid_dm_${pass.senderId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonRemove,
                                            contentDescription = "Kick ${pass.senderName}",
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kick", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = LiveCoral.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "Kicked",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = LiveCoral,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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

    pendingKickPass?.let { pass ->
        AlertDialog(
            onDismissRequest = { pendingKickPass = null },
            title = { Text("Kick ${pass.senderName}?") },
            text = {
                Text(
                    "Remove ${pass.senderName}'s paid private messaging access? They will immediately be blocked from sending you private messages."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onKickMember(pass.senderId, pass.senderName)
                        pendingKickPass = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_kick_paid_dm_button")
                ) {
                    Text("Kick Member")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingKickPass = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DmPolicyOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioButton(
                selected = selected,
                onClick = onClick
            )
        }
    }
}

@Composable
private fun ProfileNavPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    compact: Boolean = false
) {
    val vox = VoxTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Color.Transparent else vox.cardSurface,
        shadowElevation = if (selected) 2.dp else 0.dp,
        border = if (selected) null else BorderStroke(1.dp, vox.cardBorder),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(
            modifier = Modifier
                .then(if (selected) Modifier.background(vox.activePillBrush) else Modifier)
                .padding(horizontal = if (compact) 2.dp else 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) vox.activePillContent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                )
                if (count != null) {
                    Text(
                        text = if (count > 99) "99+" else "$count",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 9.5.sp else 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (selected) vox.activePillContent.copy(alpha = 0.92f) else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = if (compact) (-0.2).sp else 0.sp
                ),
                color = if (selected) vox.activePillContent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileCompactSegmentedBar(
    tabs: List<Triple<Int, String, ImageVector>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    containerTestTag: String,
    itemTestTagPrefix: String
) {
    val vox = VoxTheme.colors
    VoxChatBlockRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(containerTestTag)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = vox.subtleCardSurface,
            border = BorderStroke(1.dp, vox.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { (idx, label, icon) ->
                    val selected = selectedIndex == idx
                    Surface(
                        onClick = { onSelect(idx) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) selectedContainerColor else Color.Transparent,
                        shadowElevation = if (selected) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("$itemTestTagPrefix$idx")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockScreenLayoutMiniPreview(
    option: LockScreenLayoutOption,
    matchedAppLayout: AppLayoutOption = AppLayoutOption.FLOATING_PILL
) {
    val displayOption = if (option == LockScreenLayoutOption.MATCH_APP_LAYOUT) {
        LockScreenLayoutOption.fromAppLayout(matchedAppLayout)
    } else {
        option
    }
    val bgBrush = when (displayOption) {
        LockScreenLayoutOption.MATCH_APP_LAYOUT,
        LockScreenLayoutOption.CLASSIC_WALKIE -> Brush.verticalGradient(
            listOf(Color(0xFF060B18), Color(0xFF0E1B36))
        )
        LockScreenLayoutOption.CLEAN_STUDIO_GLASS -> Brush.verticalGradient(
            listOf(Color(0xFF082032), Color(0xFF1E3A5F), Color(0xFF0D1B2A))
        )
        LockScreenLayoutOption.EXECUTIVE_DECK -> Brush.verticalGradient(
            listOf(Color(0xFF090D16), Color(0xFF161F30))
        )
        LockScreenLayoutOption.COMMAND_CONSOLE -> Brush.verticalGradient(
            listOf(Color(0xFF0B111E), Color(0xFF17253B))
        )
        LockScreenLayoutOption.MINIMAL_DRIVE -> Brush.verticalGradient(
            listOf(Color(0xFF070B12), Color(0xFF102A43))
        )
        LockScreenLayoutOption.TACTICAL_SPLIT -> Brush.verticalGradient(
            listOf(Color(0xFF0A101D), Color(0xFF182235))
        )
    }

    Box(
        modifier = Modifier
            .width(46.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
            .padding(4.dp)
    ) {
        when (displayOption) {
            LockScreenLayoutOption.MATCH_APP_LAYOUT,
            LockScreenLayoutOption.CLASSIC_WALKIE -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                            .border(1.5.dp, Color(0xFF6EE7B7), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                }
            }

            LockScreenLayoutOption.CLEAN_STUDIO_GLASS -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(13.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color.White.copy(alpha = 0.15f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8).copy(alpha = 0.85f))
                                .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        repeat(4) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                            )
                        }
                    }
                }
            }

            LockScreenLayoutOption.EXECUTIVE_DECK -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF0EA5E9).copy(alpha = 0.85f))
                                .border(1.dp, Color(0xFF7DD3FC), RoundedCornerShape(6.dp))
                        )
                    }
                }
            }

            LockScreenLayoutOption.COMMAND_CONSOLE -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        repeat(4) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.85f))
                            .border(1.dp, Color(0xFF6EE7B7), RoundedCornerShape(6.dp))
                    )
                }
            }

            LockScreenLayoutOption.MINIMAL_DRIVE -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF0284C7).copy(alpha = 0.80f))
                            .border(1.dp, Color(0xFF7DD3FC), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.85f))
                        )
                    }
                }
            }

            LockScreenLayoutOption.TACTICAL_SPLIT -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(2) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.82f))
                                .border(1.dp, Color(0xFF6EE7B7), RoundedCornerShape(7.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLayoutPreviewDiagram(
    option: AppLayoutOption,
    isSelected: Boolean,
    isLocked: Boolean
) {
    val accent = MaterialTheme.colorScheme.primary
    val canvasColor = MaterialTheme.colorScheme.surface
    val itemPlaceholder = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(canvasColor)
            .border(
                width = 1.dp,
                color = if (isSelected) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(5.dp)
    ) {
        when (option) {
            AppLayoutOption.CLASSIC_DOCK -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(itemPlaceholder)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent.copy(alpha = 0.22f)),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == 0) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) accent else accent.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }

            AppLayoutOption.FLOATING_PILL -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(itemPlaceholder)
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.86f)
                            .padding(bottom = 2.dp)
                            .height(11.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent.copy(alpha = 0.28f))
                            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(999.dp)),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == 0) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) accent else accent.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }

            AppLayoutOption.SIDE_RAIL -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(12.dp)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent.copy(alpha = 0.24f)),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == 0) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) accent else accent.copy(alpha = 0.5f))
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(5.dp))
                            .background(itemPlaceholder)
                    )
                }
            }

            AppLayoutOption.TOP_SWITCHER -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent.copy(alpha = 0.22f)),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .width(if (idx == 0) 16.dp else 8.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (idx == 0) accent else accent.copy(alpha = 0.45f))
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(5.dp))
                            .background(itemPlaceholder)
                    )
                }
            }

            AppLayoutOption.COMPACT_ZEN -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(5.dp))
                            .background(itemPlaceholder)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .width(if (idx == 0) 14.dp else 6.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (idx == 0) accent else accent.copy(alpha = 0.4f))
                            )
                        }
                    }
                }
            }

            AppLayoutOption.GLASS_CAPSULE -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(itemPlaceholder)
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.88f)
                            .padding(bottom = 2.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.90f))
                            .border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(accent)
                        )
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }

            AppLayoutOption.EXECUTIVE_BAR -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(itemPlaceholder)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.28f)
                                .height(2.dp)
                                .background(accent)
                        )
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(4) { idx ->
                                Box(
                                    modifier = Modifier
                                        .width(if (idx == 0) 10.dp else 6.dp)
                                        .height(3.dp)
                                        .background(if (idx == 0) accent else accent.copy(alpha = 0.4f))
                                )
                            }
                        }
                    }
                }
            }

            AppLayoutOption.RIGHT_RAIL -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(5.dp))
                            .background(itemPlaceholder)
                    )
                    Column(
                        modifier = Modifier
                            .width(12.dp)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent.copy(alpha = 0.24f)),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == 0) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) accent else accent.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }
        }

        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "${option.label} selected",
                tint = accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(15.dp)
            )
        } else if (isLocked) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "VIP Pro or Staff layout",
                        tint = ModAmber,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "VIP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ModAmber
                    )
                }
            }
        }
    }
}


