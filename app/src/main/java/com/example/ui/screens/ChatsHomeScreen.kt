package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AlertSeverity
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.DmPolicy
import com.example.data.Friendship
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProfilePost
import com.example.data.ReelChunk
import com.example.data.ReferralRecord
import com.example.data.ReportCategory
import com.example.data.ReportStatus
import com.example.data.SafetyReport
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.SupportTicket
import com.example.data.SupportTicketCategory
import com.example.data.SupportTicketStatus
import com.example.data.UiState
import com.example.data.UserFileNote
import com.example.data.UserProfile
import com.example.media.LivePttSessionManager
import com.example.media.PreparedReelVideo
import com.example.media.PrivateVoiceCallSessionManager
import com.example.media.StoryViewTracker
import com.example.ui.components.AddStaffNoteDialog
import com.example.ui.components.AddUserToDirectThreadDialog
import com.example.ui.components.AskForAdminDialog
import com.example.ui.components.ConfirmRemoveDirectThreadDialog
import com.example.ui.components.DirectThreadLongPressDialog
import com.example.ui.components.FeatureRestrictionsDialog
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.LocalDisguisedAdminUserIds
import com.example.ui.components.LocalEffectiveStaffTiersByUserId
import com.example.ui.components.LocalProUserIds
import com.example.ui.components.LocalVipBadgeUserIds
import com.example.ui.components.OpenReportUserLongPressMenuDialog
import com.example.ui.components.OpenReportedUserItem
import com.example.ui.components.OpenReportedUserRow
import com.example.ui.components.ProMemberBadge
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.RequestBanOrAdminBanDialog
import com.example.ui.components.ResolveReportActionMenuDialog
import com.example.ui.components.StaffMuteDurationDialog
import com.example.ui.components.StaffUserReportsDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import com.example.ui.components.PresenceStatusDot
import com.example.ui.theme.LocalDisplayScale
import com.example.ui.theme.contrastingForeground
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.QuickCreatePostSheet
import com.example.ui.components.RemoveUserFromDirectThreadDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.filterAndGroupStories
import com.example.ui.components.rememberStoryRingBrush
import com.example.ui.components.ChatsPartnerInviteCard
import com.example.ui.components.ChatsTopInviteChip
import com.example.ui.components.NewChatInviteShareRow
import com.example.ui.components.TalkStreakBadge
import com.example.ui.components.TopBarSafetyShieldButton
import com.example.ui.navigation.NavigationBreadcrumbManager
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.openReportUsernameBorder
import com.example.util.shareVoxInvite
import com.example.ui.components.buildDirectThreadGroupTitleAnnotated
import com.example.ui.components.formatStaffPrefixedUsername
import com.example.ui.components.resolveEffectiveStaffTier
import com.example.ui.components.usernameColor
import com.example.ui.theme.AdminNameRedDark
import com.example.ui.theme.AdminNameRedLight
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.SupportNameGreenDark
import com.example.ui.theme.SupportNameGreenLight
import com.example.ui.theme.VoxTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatsTopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
    containerColor: Color,
    iconTint: Color,
    tag: String,
    compact: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val iconOnly: @Composable () -> Unit = {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
    }

    val buttonCircle: @Composable () -> Unit = {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = Modifier.size(if (compact) 32.dp else 36.dp)
        ) {
            if (onLongClick != null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    iconOnly()
                }
            } else {
                IconButton(
                    onClick = onClick,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(tag)
                ) {
                    iconOnly()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .size(width = if (compact) 36.dp else 40.dp, height = 48.dp)
            .let { base ->
                if (onLongClick != null) {
                    base
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = onClick,
                            onLongClick = onLongClick
                        )
                        .testTag(tag)
                } else {
                    base
                }
            },
        contentAlignment = Alignment.Center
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
                            fontSize = 9.sp
                        )
                    }
                }
            ) {
                buttonCircle()
            }
        } else {
            buttonCircle()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsHomeScreen(
    currentUserId: String,
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    directThreadsState: UiState<List<DirectThread>>,
    friendships: List<Friendship>,
    directoryEntries: List<DirectoryEntry>,
    liveRoomsCount: Int,
    isPublishingPost: Boolean,
    viewerIsAdultVerified: Boolean,
    onOpenThread: (String) -> Unit,
    onStartChatWithUser: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit,
    onCreateQuickPost: (
        text: String,
        imageBase64: String,
        locked: Boolean,
        boostToTop: Boolean,
        onInsufficientPoints: () -> Unit,
        onPosted: () -> Unit
    ) -> Unit,
    onRequestAgeVerification: () -> Unit,
    onOpenBuyPoints: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenFriendsTab: () -> Unit,
    onSendFriendRequest: (DirectoryEntry) -> Unit = {},
    onSendFriendRequestByHandle: (String) -> Unit = {},
    onAcceptFriendRequest: (Friendship) -> Unit = {},
    onDeclineOrRemoveFriendship: (Friendship) -> Unit = {},
    onOpenRoomsTab: () -> Unit,
    onOpenProfileTab: () -> Unit,
    safetyBadgeCount: Int = 0,
    onOpenSafety: () -> Unit = {},
    canManageCompany: Boolean = false,
    isCompanySupervisor: Boolean = false,
    pendingWorkOrdersCount: Int = 0,
    onOpenCompanyConsole: () -> Unit = {},
    onOpenWorkHub: () -> Unit = {},
    onToggleDnd: (Boolean) -> Unit = {},
    onAddUserToThread: (DirectThread, DirectoryEntry) -> Unit = { _, _ -> },
    onRemoveUserFromThread: (DirectThread, targetUserId: String, targetName: String) -> Unit = { _, _, _ -> },
    onRemoveDirectThread: (DirectThread) -> Unit = {},
    onConnectPttForThread: (DirectThread) -> Unit = {},
    onDisconnectPttForThread: (DirectThread) -> Unit = {},
    onStartVoiceCallForThread: (DirectThread) -> Unit = {},
    onEndVoiceCall: (DirectThread) -> Unit = {},
    openSafetyReports: List<SafetyReport> = emptyList(),
    pendingBanRequestUserIds: Set<String> = emptySet(),
    suspendedUserIds: Set<String> = emptySet(),
    onObserveUserFileNotes: (String) -> Flow<List<UserFileNote>> = { flowOf(emptyList()) },
    onDeleteUserFileNote: (targetUserId: String, targetName: String, noteId: String) -> Unit = { _, _, _ -> },
    onSendDirectAlert: (targetUserId: String, targetName: String, title: String, message: String, severity: AlertSeverity) -> Unit = { _, _, _, _, _ -> },
    onAskForAdminForReport: (targetUserId: String, targetName: String, openReportCount: Int, firstReportId: String, reason: String) -> Unit = { _, _, _, _, _ -> },
    onAddStaffNote: (targetUserId: String, targetName: String, noteText: String, reportId: String) -> Unit = { _, _, _, _ -> },
    onCloseReportsForUser: (reportIds: List<String>, status: ReportStatus, resolutionNote: String) -> Unit = { _, _, _ -> },
    onMuteUserFromReport: (targetUserId: String, targetName: String, minutes: Long, reason: String, reportIds: List<String>) -> Unit = { _, _, _, _, _ -> },
    onBanOrRequestBanFromReport: (targetUserId: String, targetName: String, reason: String, reportIds: List<String>) -> Unit = { _, _, _, _ -> },
    onSuspendUserFromReport: (targetUserId: String, targetName: String, minutes: Long, reason: String, reportIds: List<String>) -> Unit = { _, _, _, _, _ -> },
    onLoadUserProfileForRestrictions: suspend (userId: String) -> UserProfile? = { null },
    onRestrictPrivilegesFromReport: (targetUserId: String, targetName: String, disabledFeatures: List<String>?, featureSuspensions: Map<String, Long>, reason: String, reportIds: List<String>) -> Unit = { _, _, _, _, _, _ -> },
    supportTickets: List<SupportTicket> = emptyList(),
    onCreateSupportTicket: (
        category: SupportTicketCategory,
        subject: String,
        details: String,
        assignedStaffId: String,
        assignedStaffName: String,
        onCreated: () -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onRespondToSupportTicket: (
        ticketId: String,
        status: SupportTicketStatus,
        staffResponse: String,
        photoBytes: ByteArray?,
        onCompleted: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onEditSupportTicket: (
        ticketId: String,
        category: SupportTicketCategory,
        subject: String,
        details: String,
        onUpdated: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteSupportTicket: (
        ticket: SupportTicket,
        onDeleted: () -> Unit
    ) -> Unit = { _, _ -> },
    onCloseSupportTicket: (ticketId: String) -> Unit = {},
    activeStories: List<ProfilePost> = emptyList(),
    onCreateStory: (
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        preparedVideo: PreparedReelVideo?,
        onPosted: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onReactToStory: (ProfilePost, String) -> Unit = { _, _ -> },
    onLikeStory: (ProfilePost) -> Unit = {},
    onObserveStoryComments: (String) -> Flow<List<PostComment>> = { flowOf(emptyList()) },
    onAddStoryComment: (ProfilePost, String, () -> Unit) -> Unit = { _, _, _ -> },
    onEditStoryComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    onDeleteStoryComment: (String, String) -> Unit = { _, _ -> },
    onEditStory: (ProfilePost, String) -> Unit = { _, _ -> },
    onDeleteStory: (ProfilePost) -> Unit = {},
    onLoadStoryVideoChunks: suspend (String) -> Result<List<ReelChunk>> = { Result.failure(IllegalStateException("Video unavailable")) },
    onQuickReplyToThread: (DirectThread, String) -> Unit = { _, _ -> },
    onQuickReplyToStoryAuthor: (
        authorUserId: String,
        authorName: String,
        authorColorHex: String,
        authorTier: StaffTier,
        storyCaptionSnippet: String,
        replyText: String,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit = { _, _, _, _, _, _, cb -> cb(false, null) },
    onReplyStoryComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)? = null,
    onToggleStoryCommentReaction: ((String, String, String) -> Unit)? = null,
    onReportContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)? = null,
    onOpenPostActivityNotification: (com.example.notifications.PostActivityNotificationEvent) -> Unit = { onOpenProfileTab() },
    followingUserIds: Set<String> = emptySet(),
    onFollowBackUser: (userId: String, displayName: String) -> Unit = { _, _ -> },
    onLoadUserRecentPosts: (suspend (String) -> List<ProfilePost>)? = null,
    onOpenPost: ((ProfilePost) -> Unit)? = null,
    canNavigateBackTab: Boolean = false,
    onNavigateBackTab: (() -> Unit)? = null,
    suppressAutoWelcomeGuide: Boolean = false,
    deviceTrialAlreadyClaimed: Boolean = false,
    incomingReferral: ReferralRecord? = null,
    onRedeemReferralCode: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(currentUserId) {
        com.example.notifications.UserFavoritesPrefs.ensureLoaded(context, currentUserId)
    }
    val pinnedThreadIds by com.example.notifications.UserFavoritesPrefs.pinnedThreadIds.collectAsStateWithLifecycle()
    val favoriteFriendIds by com.example.notifications.UserFavoritesPrefs.favoriteFriendIds.collectAsStateWithLifecycle()
    val isSubAccount = userProfile?.companySubAccount == true
    val isDndOn = userProfile?.doNotDisturb == true
    val activePttThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val isPttLiveConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val isPttLiveConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val isLockScreenPttEnabled by LivePttSessionManager.isLockScreenPttEnabled.collectAsStateWithLifecycle()
    val volumeDownVoiceNoteTargetThreadId by LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.collectAsStateWithLifecycle()
    val isVolVoiceNoteBannerHidden by LivePttSessionManager.isVolVoiceNoteBannerHidden.collectAsStateWithLifecycle()
    val alwaysPttThreadIds by LivePttSessionManager.alwaysPttThreadIds.collectAsStateWithLifecycle()
    val isAutoPlayMasterEnabled by com.example.media.VoiceNoteAutoPlayManager.isMasterEnabled.collectAsStateWithLifecycle()
    val autoPlayEnabledThreadIds by com.example.media.VoiceNoteAutoPlayManager.enabledThreadIds.collectAsStateWithLifecycle()
    val autoPlayingSenderName by com.example.media.VoiceNoteAutoPlayManager.playingSenderName.collectAsStateWithLifecycle()
    val autoPlayQueuedCount by com.example.media.VoiceNoteAutoPlayManager.queuedCount.collectAsStateWithLifecycle()
    val userOptedInPttThreadIds by LivePttSessionManager.userOptedInPttThreadIds.collectAsStateWithLifecycle()
    val effectiveLivePttThreadId = if (isPttLiveConnected || isPttLiveConnecting) activePttThreadId else null
    val pttRemoteSpeaker by LivePttSessionManager.remoteSpeakingName.collectAsStateWithLifecycle()
    val pttActiveSessions by LivePttSessionManager.activePttSessions.collectAsStateWithLifecycle()
    val pendingDisablePttThreadIds by LivePttSessionManager.pendingDisablePttThreadIds.collectAsStateWithLifecycle()
    val activeVoiceCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val isVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val isPrivateCamActive by PrivateVoiceCallSessionManager.isCamActive.collectAsStateWithLifecycle()
    val isAnyPttOrVoiceCallLive = isVoiceCallActive ||
        isPrivateCamActive ||
        isPttLiveConnected ||
        isPttLiveConnecting ||
        userOptedInPttThreadIds.isNotEmpty() ||
        LivePttSessionManager.hasActiveLivePttSession() ||
        LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()
    var selectedFilter by remember { mutableIntStateOf(0) }
    val filterHistory = remember { mutableStateListOf<Int>() }
    fun selectChatsFilter(nextFilter: Int) {
        if (nextFilter != selectedFilter) {
            filterHistory.add(selectedFilter)
            if (filterHistory.size > 20) filterHistory.removeAt(0)
            selectedFilter = nextFilter
        }
    }
    val modalState = remember(currentUserId) { ChatsHomeModalState() }

    BackHandler(enabled = modalState.profilePeekUserId != null) {
        modalState.profilePeekUserId = null
    }

    val pendingStoryResume by NavigationBreadcrumbManager.pendingStoryResume.collectAsStateWithLifecycle()
    LaunchedEffect(pendingStoryResume) {
        val resume = NavigationBreadcrumbManager.consumeStoryResumeIfMatches("chats")
        if (resume != null) {
            modalState.viewingFriendsOnlyStories = resume.friendsOnly
            modalState.viewingStoryInitialSlideIndex = resume.storyIndex
            modalState.viewingStoryGroupIndex = resume.groupIndex
        }
    }
    val viewedStoryIds by StoryViewTracker.viewedIds.collectAsStateWithLifecycle()
    var quickStartDismissed by remember(currentUserId) {
        mutableStateOf(com.example.ui.components.VoxQuickStartPrefs.isQuickStartCardDismissed(context, currentUserId))
    }
    var friendsStoriesCollapsed by remember(currentUserId) {
        mutableStateOf(com.example.ui.components.VoxQuickStartPrefs.isFriendsStoriesCollapsed(context, currentUserId))
    }
    val recentPostActivities by com.example.notifications.DirectMessageNotificationHelper.recentPostActivities
        .collectAsStateWithLifecycle()
    val unreadPostActivityCount by com.example.notifications.DirectMessageNotificationHelper.unreadPostActivityCount
        .collectAsStateWithLifecycle()
    val firestoreUnseenBellCount by com.example.notifications.BellNotificationFirestoreStore.firestoreUnseenCount
        .collectAsStateWithLifecycle()
    val hasLiveFirestoreUnseenBell by com.example.notifications.BellNotificationFirestoreStore.hasLiveUnseenSnapshot
        .collectAsStateWithLifecycle()
    val bellBadgeCount = if (hasLiveFirestoreUnseenBell) firestoreUnseenBellCount else unreadPostActivityCount
    val isSyncingBellNotifications by com.example.notifications.BellNotificationSync.isSyncing
        .collectAsStateWithLifecycle()
    val clearedChirpsByThreadId by com.example.notifications.DirectMessageNotificationHelper.clearedChirpsByThreadId
        .collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        runCatching { StoryViewTracker.load(context) }
    }
    LaunchedEffect(currentUserId) {
        runCatching {
            com.example.notifications.DirectMessageNotificationHelper.loadBellNotificationsForUser(context, currentUserId)
            com.example.notifications.BellNotificationFirestoreStore.startUnseenListener(context, currentUserId)
            com.example.notifications.BellNotificationSync.syncForUserAsync(
                context = context,
                userId = currentUserId,
                directoryNamesByUid = directoryEntries.associate { entry: DirectoryEntry ->
                    entry.userId to entry.effectiveDisplayName()
                }
            )
        }
        runCatching {
            com.example.notifications.DirectMessageNotificationHelper.loadClearedChirpsForUser(context, currentUserId)
        }
        runCatching {
            LivePttSessionManager.loadAlwaysPttThreadsForUser(context, currentUserId)
        }
        runCatching {
            com.example.media.VoiceNoteAutoPlayManager.loadForUser(context, currentUserId)
        }
    }
    var swipedOpenThreadId by remember { mutableStateOf<String?>(null) }
    var showShieldStaffMenu by remember { mutableStateOf(false) }
    var pendingPttMicThread by remember { mutableStateOf<DirectThread?>(null) }
    var pendingVoiceCallMicThread by remember { mutableStateOf<DirectThread?>(null) }
    // Support Desk sub-filter (0=All, 1=Open, 2=Resolved, 3=Staff)
    var supportSubFilter by remember { mutableIntStateOf(0) }

    val hasAnyOpenOverlay = modalState.hasAnyBackOverlay(swipedOpenThreadId)

    BackHandler(enabled = hasAnyOpenOverlay || filterHistory.isNotEmpty() || canNavigateBackTab) {
        when {
            modalState.dismissTopBackOverlay() -> Unit
            swipedOpenThreadId != null -> swipedOpenThreadId = null
            filterHistory.isNotEmpty() -> {
                selectedFilter = filterHistory.removeAt(filterHistory.lastIndex)
            }
            canNavigateBackTab -> onNavigateBackTab?.invoke()
        }
    }
    var pendingVolumeVoiceNoteMicThread by remember { mutableStateOf<DirectThread?>(null) }
    val selectThreadForVolumeDownVoiceNote: (DirectThread) -> Unit = { targetThread ->
        val peerLabel = if (targetThread.isGroup) {
            targetThread.displayTitle(currentUserId)
        } else {
            val otherUid = targetThread.otherUserId(currentUserId)
            val dirName = directoryEntries.firstOrNull { it.userId == otherUid }?.effectiveDisplayName().orEmpty()
            val fallbackName = dirName.ifBlank { targetThread.displayTitle(currentUserId) }
            com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                context = context,
                friendUserId = otherUid,
                fallbackName = fallbackName
            )
        }.ifBlank { "Private Chat" }
        val myName = userProfile?.effectiveDisplayName().orEmpty().ifBlank { "Member" }
        val selected = LivePttSessionManager.selectVolumeDownVoiceNoteTarget(
            context = context,
            threadId = targetThread.id,
            peerName = peerLabel,
            myUserId = currentUserId,
            myDisplayName = myName
        )
        if (selected) {
            android.widget.Toast.makeText(
                context,
                "Vol Down Voice Notes set to $peerLabel",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pendingPtt = pendingPttMicThread
        pendingPttMicThread = null
        val pendingVoiceNote = pendingVolumeVoiceNoteMicThread
        pendingVolumeVoiceNoteMicThread = null
        val pendingCall = pendingVoiceCallMicThread
        pendingVoiceCallMicThread = null
        if (granted) {
            if (pendingPtt != null) {
                onConnectPttForThread(pendingPtt)
            }
            if (pendingVoiceNote != null) {
                selectThreadForVolumeDownVoiceNote(pendingVoiceNote)
            }
            if (pendingCall != null) {
                onStartVoiceCallForThread(pendingCall)
            }
        }
    }
    val nowMillis = rememberPresenceClockMillis()
    val directoryByUid = remember(directoryEntries) {
        directoryEntries.associateBy { it.userId }
    }
    val directoryPhotoByUid = remember(directoryEntries) {
        directoryEntries.associate { it.userId to it.photoBase64 }
    }

    val acceptedFriends = remember(friendships) { friendships.filter { it.isAccepted() } }
    val acceptedFriendIds = remember(acceptedFriends, currentUserId) {
        acceptedFriends.map { it.otherUserId(currentUserId) }.toSet()
    }
    val blockedUserIds = remember(userProfile?.blockedUserIds) {
        userProfile?.blockedUserIds.orEmpty().toSet()
    }
    val groupedStories = remember(
        activeStories,
        currentUserId,
        acceptedFriendIds,
        directoryByUid,
        viewedStoryIds,
        staffCapabilities.isStaff,
        nowMillis,
        blockedUserIds
    ) {
        filterAndGroupStories(
            stories = activeStories,
            currentUserId = currentUserId,
            acceptedFriendIds = acceptedFriendIds,
            directoryByUid = directoryByUid,
            viewedStoryIds = viewedStoryIds,
            viewerIsStaff = staffCapabilities.isStaff,
            nowMs = nowMillis,
            forPublicDiscovery = false,
            blockedUserIds = blockedUserIds
        )
    }
    val friendStoryGroups = remember(groupedStories, acceptedFriendIds, currentUserId) {
        groupedStories.filter { group ->
            group.authorId != currentUserId &&
                acceptedFriendIds.contains(group.authorId) &&
                group.stories.isNotEmpty()
        }
    }
    val unviewedFriendStoriesCount = remember(friendStoryGroups) {
        friendStoryGroups.count { it.hasUnviewed }
    }
    val myOwnStoryGroupIndex = remember(groupedStories, currentUserId) {
        groupedStories.indexOfFirst { it.authorId == currentUserId && it.stories.isNotEmpty() }
    }
    val incomingRequestCount = remember(friendships, currentUserId) {
        friendships.count { it.isIncomingFor(currentUserId) }
    }

    val rawThreads = (directThreadsState as? UiState.Success)?.data.orEmpty()
    val allThreads = remember(rawThreads, isSubAccount, userProfile?.companyThreadId, userProfile?.parentCompanyOwnerId, currentUserId) {
        if (isSubAccount) {
            val targetId = userProfile?.companyThreadId.orEmpty()
            val ownerId = userProfile?.parentCompanyOwnerId.orEmpty()
            rawThreads
                .filter { thread ->
                    (targetId.isNotBlank() && thread.id == targetId) ||
                        (ownerId.isNotBlank() &&
                            !thread.isGroup &&
                            thread.companyOwnerId == ownerId &&
                            thread.participantIds.contains(currentUserId))
                }
                .sortedByDescending { thread ->
                    if (thread.id == targetId) Long.MAX_VALUE
                    else (thread.updatedAt?.toDate()?.time ?: 0L)
                }
        } else {
            rawThreads
        }
    }
    val hasAnyRemoteTyping = allThreads.any { thread ->
        thread.typingByUserId.any { (uid, _) -> uid.isNotBlank() && uid != currentUserId }
    }
    var typingClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasAnyRemoteTyping, allThreads) {
        typingClockMs = System.currentTimeMillis()
        if (!hasAnyRemoteTyping) return@LaunchedEffect
        while (true) {
            delay(1000L)
            typingClockMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(Unit) {
        com.example.notifications.FriendCustomizationPrefs.ensureLoaded(context)
    }
    val friendNicknamesMap by com.example.notifications.FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
    val duplicateDisplayNameKeys = remember(allThreads, directoryByUid, currentUserId, friendNicknamesMap) {
        val counts = mutableMapOf<String, Int>()
        allThreads.forEach { thread ->
            if (!thread.voxOfficial) {
                val key = if (thread.isGroupConversation()) {
                    thread.displayTitle(currentUserId)
                } else {
                    val otherUid = thread.otherUserId(currentUserId)
                    val dirName = directoryByUid[otherUid]?.effectiveDisplayName().orEmpty()
                    val base = dirName.ifBlank { thread.displayTitle(currentUserId) }
                    com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                        nicknamesMap = friendNicknamesMap,
                        friendUserId = otherUid,
                        fallbackName = base
                    )
                }.trim().lowercase()
                if (key.isNotEmpty()) {
                    counts[key] = (counts[key] ?: 0) + 1
                }
            }
        }
        counts.filterValues { it > 1 }.keys
    }
    val unreadThreadsCount = remember(allThreads, currentUserId) {
        allThreads.count { it.isUnreadFor(currentUserId) }
    }
    val favoriteThreadsCount = remember(allThreads, pinnedThreadIds, favoriteFriendIds, currentUserId) {
        allThreads.count { thread ->
            !thread.voxOfficial && (
                pinnedThreadIds.contains(thread.id) ||
                    (!thread.isGroup && favoriteFriendIds.contains(thread.otherUserId(currentUserId)))
                )
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredThreads = remember(allThreads, searchQuery, directoryByUid, currentUserId) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            allThreads
        } else {
            allThreads.filter { thread ->
                val otherUid = if (thread.isGroup || thread.voxOfficial) "" else thread.otherUserId(currentUserId)
                val dirName = if (otherUid.isNotBlank()) directoryByUid[otherUid]?.effectiveDisplayName().orEmpty() else ""
                val title = thread.displayTitle(currentUserId)
                title.contains(q, ignoreCase = true) ||
                    dirName.contains(q, ignoreCase = true) ||
                    thread.lastMessageText.contains(q, ignoreCase = true)
            }
        }
    }

    val otherDirectoryUsers = remember(directoryEntries, currentUserId) {
        directoryEntries.filter { it.userId != currentUserId }
    }
    val staffMembers = remember(directoryEntries, nowMillis) {
        directoryEntries
            .filter { it.tierEnum() == StaffTier.ADMIN || it.tierEnum() == StaffTier.SUPPORT }
            .sortedWith(
                compareBy<DirectoryEntry> { if (it.tierEnum() == StaffTier.ADMIN) 0 else 1 }
                    .thenByDescending {
                        it.displayedStatusFor(viewerIsStaff = staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.ONLINE
                    }
                    .thenBy { it.displayName.lowercase() }
            )
    }
    val filteredSupportTickets = supportTickets
    val openTicketCount = remember(supportTickets) {
        supportTickets.count { it.statusEnum() != SupportTicketStatus.RESOLVED }
    }

    val isStaffFilterRole = !isSubAccount && (
        staffCapabilities.isStaff ||
            staffCapabilities.tier == StaffTier.ADMIN ||
            staffCapabilities.tier == StaffTier.SUPPORT
        )
    LaunchedEffect(isStaffFilterRole, selectedFilter) {
        if (!isStaffFilterRole && (selectedFilter == 3 || selectedFilter == 4)) {
            selectedFilter = 0
        }
    }

    val chatsListState = rememberLazyListState()
    var isHeaderScrolledCompact by remember { mutableStateOf(false) }
    LaunchedEffect(chatsListState) {
        var prevIndex = 0
        var prevOffset = 0
        snapshotFlow {
            chatsListState.firstVisibleItemIndex to chatsListState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (index == 0 && offset <= 16) {
                isHeaderScrolledCompact = false
            } else if (index > prevIndex || (index == prevIndex && offset > prevOffset + 14)) {
                isHeaderScrolledCompact = true
            } else if (index < prevIndex || (index == prevIndex && offset < prevOffset - 14)) {
                isHeaderScrolledCompact = false
            }
            prevIndex = index
            prevOffset = offset
        }
    }
    val collapseTopHeader = isHeaderScrolledCompact && searchQuery.isEmpty()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isNarrowPane = maxWidth < 355.dp
        val isCompactTopBar = maxWidth < 395.dp
        val enabledAutoPlayDmCount = autoPlayEnabledThreadIds.size
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            val vox = VoxTheme.colors
            Surface(
                color = vox.cardSurface,
                shadowElevation = if (collapseTopHeader) 3.dp else 1.5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isCompactTopBar) 10.dp else 14.dp,
                                vertical = when {
                                    collapseTopHeader -> 3.dp
                                    isCompactTopBar -> 6.dp
                                    else -> 8.dp
                                }
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompactTopBar) 6.dp else 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(if (collapseTopHeader) 36.dp else if (isCompactTopBar) 42.dp else 46.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        onClickLabel = "Open my mini profile",
                                        onClick = {
                                            if (currentUserId.isNotBlank()) {
                                                modalState.profilePeekUserId = currentUserId
                                            } else {
                                                onOpenProfileTab()
                                            }
                                        }
                                    )
                                    .testTag("chats_avatar_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (collapseTopHeader) 34.dp else if (isCompactTopBar) 40.dp else 44.dp)
                                        .border(if (collapseTopHeader) 1.5.dp else 2.dp, vox.signatureBrush, CircleShape)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    SpeakingAvatarCircle(
                                        displayName = userProfile?.displayName ?: "Me",
                                        colorHex = userProfile?.avatarColorHex ?: "#6D4AFF",
                                        speakingLevel = 0f,
                                        micActive = false,
                                        size = if (collapseTopHeader) 30.dp else if (isCompactTopBar) 35.dp else 38.dp,
                                        photoBase64 = userProfile?.photoBase64.orEmpty(),
                                        userId = currentUserId
                                    )
                                }
                                if (staffCapabilities.effectiveCanEnterInvisible && userProfile?.invisibleModePreferred == true) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = "Ghost entry active",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (isSubAccount) {
                                    userProfile?.companyName?.ifBlank { "Company DM" } ?: "Company DM"
                                } else {
                                    "VOX"
                                },
                                style = (if (isCompactTopBar) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                                    .copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (isSubAccount) 0.sp else 0.5.sp
                                    ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            ChatsTopBarIconButton(
                                icon = Icons.Rounded.PlayArrow,
                                contentDescription = if (isAutoPlayMasterEnabled) {
                                    "Auto-Play Voice Notes On. Tap to turn off"
                                } else {
                                    "Auto-Play Voice Notes Off. Tap to turn on"
                                },
                                badgeCount = 0,
                                containerColor = if (isAutoPlayMasterEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    vox.iconCircleContainer
                                },
                                iconTint = if (isAutoPlayMasterEnabled) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    vox.iconCircleContent
                                },
                                tag = "chats_autoplay_voice_notes_toggle",
                                compact = isCompactTopBar,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val nextOn = com.example.media.VoiceNoteAutoPlayManager.toggleMasterEnabled(
                                        context = context,
                                        userId = currentUserId
                                    )
                                    val msg = when {
                                        nextOn && enabledAutoPlayDmCount == 0 ->
                                            "Auto-Play ON · Enable Auto-Play Voice Notes in any DM menu to pick chats"
                                        nextOn ->
                                            "Auto-Play Voice Notes ON ($enabledAutoPlayDmCount ${if (enabledAutoPlayDmCount == 1) "chat" else "chats"})"
                                        else ->
                                            "Auto-Play Voice Notes OFF"
                                    }
                                    android.widget.Toast.makeText(
                                        context,
                                        msg,
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }

                        if (isSubAccount) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactTopBar) 2.dp else 6.dp)
                            ) {
                                ChatsTopBarIconButton(
                                    icon = if (isLockScreenPttEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (isLockScreenPttEnabled) {
                                        "Open lock screen. Long press to disable lock screen"
                                    } else {
                                        "Lock screen disabled. Long press to enable lock screen"
                                    },
                                    badgeCount = 0,
                                    containerColor = vox.iconCircleContainer,
                                    iconTint = if (isLockScreenPttEnabled) {
                                        vox.iconCircleContent
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    },
                                    tag = "chats_open_lock_screen_button",
                                    compact = isCompactTopBar,
                                    onLongClick = {
                                        val nextEnabled = !isLockScreenPttEnabled
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        LivePttSessionManager.setLockScreenPttEnabled(context, nextEnabled)
                                        android.widget.Toast.makeText(
                                            context,
                                            if (nextEnabled) {
                                                "Lock screen enabled"
                                            } else {
                                                "Lock screen disabled — long press to re-enable"
                                            },
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isLockScreenPttEnabled) {
                                            com.example.media.LockScreenPttActivity.launchPreview(context)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Lock screen is disabled. Long press the lock icon to enable it.",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isDndOn) vox.dangerBadge.container else vox.proBadge.container,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDndOn) vox.dangerBadge.border else vox.proBadge.border
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onToggleDnd(!isDndOn) }
                                        .testTag("sub_account_chats_dnd_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDndOn) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                                            contentDescription = if (isDndOn) "Do Not Disturb On" else "Do Not Disturb Off",
                                            tint = if (isDndOn) vox.dangerBadge.content else vox.proBadge.content,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isDndOn) "DND ON" else "DND",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isDndOn) vox.dangerBadge.content else vox.proBadge.content
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactTopBar) 2.dp else 4.dp)
                            ) {
                                ChatsTopBarIconButton(
                                    icon = if (isLockScreenPttEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (isLockScreenPttEnabled) {
                                        "Open lock screen. Long press to disable lock screen"
                                    } else {
                                        "Lock screen disabled. Long press to enable lock screen"
                                    },
                                    badgeCount = 0,
                                    containerColor = vox.iconCircleContainer,
                                    iconTint = if (isLockScreenPttEnabled) {
                                        vox.iconCircleContent
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    },
                                    tag = "chats_open_lock_screen_button",
                                    compact = isCompactTopBar,
                                    onLongClick = {
                                        val nextEnabled = !isLockScreenPttEnabled
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        LivePttSessionManager.setLockScreenPttEnabled(context, nextEnabled)
                                        android.widget.Toast.makeText(
                                            context,
                                            if (nextEnabled) {
                                                "Lock screen enabled"
                                            } else {
                                                "Lock screen disabled — long press to re-enable"
                                            },
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isLockScreenPttEnabled) {
                                            com.example.media.LockScreenPttActivity.launchPreview(context)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Lock screen is disabled. Long press the lock icon to enable it.",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                                ChatsTopBarIconButton(
                                    icon = Icons.Rounded.HelpOutline,
                                    contentDescription = "Open guide menu",
                                    badgeCount = 0,
                                    containerColor = vox.iconCircleContainer,
                                    iconTint = vox.iconCircleContent,
                                    tag = "chats_open_guide_button",
                                    compact = isCompactTopBar,
                                    onClick = { modalState.showWelcomeGuide = true }
                                )
                                ChatsTopBarIconButton(
                                    icon = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    badgeCount = bellBadgeCount,
                                    containerColor = vox.iconCircleContainer,
                                    iconTint = vox.iconCircleContent,
                                    tag = "chats_post_activity_notif_toggle",
                                    compact = isCompactTopBar,
                                    onClick = {
                                        modalState.bellSheetNewlyOpenedIds = emptySet()
                                        modalState.showPostActivityNotifSheet = true
                                    }
                                )
                                Box {
                                    val shieldDisplayBadge = if (isStaffFilterRole) {
                                        maxOf(safetyBadgeCount, openSafetyReports.size) + openTicketCount
                                    } else {
                                        safetyBadgeCount
                                    }
                                    TopBarSafetyShieldButton(
                                        badgeCount = shieldDisplayBadge,
                                        onClick = {
                                            if (isStaffFilterRole) {
                                                showShieldStaffMenu = true
                                            } else {
                                                onOpenSafety()
                                            }
                                        },
                                        circleSize = if (isCompactTopBar) 32.dp else 36.dp,
                                        iconSize = 18.dp,
                                        touchWidth = if (isCompactTopBar) 36.dp else 40.dp
                                    )
                                    if (isStaffFilterRole) {
                                        val shieldMenuStyle = VoxTheme.popupStyle
                                        androidx.compose.material3.DropdownMenu(
                                            expanded = showShieldStaffMenu,
                                            onDismissRequest = { showShieldStaffMenu = false },
                                            shape = shieldMenuStyle.menuShape,
                                            containerColor = shieldMenuStyle.surfaceColor(vox),
                                            shadowElevation = shieldMenuStyle.shadowElevation,
                                            border = shieldMenuStyle.borderStroke(vox)
                                        ) {
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Shield,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = "Safety Center",
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (safetyBadgeCount > 0) {
                                                            Badge(containerColor = LiveCoral, contentColor = Color.White) {
                                                                Text(if (safetyBadgeCount > 99) "99+" else "$safetyBadgeCount")
                                                            }
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    showShieldStaffMenu = false
                                                    onOpenSafety()
                                                },
                                                modifier = Modifier.testTag("chats_shield_menu_safety")
                                            )
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.SupportAgent,
                                                            contentDescription = null,
                                                            tint = if (openTicketCount > 0) LiveCoral else MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = "Support Desk",
                                                            fontWeight = if (selectedFilter == 4) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (openTicketCount > 0) {
                                                            Badge(containerColor = LiveCoral, contentColor = Color.White) {
                                                                Text(if (openTicketCount > 99) "99+" else "$openTicketCount")
                                                            }
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    showShieldStaffMenu = false
                                                    selectChatsFilter(4)
                                                },
                                                modifier = Modifier.testTag("chats_filter_support")
                                            )
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Flag,
                                                            contentDescription = null,
                                                            tint = LiveCoral,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Text(
                                                            text = "Open Reports",
                                                            fontWeight = if (selectedFilter == 3) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (openSafetyReports.isNotEmpty()) {
                                                            Badge(containerColor = LiveCoral, contentColor = Color.White) {
                                                                Text(if (openSafetyReports.size > 99) "99+" else "${openSafetyReports.size}")
                                                            }
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    showShieldStaffMenu = false
                                                    selectChatsFilter(3)
                                                },
                                                modifier = Modifier.testTag("chats_filter_open_reports")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isSubAccount && !collapseTopHeader,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (isNarrowPane) 10.dp else 14.dp,
                                    end = if (isNarrowPane) 10.dp else 14.dp,
                                    bottom = 4.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vox.searchFieldSurface,
                                border = BorderStroke(1.dp, vox.searchFieldBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 42.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search messages",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search messages...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("chats_search_input")
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .clickable { searchQuery = "" }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val actionPillShape = RoundedCornerShape(999.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clickable { modalState.showNewChatSheet = true }
                                        .testTag("fab_new_private_chat"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .clip(actionPillShape)
                                            .background(vox.primaryButtonBrush, actionPillShape)
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "Start new private chat",
                                                tint = vox.primaryButtonContent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "New Chat",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = if (isNarrowPane) 11.5.sp else 12.5.sp
                                                ),
                                                color = vox.primaryButtonContent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clickable { shareVoxInvite(context, userProfile?.handle) }
                                        .testTag("chats_top_invite_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .clip(actionPillShape)
                                            .background(
                                                color = if (vox.isDark) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                                },
                                                shape = actionPillShape
                                            )
                                            .border(
                                                BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = if (vox.isDark) 0.48f else 0.30f)
                                                ),
                                                actionPillShape
                                            )
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = "Invite friends to VOX",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Invite Friends",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = if (isNarrowPane) 11.5.sp else 12.5.sp
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !autoPlayingSenderName.isNullOrBlank(),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(vox.proBadge.container)
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Auto-playing voice note",
                                tint = vox.proBadge.content,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = buildString {
                                    append("Playing · ")
                                    append(autoPlayingSenderName.orEmpty())
                                    if (autoPlayQueuedCount > 0) {
                                        append(" (+")
                                        append(autoPlayQueuedCount)
                                        append(")")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = vox.proBadge.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    com.example.media.VoiceNoteAutoPlayManager.stopCurrentPlayback(clearQueue = true)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("chats_autoplay_now_playing_stop_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop auto-playing voice note",
                                    tint = vox.proBadge.content,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Stop",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = vox.proBadge.content
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = vox.cardBorder)
                }
            }

            val globalVipEventUntilMs by com.example.data.GlobalVipProEventState.untilMillis.collectAsStateWithLifecycle()
            LazyColumn(
                state = chatsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                if (!isSubAccount && globalVipEventUntilMs > nowMillis) {
                    item(key = "global_vip_pro_giveaway_home_banner") {
                        val ownBaseTier = userProfile?.ownBaseProTier(staffCapabilities.tier, nowMillis) ?: com.example.data.ProTier.FREE
                        com.example.ui.components.GlobalVipProEventBannerCard(
                            untilMillis = globalVipEventUntilMs,
                            note = com.example.data.GlobalVipProEventState.currentNote(),
                            isOwnTierAlreadyVipOrStaff = staffCapabilities.isStaff || ownBaseTier == com.example.data.ProTier.VIP_PRO,
                            onExplorePerks = onOpenBuyPoints
                        )
                    }
                }

                if (isSubAccount) {
                    item(key = "sub_account_company_banner") {
                        val vox = VoxTheme.colors
                        com.example.ui.components.VoxChatBlockRow(
                            backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                                .compositeOver(vox.cardSurface),
                            dividerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Business,
                                        contentDescription = "Company workspace",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Company Sub-Account · 60s PTT Enabled",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isDndOn) {
                                                "Do Not Disturb is ON — URGENT work alerts still come through."
                                            } else {
                                                "Scoped to your Company Group DM, Work Orders, and Team Roster."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDndOn) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onOpenWorkHub,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sub_account_open_work_hub_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Assignment,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (pendingWorkOrdersCount > 0) "Orders ($pendingWorkOrdersCount)" else "Work Orders",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onOpenFriendsTab,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("sub_account_message_teammate_button")
                                    ) {
                                        Text(
                                            text = "1-on-1 DM",
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isSubAccount) {
                    item(key = "quick_friends_strip") {
                        val previewFriends = remember(acceptedFriends) { acceptedFriends.take(4) }
                        Surface(
                            color = vox.cardSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                            ) {
                                // Clean Friends & Stories header with Show All link
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val next = !friendsStoriesCollapsed
                                                friendsStoriesCollapsed = next
                                                com.example.ui.components.VoxQuickStartPrefs.setFriendsStoriesCollapsed(
                                                    context = context,
                                                    userId = currentUserId,
                                                    collapsed = next
                                                )
                                            }
                                            .testTag("chats_toggle_friends_stories_banner")
                                    ) {
                                        Text(
                                            text = "Friends & Stories",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (acceptedFriends.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            ) {
                                                Text(
                                                    text = "${acceptedFriends.size}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (friendsStoriesCollapsed) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = if (friendsStoriesCollapsed) "Expand Friends and Stories" else "Collapse Friends and Stories",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (previewFriends.isNotEmpty() && friendsStoriesCollapsed) {
                                            val overlapStepDp = 15.dp
                                            val avatarSizeDp = 22.dp
                                            val stackWidthDp = avatarSizeDp + overlapStepDp * (previewFriends.size - 1)
                                            Box(
                                                modifier = Modifier
                                                    .width(stackWidthDp)
                                                    .height(avatarSizeDp)
                                            ) {
                                                previewFriends.forEachIndexed { idx, friendship ->
                                                    val otherId = friendship.otherUserId(currentUserId)
                                                    val otherName = directoryByUid[otherId]?.effectiveDisplayName()?.takeIf { it.isNotBlank() }
                                                        ?: com.example.ui.components.resolveLiveDisplayName(otherId, friendship.otherName(currentUserId))
                                                    Box(
                                                        modifier = Modifier
                                                            .offset(x = overlapStepDp * idx)
                                                            .size(avatarSizeDp)
                                                            .clip(CircleShape)
                                                            .background(vox.cardSurface)
                                                            .padding(1.5.dp)
                                                    ) {
                                                        SpeakingAvatarCircle(
                                                            displayName = otherName,
                                                            colorHex = friendship.otherColorHex(currentUserId),
                                                            speakingLevel = 0f,
                                                            micActive = false,
                                                            size = 19.dp,
                                                            photoBase64 = directoryPhotoByUid[otherId].orEmpty(),
                                                            userId = otherId
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        TextButton(
                                            onClick = onOpenFriendsTab,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("quick_strip_add_friend_compact")
                                        ) {
                                            Text(
                                                text = "Show All",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = !friendsStoriesCollapsed,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 14.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            itemsIndexed(
                                                acceptedFriends,
                                                key = { idx, friendship -> "friend_circle_${idx}_${friendship.id.ifBlank { friendship.otherUserId(currentUserId) }}" }
                                            ) { _, friendship ->
                                                val otherId = friendship.otherUserId(currentUserId)
                                                val otherName = directoryByUid[otherId]?.effectiveDisplayName()?.takeIf { it.isNotBlank() }
                                                    ?: com.example.ui.components.resolveLiveDisplayName(otherId, friendship.otherName(currentUserId))
                                                val otherColor = friendship.otherColorHex(currentUserId)
                                                val otherTier = directoryByUid[otherId]?.tierEnum()
                                                    ?.takeIf { it != StaffTier.USER || directoryByUid[otherId]?.isAdminIdentityDisguised() == true }
                                                    ?: friendship.otherTier(currentUserId)
                                                val friendStoryIndex = groupedStories.indexOfFirst { it.authorId == otherId }
                                                val hasStory = friendStoryIndex >= 0
                                                val hasUnviewedStory = hasStory && groupedStories[friendStoryIndex].hasUnviewed
                                                QuickFriendCircleItem(
                                                    userId = otherId,
                                                    name = otherName,
                                                    colorHex = otherColor,
                                                    photoBase64 = directoryPhotoByUid[otherId].orEmpty(),
                                                    tier = otherTier,
                                                    presenceStatus = directoryByUid[otherId]?.displayedStatusFor(
                                                        viewerIsStaff = staffCapabilities.isStaff,
                                                        nowMillis = nowMillis
                                                    ) ?: PresenceStatus.OFFLINE,
                                                    hasStory = hasStory,
                                                    hasUnviewedStory = hasUnviewedStory,
                                                    onAvatarClick = {
                                                        if (hasStory) {
                                                            modalState.viewingFriendsOnlyStories = false
                                                            modalState.viewingStoryGroupIndex = friendStoryIndex
                                                        } else {
                                                            modalState.profilePeekUserId = otherId
                                                        }
                                                    },
                                                    onClick = {
                                                        modalState.profilePeekUserId = otherId
                                                    }
                                                )
                                            }

                                            item(key = "add_friend_circle") {
                                                val dashBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(64.dp)
                                                        .clickable(onClick = onOpenFriendsTab)
                                                        .testTag("quick_strip_add_friend")
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(54.dp)
                                                            .clip(CircleShape)
                                                            .background(vox.iconCircleContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                                            val strokePx = 1.5.dp.toPx()
                                                            drawCircle(
                                                                color = dashBorderColor,
                                                                radius = (size.minDimension - strokePx) / 2f,
                                                                style = Stroke(
                                                                    width = strokePx,
                                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                                                )
                                                            )
                                                        }
                                                        Icon(
                                                            imageVector = Icons.Rounded.PersonAdd,
                                                            contentDescription = "Add Friends",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(5.dp))
                                                    Text(
                                                        text = "Add Friend",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }

                                // Clean 4-pill filter bar: All (with count badge), Stories, Unread, Favorites
                                // Staff Support & Reports live in the top-right Shield menu so this bar stays uncluttered
                                val isAllSelected = selectedFilter == 0
                                val isStoriesSelected = selectedFilter == 5
                                val isUnreadSelected = selectedFilter == 1
                                val isFavoritesSelected = selectedFilter == 2
                                val unviewedStoriesBadgeCount = unviewedFriendStoriesCount
                                val hasUnviewedFriendStories = unviewedStoriesBadgeCount > 0
                                val storiesAccent = if (hasUnviewedFriendStories) LiveCoral else MaterialTheme.colorScheme.primary

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = if (isNarrowPane) 10.dp else 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ChatsTopFilterPillButton(
                                        label = "All",
                                        selected = isAllSelected,
                                        badgeCount = allThreads.size,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        highlighted = false,
                                        icon = null,
                                        iconContentDescription = null,
                                        compact = isNarrowPane,
                                        onClick = { selectChatsFilter(0) },
                                        modifier = Modifier.testTag("chats_filter_0")
                                    )
                                    ChatsTopFilterPillButton(
                                        label = "Stories",
                                        selected = isStoriesSelected,
                                        badgeCount = unviewedStoriesBadgeCount,
                                        accentColor = storiesAccent,
                                        highlighted = hasUnviewedFriendStories,
                                        icon = null,
                                        iconContentDescription = "Friends' Stories",
                                        compact = isNarrowPane,
                                        onClick = { selectChatsFilter(5) },
                                        modifier = Modifier.testTag("chats_filter_stories")
                                    )
                                    ChatsTopFilterPillButton(
                                        label = "Unread",
                                        selected = isUnreadSelected,
                                        badgeCount = unreadThreadsCount,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        highlighted = false,
                                        icon = null,
                                        iconContentDescription = "Unread messages",
                                        compact = isNarrowPane,
                                        onClick = { selectChatsFilter(1) },
                                        modifier = Modifier.testTag("chats_filter_unread")
                                    )
                                    ChatsTopFilterPillButton(
                                        label = "Favorites",
                                        selected = isFavoritesSelected,
                                        badgeCount = favoriteThreadsCount,
                                        accentColor = ModAmber,
                                        highlighted = false,
                                        icon = null,
                                        iconContentDescription = "Favorite chats",
                                        compact = isNarrowPane,
                                        onClick = { selectChatsFilter(2) },
                                        modifier = Modifier.testTag("chats_filter_favorites")
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }

                    if (!quickStartDismissed && selectedFilter == 0) {
                        item(key = "new_user_quick_start") {
                            com.example.ui.components.NewUserQuickStartBanner(
                                displayName = userProfile?.effectiveDisplayName().orEmpty(),
                                onStartChat = { modalState.showNewChatSheet = true },
                                onOpenRooms = onOpenRoomsTab,
                                onOpenTour = { modalState.showWelcomeGuide = true },
                                onDismiss = {
                                    quickStartDismissed = true
                                    com.example.ui.components.VoxQuickStartPrefs.dismissQuickStartCard(context, currentUserId)
                                }
                            )
                        }
                    }
                }

                if (!isSubAccount && selectedFilter == 5) {
                    item(key = "chats_friends_stories_banner") {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            val hasMyStory = myOwnStoryGroupIndex >= 0
                            val stackActionsBelow = maxWidth < if (hasMyStory) 390.dp else 330.dp
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chats_friends_stories_banner_card")
                            ) {
                                if (stackActionsBelow) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = LiveCoral.copy(alpha = 0.14f),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AutoAwesome,
                                                        contentDescription = "Friends' Stories",
                                                        tint = LiveCoral,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Friends' Stories",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (friendStoryGroups.isEmpty()) {
                                                        "Only friends with active stories appear here"
                                                    } else {
                                                        "${friendStoryGroups.size} friend${if (friendStoryGroups.size == 1) "" else "s"} shared a story"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (hasMyStory) {
                                                DiscoverChatStylePill(
                                                    label = "My Story",
                                                    selected = false,
                                                    onClick = {
                                                        modalState.viewingFriendsOnlyStories = false
                                                        modalState.viewingStoryGroupIndex = myOwnStoryGroupIndex
                                                    },
                                                    modifier = Modifier.testTag("chats_stories_my_story_button")
                                                )
                                            }
                                            DiscoverChatStylePill(
                                                label = "Add",
                                                selected = true,
                                                icon = Icons.Rounded.Add,
                                                onClick = {
                                                    modalState.quickCreateInitialMode = QuickCreateMode.STORY
                                                    modalState.showQuickCreateSheet = true
                                                },
                                                modifier = Modifier.testTag("chats_stories_add_button")
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = LiveCoral.copy(alpha = 0.14f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = "Friends' Stories",
                                                    tint = LiveCoral,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Friends' Stories",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (friendStoryGroups.isEmpty()) {
                                                    "Only friends with active stories appear here"
                                                } else {
                                                    "${friendStoryGroups.size} friend${if (friendStoryGroups.size == 1) "" else "s"} shared a story"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (hasMyStory) {
                                            DiscoverChatStylePill(
                                                label = "My Story",
                                                selected = false,
                                                onClick = {
                                                    modalState.viewingFriendsOnlyStories = false
                                                    modalState.viewingStoryGroupIndex = myOwnStoryGroupIndex
                                                },
                                                modifier = Modifier.testTag("chats_stories_my_story_button")
                                            )
                                        }
                                        DiscoverChatStylePill(
                                            label = "Add",
                                            selected = true,
                                            icon = Icons.Rounded.Add,
                                            onClick = {
                                                modalState.quickCreateInitialMode = QuickCreateMode.STORY
                                                modalState.showQuickCreateSheet = true
                                            },
                                            modifier = Modifier.testTag("chats_stories_add_button")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (friendStoryGroups.isEmpty()) {
                        item(key = "chats_friends_stories_empty") {
                            com.example.ui.components.VoxEmptyStateCard(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "No friend stories right now",
                                subtitle = "When your friends share a 24-hour photo or snap story, it will pop up right here.",
                                accentColor = LiveCoral,
                                actionLabel = "Post a Story",
                                actionIcon = Icons.Rounded.Add,
                                actionTestTag = "chats_empty_post_story_button",
                                onActionClick = {
                                    modalState.quickCreateInitialMode = QuickCreateMode.STORY
                                    modalState.showQuickCreateSheet = true
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = friendStoryGroups,
                            key = { idx, group -> "chat_friend_story_${idx}_${group.authorId.ifBlank { "anon" }}" }
                        ) { idx, group ->
                            val latestStory = group.stories.lastOrNull() ?: return@itemsIndexed
                            val storyCount = group.stories.size
                            val captionSnippet = latestStory.storyDisplayText()
                                .replace(Regex("\\s+"), " ")
                                .trim()
                            val totalReactions = group.stories.sumOf { s ->
                                s.likedByUserIds.size + s.reactionsByEmoji.values.sumOf { it.size }
                            }
                            val totalComments = group.stories.sumOf { it.commentCount.toInt().coerceAtLeast(0) }
                            val unviewedRingBrush = rememberStoryRingBrush()
                            val viewedRingColor = MaterialTheme.colorScheme.outlineVariant

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (group.hasUnviewed) 1.5.dp else 1.dp,
                                    color = if (group.hasUnviewed) LiveCoral.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 5.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .combinedClickable(
                                        onClick = {
                                            modalState.viewingFriendsOnlyStories = true
                                            modalState.viewingStoryGroupIndex = idx
                                        },
                                        onLongClick = if (group.authorId != currentUserId && onReportContent != null) {
                                            {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                modalState.reportTarget = ReportContentTarget(
                                                    post = latestStory,
                                                    contentTypeLabel = "Story"
                                                )
                                            }
                                        } else {
                                            null
                                        }
                                    )
                                    .testTag("chat_friend_story_card_${group.authorId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(modifier = Modifier.size(56.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(
                                                    if (group.hasUnviewed) {
                                                        Modifier.border(2.5.dp, unviewedRingBrush, CircleShape)
                                                    } else {
                                                        Modifier.border(2.dp, viewedRingColor, CircleShape)
                                                    }
                                                )
                                                .padding(3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            SpeakingAvatarCircle(
                                                displayName = group.authorName,
                                                colorHex = group.authorColorHex,
                                                speakingLevel = 0f,
                                                micActive = false,
                                                size = 48.dp,
                                                photoBase64 = group.authorPhotoBase64
                                            )
                                        }
                                        if (group.isOnline) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(PresenceOnlineGreen)
                                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val storyAuthorTier = when {
                                                group.authorId in LocalDisguisedAdminUserIds.current ->
                                                    LocalEffectiveStaffTiersByUserId.current[group.authorId] ?: StaffTier.USER
                                                group.authorTier == StaffTier.USER ->
                                                    LocalEffectiveStaffTiersByUserId.current[group.authorId] ?: StaffTier.USER
                                                else -> group.authorTier
                                            }
                                            Text(
                                                text = formatStaffPrefixedUsername(
                                                    name = group.authorName,
                                                    tier = storyAuthorTier,
                                                    userId = group.authorId
                                                ),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = usernameColor(storyAuthorTier, userId = group.authorId),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable(
                                                        onClickLabel = "View ${group.authorName}'s mini profile"
                                                    ) {
                                                        modalState.profilePeekUserId = group.authorId
                                                    }
                                                    .padding(vertical = 2.dp)
                                                    .testTag("chat_friend_story_name_${group.authorId}")
                                            )
                                            StaffTierBadge(tier = storyAuthorTier, userId = group.authorId)
                                            if (group.hasUnviewed) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = LiveCoral
                                                ) {
                                                    Text(
                                                        text = "NEW",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.ExtraBold
                                                        ),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = buildString {
                                                append("$storyCount ${if (storyCount == 1) "story" else "stories"}")
                                                append(" · ")
                                                append(latestStory.storyTimeAgoLabel(nowMillis))
                                                if (totalReactions > 0) append(" · ❤️ $totalReactions")
                                                if (totalComments > 0) append(" · 💬 $totalComments")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (captionSnippet.isNotBlank()) {
                                            Text(
                                                text = captionSnippet,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (group.hasUnviewed) LiveCoral else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "View story",
                                                tint = if (group.hasUnviewed) Color.White else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "View",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (group.hasUnviewed) Color.White else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (isStaffFilterRole && selectedFilter == 4) {
                    val openOnlyTickets = filteredSupportTickets.filter { it.statusEnum() != SupportTicketStatus.RESOLVED }
                    val resolvedOnlyTickets = filteredSupportTickets.filter { it.statusEnum() == SupportTicketStatus.RESOLVED }
                    val displayedTickets = when (supportSubFilter) {
                        1 -> openOnlyTickets
                        2 -> resolvedOnlyTickets
                        else -> filteredSupportTickets
                    }

                    item(key = "chats_support_banner") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.SupportAgent,
                                            contentDescription = "Support desk",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Support Desk",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Long-press any ticket for actions & staff tools",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                DiscoverChatStylePill(
                                    label = "New Ticket",
                                    selected = true,
                                    icon = Icons.Rounded.Add,
                                    onClick = {
                                        modalState.ticketTargetStaff = null
                                        modalState.showCreateTicketDialog = true
                                    },
                                    modifier = Modifier.testTag("chats_create_support_ticket_button")
                                )
                            }
                        }
                    }

                    item(key = "chats_support_subfilters") {
                        val subTabs = listOf(
                            Triple("All", filteredSupportTickets.size, 0),
                            Triple("Open", openOnlyTickets.size, 1),
                            Triple("Resolved", resolvedOnlyTickets.size, 2),
                            Triple("Staff", staffMembers.size, 3)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            subTabs.forEach { (label, count, idx) ->
                                val isSel = supportSubFilter == idx
                                val isOpenAlert = idx == 1 && count > 0
                                val activeColor = if (isOpenAlert) LiveCoral else MaterialTheme.colorScheme.primary
                                val onActiveColor = activeColor.contrastingForeground()
                                Surface(
                                    onClick = { supportSubFilter = idx },
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        isSel -> activeColor
                                        isOpenAlert -> LiveCoral.copy(alpha = 0.14f)
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    border = if (isSel) null else BorderStroke(
                                        0.75.dp,
                                        if (isOpenAlert) LiveCoral.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .testTag("chats_support_filter_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSel || isOpenAlert) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = when {
                                                isSel -> onActiveColor
                                                isOpenAlert -> LiveCoral
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (count > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = when {
                                                    isSel -> onActiveColor.copy(alpha = 0.22f)
                                                    isOpenAlert -> LiveCoral
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ) {
                                                Text(
                                                    text = count.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = when {
                                                        isSel -> onActiveColor
                                                        isOpenAlert -> Color.White
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (supportSubFilter == 3) {
                        if (staffMembers.isEmpty()) {
                            item(key = "chats_staff_empty") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "No Admin or Support members matched your search. You can still open a support ticket above.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(staffMembers, key = { idx, member -> "chats_staff_${idx}_${member.userId}" }) { _, member ->
                                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) {
                                    SupportStaffMemberCard(
                                        entry = member,
                                        presenceStatus = member.displayedStatusFor(
                                            viewerIsStaff = staffCapabilities.isStaff,
                                            nowMillis = nowMillis
                                        ),
                                        isSelf = member.userId == currentUserId,
                                        onClickProfile = { onOpenUserProfile(member.userId) },
                                        onMessageStaff = {
                                            onStartChatWithUser(
                                                member.userId,
                                                member.displayName,
                                                member.avatarColorHex,
                                                member.tierEnum()
                                            )
                                        },
                                        onOpenTicketWithStaff = {
                                            modalState.ticketTargetStaff = member
                                            modalState.showCreateTicketDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        if (displayedTickets.isEmpty()) {
                            item(key = "chats_tickets_empty") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when {
                                            supportSubFilter == 1 -> "No open support tickets right now."
                                            supportSubFilter == 2 -> "No resolved support tickets yet."
                                            staffCapabilities.isStaff -> "No support tickets submitted yet."
                                            else -> "You haven't created any support tickets yet. Tap \"New Ticket\" above anytime you need help."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(displayedTickets, key = { idx, ticket -> "chats_ticket_${idx}_${ticket.id}" }) { _, ticket ->
                                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) {
                                    SupportTicketCard(
                                        ticket = ticket,
                                        currentUserId = currentUserId,
                                        isStaff = staffCapabilities.isStaff,
                                        onViewTicket = { modalState.viewingTicket = ticket },
                                        onLongPressTicket = { modalState.longPressedTicket = ticket },
                                        onReplyTicket = { modalState.ticketBeingReplied = ticket },
                                        onCloseTicket = { onCloseSupportTicket(ticket.id) }
                                    )
                                }
                            }
                        }
                    }
                } else if (staffCapabilities.isStaff && !isSubAccount && selectedFilter == 3) {
                    val groupedReportedUsers = OpenReportedUserItem.buildGroups(
                        openReports = openSafetyReports,
                        directoryByUid = directoryByUid,
                        pendingBanUserIds = pendingBanRequestUserIds,
                        suspendedUserIds = suspendedUserIds
                    )
                    val filteredReportedUsers = groupedReportedUsers

                    item(key = "open_reports_dm_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = LiveCoral.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = "Open safety reports",
                                    tint = LiveCoral,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Open Reports · ${groupedReportedUsers.size} User${if (groupedReportedUsers.size == 1) "" else "s"} (${openSafetyReports.size} report${if (openSafetyReports.size == 1) "" else "s"})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LiveCoral
                                    )
                                    Text(
                                        text = "Long-press a user for actions (Open Report, Resolve, Message, DM, Ask Admin, Note, Close).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (filteredReportedUsers.isEmpty()) {
                        item(key = "open_reports_dm_empty") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "No open reports",
                                        tint = SafetyEmerald,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "No Open Safety Reports",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "All open user reports are clear right now.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            filteredReportedUsers,
                            key = { idx, item -> "open_report_user_${idx}_${item.targetUserId}" }
                        ) { _, item ->
                            OpenReportedUserRow(
                                item = item,
                                onClick = { modalState.viewingReportsTarget = item },
                                onLongClick = { modalState.longPressedReportUser = item }
                            )
                        }
                    }
                } else if (!staffCapabilities.isAdmin &&
                    userProfile?.isFeatureRestricted(com.example.data.RestrictableFeature.VIEW_DMS) == true
                ) {
                    val restrictionNotice = userProfile.featureRestrictionNotice(
                        com.example.data.RestrictableFeature.VIEW_DMS
                    ) ?: "Viewing Direct Messages has been restricted by an App Admin."
                    item(key = "chats_view_dms_restricted") {
                        com.example.ui.components.VoxEmptyStateCard(
                            icon = Icons.Rounded.Lock,
                            title = "Direct Messages Restricted",
                            subtitle = restrictionNotice,
                            modifier = Modifier
                                .padding(16.dp)
                                .testTag("chats_view_dms_restricted_card")
                        )
                    }
                } else {
                    when (directThreadsState) {
                    is UiState.Loading -> {
                        item(key = "chats_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "chats_error") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = directThreadsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val activeFilterThreads = when (selectedFilter) {
                            1 -> filteredThreads.filter { it.isUnreadFor(currentUserId) }
                            2 -> filteredThreads.filter { thread ->
                                !thread.voxOfficial && (
                                    pinnedThreadIds.contains(thread.id) ||
                                        (!thread.isGroup && favoriteFriendIds.contains(thread.otherUserId(currentUserId)))
                                    )
                            }
                            else -> filteredThreads
                        }
                        if (activeFilterThreads.isEmpty()) {
                            item(key = "chats_empty") {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    when (selectedFilter) {
                                        1 -> com.example.ui.components.VoxEmptyStateCard(
                                            icon = Icons.Rounded.MarkChatUnread,
                                            title = "All caught up",
                                            subtitle = "You have no unread messages right now.",
                                            actionLabel = "Show All Chats",
                                            onActionClick = { selectChatsFilter(0) }
                                        )
                                        2 -> com.example.ui.components.VoxEmptyStateCard(
                                            icon = Icons.Rounded.StarOutline,
                                            title = "No favorite chats yet",
                                            subtitle = "Tap the star icon on any conversation to pin it to Favorites.",
                                            accentColor = ModAmber,
                                            actionLabel = "Show All Chats",
                                            onActionClick = { selectChatsFilter(0) }
                                        )
                                        else -> com.example.ui.components.VoxEmptyStateCard(
                                            icon = Icons.Rounded.ChatBubble,
                                            title = stringResource(R.string.empty_chats_title),
                                            subtitle = stringResource(R.string.empty_chats_subtitle),
                                            actionLabel = "New Chat",
                                            actionIcon = Icons.Rounded.Add,
                                            actionTestTag = "empty_new_chat_button",
                                            onActionClick = { modalState.showNewChatSheet = true },
                                            secondaryActionLabel = "Quick Tour",
                                            onSecondaryActionClick = { modalState.showWelcomeGuide = true }
                                        )
                                    }
                                }
                            }
                        } else {
                            val voxOfficialThreads = activeFilterThreads.filter { it.voxOfficial }
                            fun hasActivePriorityChirpForMe(t: DirectThread): Boolean =
                                !t.voxOfficial &&
                                    t.hasActivePriorityChirpFor(currentUserId) &&
                                    !com.example.notifications.DirectMessageNotificationHelper.isPriorityChirpClearedLocally(
                                        clearedMap = clearedChirpsByThreadId,
                                        thread = t
                                    )
                            val priorityThreads = activeFilterThreads.filter { hasActivePriorityChirpForMe(it) }
                            val regularThreads = activeFilterThreads.filter {
                                !it.voxOfficial && !hasActivePriorityChirpForMe(it)
                            }

                            if (voxOfficialThreads.isNotEmpty()) {
                                itemsIndexed(
                                    voxOfficialThreads,
                                    key = { idx, thread -> "vox_official_${idx}_${thread.id}" }
                                ) { _, thread ->
                                    val isSwiped = swipedOpenThreadId == thread.id
                                    SwipeToRevealDeleteDmRow(
                                        threadId = thread.id,
                                        isRevealed = isSwiped,
                                        enabled = true,
                                        onRevealChange = { open ->
                                            swipedOpenThreadId = if (open) thread.id else if (isSwiped) null else swipedOpenThreadId
                                        },
                                        onDeleteClick = {
                                            swipedOpenThreadId = null
                                            modalState.confirmRemoveDmThread = thread
                                        }
                                    ) {
                                        SnapChatFeedRow(
                                            thread = thread,
                                            currentUserId = currentUserId,
                                            otherDirectoryEntry = null,
                                            directoryByUid = directoryByUid,
                                            otherPhotoBase64 = "",
                                            otherStatus = PresenceStatus.OFFLINE,
                                            typingLabel = null,
                                            onClick = {
                                                if (swipedOpenThreadId != null) {
                                                    swipedOpenThreadId = null
                                                } else {
                                                    onOpenThread(thread.id)
                                                }
                                            },
                                            onLongClick = {
                                                swipedOpenThreadId = null
                                                modalState.longPressedThread = thread
                                            },
                                            onAvatarClick = {
                                                if (swipedOpenThreadId != null) {
                                                    swipedOpenThreadId = null
                                                } else {
                                                    onOpenThread(thread.id)
                                                }
                                            },
                                            onRemoveClick = {
                                                swipedOpenThreadId = null
                                                modalState.confirmRemoveDmThread = thread
                                            }
                                        )
                                    }
                                }
                            }

                            if (priorityThreads.isNotEmpty()) {
                                itemsIndexed(
                                    priorityThreads,
                                    key = { idx, thread -> "priority_chirp_${idx}_${thread.id}" }
                                ) { _, thread ->
                                    val isVoiceCallHere = isVoiceCallActive && activeVoiceCallThreadId == thread.id
                                    val isPttHere = thread.id !in pendingDisablePttThreadIds && (
                                        effectiveLivePttThreadId == thread.id ||
                                            (thread.id in userOptedInPttThreadIds &&
                                                (thread.isPttEnabledFor(currentUserId) ||
                                                    thread.isPttListenOnlyEnabledFor(currentUserId)))
                                        )
                                    val activeStatusLabel = when {
                                        isVoiceCallHere -> "IN CALL"
                                        thread.videoBroadcasterIds.isNotEmpty() -> "VIDEO"
                                        else -> null
                                    }
                                    val isThreadPinned = pinnedThreadIds.contains(thread.id)
                                    val isSwiped = swipedOpenThreadId == thread.id
                                    SwipeToRevealDeleteDmRow(
                                        threadId = thread.id,
                                        isRevealed = isSwiped,
                                        enabled = !isSubAccount,
                                        onRevealChange = { open ->
                                            swipedOpenThreadId = if (open) thread.id else if (isSwiped) null else swipedOpenThreadId
                                        },
                                        onDeleteClick = {
                                            swipedOpenThreadId = null
                                            modalState.confirmRemoveDmThread = thread
                                        }
                                    ) {
                                        val prioritySpeaker = (if (effectiveLivePttThreadId == thread.id) {
                                            pttRemoteSpeaker
                                        } else {
                                            pttActiveSessions.firstOrNull { it.threadId == thread.id }?.remoteSpeakerName
                                        })?.trim()?.takeIf { it.isNotBlank() }
                                        val priorityActivityLabel = prioritySpeaker?.let { "$it is recording PTT..." }
                                            ?: thread.formatTypingLabel(
                                                myUid = currentUserId,
                                                nowMs = typingClockMs,
                                                nameLookup = { uid -> directoryByUid[uid]?.effectiveDisplayName() }
                                            )
                                        val prioritySenderUid = thread.lastPriorityChirpSenderId.takeIf { it.isNotBlank() }
                                            ?: if (!thread.isGroup) thread.otherUserId(currentUserId) else null
                                        val prioritySenderTier = when {
                                            prioritySenderUid.isNullOrBlank() -> StaffTier.USER
                                            directoryByUid[prioritySenderUid] != null -> directoryByUid[prioritySenderUid]!!.tierEnum()
                                            !thread.isGroup && thread.otherUserId(currentUserId) == prioritySenderUid -> thread.otherTier(currentUserId)
                                            else -> StaffTier.USER
                                        }
                                        com.example.ui.components.PriorityChirpPinnedInboxCard(
                                            thread = thread,
                                            senderTier = prioritySenderTier,
                                            senderUserId = prioritySenderUid,
                                            onOpenThread = {
                                                if (swipedOpenThreadId != null) {
                                                    swipedOpenThreadId = null
                                                } else {
                                                    com.example.notifications.DirectMessageNotificationHelper.clearChirpForThread(
                                                        context = context,
                                                        userId = currentUserId,
                                                        thread = thread
                                                    )
                                                    onOpenThread(thread.id)
                                                }
                                            },
                                            onLongClick = if (!isSubAccount) {
                                                {
                                                    swipedOpenThreadId = null
                                                    modalState.longPressedThread = thread
                                                }
                                            } else {
                                                null
                                            },
                                            isActiveVoiceOrPtt = isVoiceCallHere || isPttHere,
                                            activeVoiceOrPttLabel = activeStatusLabel,
                                            typingLabel = priorityActivityLabel,
                                            isPinned = isThreadPinned,
                                            onTogglePin = if (!isSubAccount) {
                                                {
                                                    com.example.notifications.UserFavoritesPrefs.togglePinnedThread(
                                                        context = context,
                                                        userId = currentUserId,
                                                        threadId = thread.id
                                                    )
                                                }
                                            } else null,
                                            onQuickReply = if (!isSubAccount) {
                                                { replyText -> onQuickReplyToThread(thread, replyText) }
                                            } else null
                                        )
                                    }
                                }
                            }

                            val freshChirpWindowMs = 15L * 60L * 1000L
                            fun isThreadVoiceActive(t: DirectThread): Boolean =
                                (isVoiceCallActive && activeVoiceCallThreadId == t.id) ||
                                    t.voiceCallState.equals("ACTIVE", ignoreCase = true) ||
                                    t.voiceCallState.equals("RINGING", ignoreCase = true)

                            fun isThreadVideoActive(t: DirectThread): Boolean =
                                t.videoBroadcasterIds.isNotEmpty()

                            fun isThreadPttActive(t: DirectThread): Boolean =
                                !t.voxOfficial &&
                                    t.id !in pendingDisablePttThreadIds && (
                                        effectiveLivePttThreadId == t.id ||
                                            (t.id in userOptedInPttThreadIds &&
                                                (t.isPttEnabledFor(currentUserId) ||
                                                    t.isPttListenOnlyEnabledFor(currentUserId))) ||
                                            t.isOtherPttEnabled(currentUserId)
                                        )

                            fun hasThreadFreshChirp(t: DirectThread): Boolean =
                                com.example.notifications.DirectMessageNotificationHelper.hasUnacknowledgedFreshChirp(
                                    clearedMap = clearedChirpsByThreadId,
                                    thread = t,
                                    currentUserId = currentUserId,
                                    nowMillis = nowMillis,
                                    windowMs = freshChirpWindowMs
                                )

                            fun isThreadPinnedOrFavorite(t: DirectThread): Boolean =
                                pinnedThreadIds.contains(t.id) ||
                                    (!t.isGroup && favoriteFriendIds.contains(t.otherUserId(currentUserId)))

                            val pinnedRegularThreads = regularThreads
                                .filter { isThreadPinnedOrFavorite(it) }
                                .sortedWith(
                                    compareByDescending<DirectThread> { it.isUnreadFor(currentUserId) }
                                        .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                                )

                            val pinnedIds = pinnedRegularThreads.map { it.id }.toSet()

                            val otherRecentThreads = regularThreads
                                .filter { it.id !in pinnedIds }
                                .sortedWith(
                                    compareByDescending<DirectThread> { it.isUnreadFor(currentUserId) }
                                        .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                                )

                            val showSectionLabels = pinnedRegularThreads.isNotEmpty()

                            @Composable
                            fun renderThreadRow(thread: DirectThread) {
                                val otherUid = thread.otherUserId(currentUserId)
                                val otherDirEntry = if (thread.isGroup) null else directoryByUid[otherUid]
                                val rowRemoteSpeaker = (if (effectiveLivePttThreadId == thread.id) {
                                    pttRemoteSpeaker
                                } else {
                                    pttActiveSessions.firstOrNull { it.threadId == thread.id }?.remoteSpeakerName
                                })?.trim()?.takeIf { it.isNotBlank() }
                                val rowTypingLabel = rowRemoteSpeaker?.let { "$it is recording PTT..." }
                                    ?: thread.formatTypingLabel(
                                        myUid = currentUserId,
                                        nowMs = typingClockMs,
                                        nameLookup = { uid -> directoryByUid[uid]?.effectiveDisplayName() }
                                    )
                                val isVoiceCallHere = isThreadVoiceActive(thread)
                                val isVideoHere = isThreadVideoActive(thread)
                                val isPttHere = isThreadPttActive(thread)
                                val hasFreshChirpHere = hasThreadFreshChirp(thread)
                                val isPinnedHere = pinnedThreadIds.contains(thread.id) ||
                                    (!thread.isGroup && favoriteFriendIds.contains(otherUid))
                                val isSwiped = swipedOpenThreadId == thread.id
                                val resolvedRowNameKey = if (thread.isGroupConversation()) {
                                    thread.displayTitle(currentUserId)
                                } else {
                                    val dirName = otherDirEntry?.effectiveDisplayName().orEmpty()
                                    val base = dirName.ifBlank { thread.displayTitle(currentUserId) }
                                    com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
                                        nicknamesMap = friendNicknamesMap,
                                        friendUserId = otherUid,
                                        fallbackName = base
                                    )
                                }.trim().lowercase()
                                val hasDuplicateDisplayName = resolvedRowNameKey.isNotEmpty() &&
                                    resolvedRowNameKey in duplicateDisplayNameKeys
                                SwipeToRevealDeleteDmRow(
                                    threadId = thread.id,
                                    isRevealed = isSwiped,
                                    enabled = !isSubAccount,
                                    onRevealChange = { open ->
                                        swipedOpenThreadId = if (open) thread.id else if (isSwiped) null else swipedOpenThreadId
                                    },
                                    onDeleteClick = {
                                        swipedOpenThreadId = null
                                        modalState.confirmRemoveDmThread = thread
                                    }
                                ) {
                                    SnapChatFeedRow(
                                        thread = thread,
                                        currentUserId = currentUserId,
                                        otherDirectoryEntry = otherDirEntry,
                                        directoryByUid = directoryByUid,
                                        otherPhotoBase64 = if (thread.isGroup) "" else directoryPhotoByUid[otherUid].orEmpty(),
                                        otherStatus = if (thread.isGroup) {
                                            PresenceStatus.OFFLINE
                                        } else {
                                            otherDirEntry?.displayedStatusFor(
                                                viewerIsStaff = staffCapabilities.isStaff,
                                                nowMillis = nowMillis
                                            ) ?: PresenceStatus.OFFLINE
                                        },
                                        typingLabel = rowTypingLabel,
                                        isActivePtt = isPttHere,
                                        isActiveVoiceCall = isVoiceCallHere,
                                        isActiveVideo = isVideoHere,
                                        hasFreshChirp = hasFreshChirpHere,
                                        isPinned = isPinnedHere,
                                        isAlwaysPttSelected = thread.id in alwaysPttThreadIds,
                                        isAutoPlayVoiceNotesSelected = thread.id in autoPlayEnabledThreadIds,
                                        isMasterAutoPlayEnabled = isAutoPlayMasterEnabled,
                                        isVolumeDownVoiceNoteTarget = !isAnyPttOrVoiceCallLive &&
                                            volumeDownVoiceNoteTargetThreadId == thread.id,
                                        showDuplicateTypeIndicator = hasDuplicateDisplayName,
                                        onTogglePin = if (!isSubAccount && !thread.voxOfficial) {
                                            {
                                                swipedOpenThreadId = null
                                                val inPinned = pinnedThreadIds.contains(thread.id)
                                                val inFavFriend = !thread.isGroup && favoriteFriendIds.contains(otherUid)
                                                if (inPinned) {
                                                    com.example.notifications.UserFavoritesPrefs.togglePinnedThread(
                                                        context = context,
                                                        userId = currentUserId,
                                                        threadId = thread.id
                                                    )
                                                }
                                                if (inFavFriend && !inPinned) {
                                                    com.example.notifications.UserFavoritesPrefs.toggleFavoriteFriend(
                                                        context = context,
                                                        userId = currentUserId,
                                                        friendUid = otherUid
                                                    )
                                                } else if (!inPinned && !inFavFriend) {
                                                    com.example.notifications.UserFavoritesPrefs.togglePinnedThread(
                                                        context = context,
                                                        userId = currentUserId,
                                                        threadId = thread.id
                                                    )
                                                }
                                            }
                                        } else null,
                                        onEndVoiceCall = if (isVoiceCallActive && activeVoiceCallThreadId == thread.id) {
                                            {
                                                onEndVoiceCall(thread)
                                                PrivateVoiceCallSessionManager.endCallForThread(context, thread.id)
                                            }
                                        } else null,
                                        onToggleQuickPtt = if (!thread.voxOfficial && !isSubAccount) {
                                            {
                                                swipedOpenThreadId = null
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (isPttHere) {
                                                    onDisconnectPttForThread(thread)
                                                } else {
                                                    LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                                                    val hasMic = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (hasMic) {
                                                        onConnectPttForThread(thread)
                                                    } else {
                                                        pendingPttMicThread = thread
                                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                    }
                                                }
                                            }
                                        } else null,
                                        onClick = {
                                            if (swipedOpenThreadId != null) {
                                                swipedOpenThreadId = null
                                            } else {
                                                com.example.notifications.DirectMessageNotificationHelper.clearChirpForThread(
                                                    context = context,
                                                    userId = currentUserId,
                                                    thread = thread
                                                )
                                                onOpenThread(thread.id)
                                            }
                                        },
                                        onLongClick = {
                                            swipedOpenThreadId = null
                                            if (!isSubAccount) {
                                                modalState.longPressedThread = thread
                                            }
                                        },
                                        onAvatarClick = {
                                            if (swipedOpenThreadId != null) {
                                                swipedOpenThreadId = null
                                            } else if (thread.isGroup) {
                                                onOpenThread(thread.id)
                                            } else if (otherUid.isNotBlank()) {
                                                modalState.profilePeekUserId = otherUid
                                            }
                                        }
                                    )
                                }
                            }

                            if (pinnedRegularThreads.isNotEmpty()) {
                                item(key = "section_chats_pinned") {
                                    ChatsGroupSectionHeader(
                                        title = "Pinned",
                                        count = pinnedRegularThreads.size,
                                        accentColor = ModAmber,
                                        isStarIcon = true,
                                        testTag = "chats_section_pinned"
                                    )
                                }
                                itemsIndexed(
                                    pinnedRegularThreads,
                                    key = { idx, thread -> "pinned_thread_${idx}_${thread.id}" }
                                ) { _, thread ->
                                    renderThreadRow(thread)
                                }
                            }

                            if (otherRecentThreads.isNotEmpty()) {
                                if (showSectionLabels) {
                                    item(key = "section_chats_recent") {
                                        ChatsGroupSectionHeader(
                                            title = "Recent",
                                            count = otherRecentThreads.size,
                                            accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            testTag = "chats_section_recent"
                                        )
                                    }
                                }
                                itemsIndexed(
                                    otherRecentThreads,
                                    key = { idx, thread -> "regular_thread_${idx}_${thread.id}" }
                                ) { _, thread ->
                                    renderThreadRow(thread)
                                }
                            }
                        }


                    }
                }
                }
            }
        }
    }

    if (modalState.hasAnyQuickOrStoryDialog) {
        ChatsHomeQuickAndStoryDialogs(
            context = context,
            modalState = modalState,
            currentUserId = currentUserId,
            userProfile = userProfile,
            staffCapabilities = staffCapabilities,
            directThreadsState = directThreadsState,
            friendships = friendships,
            acceptedFriends = acceptedFriends,
            otherDirectoryUsers = otherDirectoryUsers,
            directoryByUid = directoryByUid,
            nowMillis = nowMillis,
            isPublishingPost = isPublishingPost,
            viewerIsAdultVerified = viewerIsAdultVerified,
            activeStories = activeStories,
            groupedStories = groupedStories,
            friendStoryGroups = friendStoryGroups,
            suppressAutoWelcomeGuide = suppressAutoWelcomeGuide,
            onStartChatWithUser = onStartChatWithUser,
            onCreateQuickPost = onCreateQuickPost,
            onRequestAgeVerification = onRequestAgeVerification,
            onOpenBuyPoints = onOpenBuyPoints,
            onOpenUserProfile = onOpenUserProfile,
            onOpenFriendsTab = onOpenFriendsTab,
            onOpenProfileTab = onOpenProfileTab,
            onSendFriendRequest = onSendFriendRequest,
            onSendFriendRequestByHandle = onSendFriendRequestByHandle,
            onAcceptFriendRequest = onAcceptFriendRequest,
            onDeclineOrRemoveFriendship = onDeclineOrRemoveFriendship,
            onCreateStory = onCreateStory,
            onReactToStory = onReactToStory,
            onLikeStory = onLikeStory,
            onObserveStoryComments = onObserveStoryComments,
            onAddStoryComment = onAddStoryComment,
            onEditStoryComment = onEditStoryComment,
            onDeleteStoryComment = onDeleteStoryComment,
            onEditStory = onEditStory,
            onDeleteStory = onDeleteStory,
            onLoadStoryVideoChunks = onLoadStoryVideoChunks,
            onQuickReplyToStoryAuthor = onQuickReplyToStoryAuthor,
            onReplyStoryComment = onReplyStoryComment,
            onToggleStoryCommentReaction = onToggleStoryCommentReaction,
            onReportContent = onReportContent,
            onLoadUserRecentPosts = onLoadUserRecentPosts,
            onOpenPost = onOpenPost
        )
    }

    if (modalState.hasAnyThreadActionDialog) {
        ChatsHomeThreadActionDialogs(
            context = context,
            modalState = modalState,
            currentUserId = currentUserId,
            userProfile = userProfile,
            staffCapabilities = staffCapabilities,
            allThreads = allThreads,
            otherDirectoryUsers = otherDirectoryUsers,
            directoryByUid = directoryByUid,
            effectiveLivePttThreadId = effectiveLivePttThreadId,
            activeVoiceCallThreadId = activeVoiceCallThreadId,
            isVoiceCallActive = isVoiceCallActive,
            isAnyPttOrVoiceCallLive = isAnyPttOrVoiceCallLive,
            volumeDownVoiceNoteTargetThreadId = volumeDownVoiceNoteTargetThreadId,
            isVolVoiceNoteBannerHidden = isVolVoiceNoteBannerHidden,
            alwaysPttThreadIds = alwaysPttThreadIds,
            onStartVoiceCallForThread = onStartVoiceCallForThread,
            onRequestMicForVoiceCall = { thread ->
                pendingVoiceCallMicThread = thread
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onSelectVolumeDownVoiceNote = selectThreadForVolumeDownVoiceNote,
            onRequestMicForVolumeVoiceNote = { thread ->
                pendingVolumeVoiceNoteMicThread = thread
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onConnectPttForThread = onConnectPttForThread,
            onRequestMicForPtt = { thread ->
                pendingPttMicThread = thread
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDisconnectPttForThread = onDisconnectPttForThread,
            onAddUserToThread = onAddUserToThread,
            onRemoveUserFromThread = onRemoveUserFromThread,
            onRemoveDirectThread = onRemoveDirectThread
        )
    }

    if (modalState.hasAnyReportModerationDialog) {
        ChatsHomeReportModerationDialogs(
            modalState = modalState,
            staffCapabilities = staffCapabilities,
            openSafetyReports = openSafetyReports,
            onStartChatWithUser = onStartChatWithUser,
            onObserveUserFileNotes = onObserveUserFileNotes,
            onDeleteUserFileNote = onDeleteUserFileNote,
            onSendDirectAlert = onSendDirectAlert,
            onAskForAdminForReport = onAskForAdminForReport,
            onAddStaffNote = onAddStaffNote,
            onCloseReportsForUser = onCloseReportsForUser,
            onMuteUserFromReport = onMuteUserFromReport,
            onBanOrRequestBanFromReport = onBanOrRequestBanFromReport,
            onSuspendUserFromReport = onSuspendUserFromReport,
            onLoadUserProfileForRestrictions = onLoadUserProfileForRestrictions,
            onRestrictPrivilegesFromReport = onRestrictPrivilegesFromReport
        )
    }

    if (modalState.hasAnyBellOrSupportDialog) {
        ChatsHomeBellAndSupportDialogs(
            modalState = modalState,
            currentUserId = currentUserId,
            staffCapabilities = staffCapabilities,
            directoryByUid = directoryByUid,
            recentPostActivities = recentPostActivities,
            isSyncingBellNotifications = isSyncingBellNotifications,
            followingUserIds = followingUserIds,
            onOpenPostActivityNotification = onOpenPostActivityNotification,
            onFollowBackUser = onFollowBackUser,
            onStartChatWithUser = onStartChatWithUser,
            onOpenUserProfile = onOpenUserProfile,
            onCreateSupportTicket = onCreateSupportTicket,
            onRespondToSupportTicket = onRespondToSupportTicket,
            onEditSupportTicket = onEditSupportTicket,
            onDeleteSupportTicket = onDeleteSupportTicket
        )
    }
}

@Composable
private fun QuickFriendCircleItem(
    userId: String,
    name: String,
    colorHex: String,
    photoBase64: String,
    tier: StaffTier,
    presenceStatus: PresenceStatus,
    hasStory: Boolean = false,
    hasUnviewedStory: Boolean = false,
    onAvatarClick: () -> Unit = {},
    onClick: () -> Unit
) {
    val storyRingBrush = rememberStoryRingBrush()
    val viewedRingColor = MaterialTheme.colorScheme.outlineVariant
    val isOnline = presenceStatus == PresenceStatus.ONLINE

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .clickable(
                    onClickLabel = if (hasStory) "View $name's story" else "View $name's mini profile",
                    onClick = onAvatarClick
                )
                .then(
                    when {
                        hasStory && hasUnviewedStory -> Modifier.border(2.4.dp, storyRingBrush, CircleShape)
                        isOnline -> Modifier.border(2.2.dp, PresenceOnlineGreen, CircleShape)
                        hasStory -> Modifier.border(1.8.dp, viewedRingColor, CircleShape)
                        else -> Modifier.border(1.2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    }
                )
                .padding(3.dp)
                .testTag(if (hasStory) "quick_friend_story_avatar_$userId" else "quick_friend_avatar_$userId"),
            contentAlignment = Alignment.Center
        ) {
            SpeakingAvatarCircle(
                displayName = name,
                colorHex = colorHex,
                speakingLevel = 0f,
                micActive = false,
                size = 46.dp,
                photoBase64 = photoBase64,
                userId = userId
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(
                    onClickLabel = "View $name's mini profile",
                    onClick = onClick
                )
                .padding(horizontal = 2.dp, vertical = 1.dp)
                .testTag("quick_friend_name_$userId")
        ) {
            if (isOnline) {
                PresenceStatusDot(
                    status = presenceStatus,
                    size = 6.dp
                )
            }
            Text(
                text = formatStaffPrefixedUsername(
                    name = name,
                    tier = tier,
                    userId = userId
                ),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (hasUnviewedStory || isOnline) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = usernameColor(tier, userId = userId),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SwipeToRevealDeleteDmRow(
    threadId: String,
    isRevealed: Boolean,
    enabled: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val revealWidthDp = 92.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }
    var isDragging by remember(threadId) { mutableStateOf(false) }
    var dragOffsetPx by remember(threadId) { mutableFloatStateOf(if (isRevealed) -revealWidthPx else 0f) }

    LaunchedEffect(isRevealed, isDragging) {
        if (!isDragging) {
            dragOffsetPx = if (isRevealed) -revealWidthPx else 0f
        }
    }

    val animatedOffsetPx by animateFloatAsState(
        targetValue = if (isDragging) dragOffsetPx else if (isRevealed) -revealWidthPx else 0f,
        animationSpec = spring(stiffness = 480f, dampingRatio = 0.85f),
        label = "dm_swipe_offset"
    )
    val effectiveOffsetPx = if (isDragging) dragOffsetPx else animatedOffsetPx
    val revealFraction = (-effectiveOffsetPx / revealWidthPx).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxWidth()) {
        if (enabled && revealFraction > 0.04f) {
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Surface(
                    onClick = {
                        onRevealChange(false)
                        onDeleteClick()
                    },
                    shape = RectangleShape,
                    color = LiveCoral,
                    modifier = Modifier
                        .width(92.dp)
                        .fillMaxHeight()
                        .alpha(revealFraction)
                        .testTag("chat_swipe_delete_button_$threadId")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete DM",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(effectiveOffsetPx.roundToInt(), 0) }
                .then(
                    if (enabled) {
                        Modifier.pointerInput(threadId, revealWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isDragging = true
                                },
                                onDragEnd = {
                                    isDragging = false
                                    val shouldReveal = dragOffsetPx <= -revealWidthPx * 0.35f
                                    dragOffsetPx = if (shouldReveal) -revealWidthPx else 0f
                                    onRevealChange(shouldReveal)
                                },
                                onDragCancel = {
                                    isDragging = false
                                    val shouldReveal = dragOffsetPx <= -revealWidthPx * 0.35f
                                    dragOffsetPx = if (shouldReveal) -revealWidthPx else 0f
                                    onRevealChange(shouldReveal)
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    val next = (dragOffsetPx + dragAmount).coerceIn(-revealWidthPx, 0f)
                                    if (next != dragOffsetPx || dragAmount < 0f) {
                                        change.consume()
                                        dragOffsetPx = next
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SnapChatFeedRow(
    thread: DirectThread,
    currentUserId: String,
    otherDirectoryEntry: DirectoryEntry? = null,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap(),
    otherPhotoBase64: String,
    otherStatus: PresenceStatus,
    typingLabel: String? = null,
    isActivePtt: Boolean = false,
    isActiveVoiceCall: Boolean = false,
    isActiveVideo: Boolean = false,
    hasFreshChirp: Boolean = false,
    isPinned: Boolean = false,
    isAlwaysPttSelected: Boolean = false,
    isAutoPlayVoiceNotesSelected: Boolean = false,
    isMasterAutoPlayEnabled: Boolean = false,
    isVolumeDownVoiceNoteTarget: Boolean = false,
    showDuplicateTypeIndicator: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onEndVoiceCall: (() -> Unit)? = null,
    onToggleQuickPtt: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAvatarClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null
) {
    val isGroup = thread.isGroupConversation()
    val isVoxOfficial = thread.voxOfficial
    val isGiftReceived = thread.isGiftReceivedThread()
    val isActiveVoiceOrPtt = !isVoxOfficial && (isActivePtt || isActiveVoiceCall || isActiveVideo)
    val rowContext = LocalContext.current
    LaunchedEffect(Unit) {
        com.example.notifications.FriendCustomizationPrefs.ensureLoaded(rowContext)
    }
    val friendNicknames by com.example.notifications.FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
    val _liveNames = com.example.ui.components.LocalLiveDisplayNamesByUserId.current
    val baseTitle = if (!isGroup && !isVoxOfficial && otherDirectoryEntry != null && otherDirectoryEntry.effectiveDisplayName().isNotBlank()) {
        otherDirectoryEntry.effectiveDisplayName()
    } else {
        thread.displayTitle(currentUserId)
    }
    val title = if (!isGroup && !isVoxOfficial) {
        com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
            nicknamesMap = friendNicknames,
            friendUserId = thread.otherUserId(currentUserId),
            fallbackName = baseTitle
        )
    } else {
        baseTitle
    }
    val otherColorHex = thread.otherColorHex(currentUserId)
    val otherUidForBadges = if (isGroup || isVoxOfficial) null else thread.otherUserId(currentUserId)
    val rawOtherTier = when {
        isGroup || isVoxOfficial -> StaffTier.USER
        otherDirectoryEntry != null && otherDirectoryEntry.isAdminIdentityDisguised() ->
            otherDirectoryEntry.tierEnum()
        otherDirectoryEntry != null && otherDirectoryEntry.tierEnum() != StaffTier.USER ->
            otherDirectoryEntry.tierEnum()
        else -> thread.otherTier(currentUserId)
    }
    val otherTier = if (isGroup || isVoxOfficial) {
        StaffTier.USER
    } else {
        resolveEffectiveStaffTier(tier = rawOtherTier, userId = otherUidForBadges)
    }
    val isUnread = thread.isUnreadFor(currentUserId)
    val lastSentByMe = thread.lastMessageSenderId == currentUserId

    val vox = VoxTheme.colors
    val baseSurface = vox.cardSurface
    val cardColor = when {
        isGiftReceived -> vox.streakBadge.container.copy(alpha = 0.5f).compositeOver(baseSurface)
        isVoxOfficial -> vox.dangerBadge.container.copy(alpha = 0.45f).compositeOver(baseSurface)
        isActiveVoiceOrPtt -> vox.onlineBadge.container.copy(alpha = 0.55f).compositeOver(baseSurface)
        hasFreshChirp -> vox.streakBadge.container.copy(alpha = 0.45f).compositeOver(baseSurface)
        isUnread -> MaterialTheme.colorScheme.primary.copy(alpha = 0.06f).compositeOver(baseSurface)
        isPinned -> vox.streakBadge.container.copy(alpha = 0.25f).compositeOver(baseSurface)
        else -> baseSurface
    }

    val talkStreak = if (!isGroup && !isVoxOfficial) thread.activeTalkStreakCount() else 0
    val hasVipBadge = (!otherUidForBadges.isNullOrBlank() && otherUidForBadges in LocalVipBadgeUserIds.current) ||
        (!isGroup && !isVoxOfficial && otherDirectoryEntry?.hasVipProfileBadge() == true)
    val hasProBadge = (!otherUidForBadges.isNullOrBlank() && otherUidForBadges in LocalProUserIds.current) ||
        (!isGroup && !isVoxOfficial && otherDirectoryEntry?.isProActive() == true)
    val hasSecondaryBadges = isVoxOfficial ||
        isGroup ||
        otherTier != StaffTier.USER ||
        hasVipBadge ||
        hasProBadge ||
        talkStreak >= 3 ||
        (isAlwaysPttSelected && !isVoxOfficial) ||
        (isAutoPlayVoiceNotesSelected && !isVoxOfficial) ||
        isVolumeDownVoiceNoteTarget ||
        (!isActiveVoiceCall && !isActiveVideo && hasFreshChirp)

    val dividerColor = when {
        isGiftReceived -> vox.streakBadge.border
        isVoxOfficial -> vox.dangerBadge.border
        isActiveVoiceOrPtt -> SafetyEmerald.copy(alpha = 0.7f)
        isVolumeDownVoiceNoteTarget -> vox.dangerBadge.border
        hasFreshChirp -> vox.streakBadge.border
        else -> vox.cardBorder
    }

    Surface(
        shape = RectangleShape,
        color = cardColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(
                when {
                    isVoxOfficial -> "vox_official_pinned_row_${thread.id}"
                    isActiveVoiceOrPtt -> "chat_thread_active_green_row_${thread.id}"
                    else -> "chat_thread_row_${thread.id}"
                }
            )
    ) {
        val displayScale = LocalDisplayScale.current
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(
                    start = 12.dp,
                    end = 6.dp,
                    top = displayScale.chatRowVerticalPadding,
                    bottom = displayScale.chatRowVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isVoxOfficial) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isGiftReceived) ModAmber else SnapBlue)
                        .border(
                            width = if (isUnread) 1.8.dp else 1.dp,
                            color = if (isUnread) {
                                if (isGiftReceived) androidx.compose.ui.graphics.Color.White else ModAmber
                            } else {
                                androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f)
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGiftReceived) Icons.Rounded.CardGiftcard else Icons.Rounded.Verified,
                        contentDescription = if (isGiftReceived) "Gift Received" else "Official VOX Message",
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (isGroup) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActiveVoiceOrPtt) SafetyEmerald.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .border(
                            width = if (isActiveVoiceOrPtt || isUnread) 1.8.dp else 1.dp,
                            color = when {
                                isActiveVoiceOrPtt -> SafetyEmerald
                                isUnread -> SnapBlue
                                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            },
                            shape = CircleShape
                        )
                        .clickable(onClick = onAvatarClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Group chat",
                        tint = if (isActiveVoiceOrPtt) SafetyEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                val otherUidAvatar = thread.otherUserId(currentUserId)
                Box(
                    modifier = Modifier.then(
                        if (isActiveVoiceOrPtt) {
                            Modifier
                                .border(1.4.dp, SafetyEmerald, CircleShape)
                                .padding(1.5.dp)
                        } else {
                            Modifier
                        }
                    )
                ) {
                    SpeakingAvatarCircle(
                        displayName = title,
                        colorHex = otherColorHex,
                        speakingLevel = if (isUnread) 0.5f else 0f,
                        micActive = isUnread,
                        size = 40.dp,
                        photoBase64 = otherPhotoBase64,
                        userId = otherUidAvatar,
                        modifier = Modifier.clickable(onClick = onAvatarClick)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Single-line compact header: presence dot + inline @Admin/@Support username + compact streak/PTT indicators + timestamp
                val otherUid = if (isGroup || isVoxOfficial) null else thread.otherUserId(currentUserId)
                val effectiveOtherTier = if (!otherUid.isNullOrBlank() && otherUid in LocalDisguisedAdminUserIds.current) {
                    LocalEffectiveStaffTiersByUserId.current[otherUid] ?: StaffTier.USER
                } else {
                    otherTier
                }
                val displayUsername = if (isVoxOfficial || isGroup) {
                    title
                } else {
                    formatStaffPrefixedUsername(
                        name = title,
                        tier = effectiveOtherTier,
                        userId = otherUid
                    )
                }
                val resolvedNameColor = when {
                    isGiftReceived -> ModAmber
                    isVoxOfficial -> SnapBlue
                    isGroup -> MaterialTheme.colorScheme.onSurface
                    effectiveOtherTier == StaffTier.ADMIN -> if (vox.isDark) AdminNameRedDark else AdminNameRedLight
                    effectiveOtherTier == StaffTier.SUPPORT -> if (vox.isDark) SupportNameGreenDark else SupportNameGreenLight
                    else -> usernameColor(otherTier, userId = otherUid)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!isGroup && !isVoxOfficial) {
                        PresenceStatusDot(
                            status = otherStatus,
                            modifier = Modifier.testTag("chat_row_presence_${thread.id}")
                        )
                    }
                    if (isGroup && !isVoxOfficial) {
                        val groupAnnotatedTitle = buildDirectThreadGroupTitleAnnotated(
                            thread = thread,
                            currentUserId = currentUserId,
                            directoryByUid = directoryByUid,
                            friendNicknames = friendNicknames,
                            defaultColor = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = groupAnnotatedTitle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = displayScale.usernameVerticalPadding)
                        )
                    } else {
                        Text(
                            text = displayUsername,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                fontWeight = if (isUnread || isVoxOfficial || effectiveOtherTier != StaffTier.USER) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.SemiBold
                                }
                            ),
                            color = resolvedNameColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = displayScale.usernameVerticalPadding)
                                .openReportUsernameBorder(otherUid)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.wrapContentWidth()
                    ) {
                        if (showDuplicateTypeIndicator && !isVoxOfficial) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isGroup) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                } else {
                                    vox.neutralBadge.container
                                },
                                border = BorderStroke(
                                    0.7.dp,
                                    if (isGroup) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else vox.neutralBadge.border
                                ),
                                modifier = Modifier.testTag("chat_duplicate_type_badge_${thread.id}")
                            ) {
                                Text(
                                    text = if (isGroup) "Group · ${thread.participantIds.size}" else "DM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isGroup) MaterialTheme.colorScheme.primary else vox.neutralBadge.content,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        } else if (isGroup) {
                            Text(
                                text = "· ${thread.participantIds.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth()
                            )
                        } else if (isVoxOfficial) {
                            Text(
                                text = if (isGiftReceived) "• Gift" else "• Official",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isGiftReceived) ModAmber else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth()
                            )
                        }

                        if (!isGroup && !isVoxOfficial && talkStreak >= 3) {
                            Text(
                                text = "🔥$talkStreak",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (thread.isTalkStreakExpiringToday()) LiveCoral else ModAmber,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .testTag("chat_talk_streak_${thread.id}")
                            )
                        }
                        if (isAlwaysPttSelected && !isVoxOfficial) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .testTag("chat_always_ptt_badge_${thread.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Always PTT enabled",
                                    tint = SafetyEmerald,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "PTT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SafetyEmerald,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth()
                                )
                            }
                        }
                        if (isAutoPlayVoiceNotesSelected && !isVoxOfficial) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = if (isMasterAutoPlayEnabled) {
                                    "Auto-Play Voice Notes active"
                                } else {
                                    "Auto-Play Voice Notes selected"
                                },
                                tint = if (isMasterAutoPlayEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .testTag("chat_autoplay_badge_${thread.id}")
                            )
                        }
                        if (isVolumeDownVoiceNoteTarget && !isVoxOfficial) {
                            Text(
                                text = "VN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = LiveCoral,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .testTag("chat_vol_voice_note_badge_${thread.id}")
                            )
                        }
                        if (!isActiveVoiceCall && !isActiveVideo && hasFreshChirp) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "New chirp",
                                tint = ModAmber,
                                modifier = Modifier
                                    .size(12.dp)
                                    .testTag("chat_fresh_chirp_badge_${thread.id}")
                            )
                        }

                        Text(
                            text = formatTimestampShort(thread.updatedAt),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth()
                        )
                    }
                }

                // Single-line compact subtitle: typing OR active call/video OR status + last message preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!typingLabel.isNullOrBlank()) {
                        Text(
                            text = typingLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = SafetyEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("thread_typing_preview_${thread.id}")
                        )
                    } else if (isActiveVoiceCall || isActiveVideo) {
                        val statusColor = if (isActiveVideo && !isActiveVoiceCall) LiveCoral else SafetyEmerald
                        val statusIcon = if (isActiveVoiceCall) Icons.Rounded.Call else Icons.Rounded.Videocam
                        val statusLabel = when {
                            isActiveVoiceCall && isActiveVideo -> "Video · Call"
                            isActiveVoiceCall -> "In Call"
                            else -> "Live Video"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.testTag("chat_active_voice_ptt_badge_${thread.id}")
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = statusLabel,
                                tint = statusColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                ),
                                color = statusColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (thread.lastMessageText.isNotBlank()) {
                            Text(
                                text = "· ${thread.lastMessageText}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        when {
                            isUnread -> {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(2.5.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            lastSentByMe && thread.lastMessageText.isNotBlank() -> {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Delivered",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .border(1.5.dp, SnapBlue, RoundedCornerShape(2.5.dp))
                                )
                            }
                        }
                        Text(
                            text = when {
                                thread.lastMessageText.isNotBlank() -> thread.lastMessageText
                                isUnread -> "New Chat"
                                else -> "Tap to chat"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(start = 4.dp)
            ) {
                if (onToggleQuickPtt != null && !isVoxOfficial) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(width = 44.dp, height = 48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleQuickPtt)
                            .testTag("chat_quick_ptt_button_${thread.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            shadowElevation = if (isActivePtt) 4.dp else 2.dp,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (isActivePtt) {
                                            Modifier.background(SafetyEmerald, CircleShape)
                                        } else {
                                            Modifier.background(vox.primaryButtonBrush, CircleShape)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = if (isActivePtt) "Disconnect Push-to-Talk with $title" else "Connect Push-to-Talk with $title",
                                    tint = if (isActivePtt) Color.White else vox.primaryButtonContent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (isVoxOfficial && onRemoveClick != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(width = 38.dp, height = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = onRemoveClick,
                            modifier = Modifier.testTag("chats_remove_vox_official_${thread.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove VOX Official DM",
                                tint = LiveCoral,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                } else if (onTogglePin != null && !isVoxOfficial) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(width = 38.dp, height = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.testTag("chat_pin_button_${thread.id}")
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = if (isPinned) "Unpin $title" else "Pin $title",
                                tint = if (isPinned) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = if (isActiveVoiceOrPtt || isVoxOfficial) 1.25.dp else 1.dp,
            color = dividerColor
        )
        }
    }
}

@Composable
private fun ChatsGroupSectionHeader(
    title: String,
    count: Int,
    accentColor: Color,
    showLiveDot: Boolean = false,
    isStarIcon: Boolean = false,
    testTag: String
) {
    val vox = VoxTheme.colors
    Surface(
        shape = RectangleShape,
        color = vox.cardSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showLiveDot) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                } else if (isStarIcon) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    ),
                    color = accentColor
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            HorizontalDivider(color = vox.cardBorder)
        }
    }
}

@Composable
internal fun NewPrivateChatSheetContent(
    friends: List<Friendship>,
    directoryUsers: List<DirectoryEntry>,
    directoryByUid: Map<String, DirectoryEntry>,
    currentUserId: String,
    currentUsername: String? = null,
    viewerIsStaff: Boolean,
    nowMillis: Long,
    onClose: () -> Unit = {},
    onSelectUser: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val friendIds = remember(friends, currentUserId) {
        friends.map { it.otherUserId(currentUserId) }.toSet()
    }
    val filteredFriends = remember(friends, query, currentUserId) {
        val q = query.trim()
        friends.filter {
            val otherTier = it.otherTier(currentUserId)
            q.isEmpty() ||
                it.otherName(currentUserId).contains(q, ignoreCase = true) ||
                (otherTier != StaffTier.ADMIN && it.otherHandle(currentUserId).contains(q, ignoreCase = true))
        }
    }
    val filteredOthers = remember(directoryUsers, friendIds, query) {
        val q = query.trim()
        directoryUsers.filter {
            val resolvedName = it.effectiveDisplayName().ifBlank { it.displayName }
            !friendIds.contains(it.userId) &&
                (q.isEmpty() ||
                    resolvedName.contains(q, ignoreCase = true) ||
                    it.displayName.contains(q, ignoreCase = true) ||
                    (it.tierEnum() != StaffTier.ADMIN && it.handle.contains(q, ignoreCase = true)))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "New Message",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("close_new_chat_dialog_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close new message popup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(40) },
            placeholder = {
                Text(
                    text = "Search people…",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_chat_search_input")
        )

        NewChatInviteShareRow(
            username = currentUsername,
            onClick = { shareVoxInvite(context, currentUsername) }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (filteredFriends.isNotEmpty()) {
                Text(
                    text = "Your Friends",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                filteredFriends.forEach { f ->
                    val uid = f.otherUserId(currentUserId)
                    val handle = f.otherHandle(currentUserId)
                    val dirName = directoryByUid[uid]?.effectiveDisplayName()?.ifBlank { null }
                    val name = dirName ?: f.otherName(currentUserId).ifBlank {
                        handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member"
                    }
                    val color = f.otherColorHex(currentUserId)
                    val tier = f.otherTier(currentUserId)
                    NewChatPickerRow(
                        userId = uid,
                        name = name,
                        handle = handle,
                        colorHex = color,
                        tier = tier,
                        presenceStatus = directoryByUid[uid]?.displayedStatusFor(
                            viewerIsStaff = viewerIsStaff,
                            nowMillis = nowMillis
                        ) ?: PresenceStatus.OFFLINE,
                        dmPolicy = directoryByUid[uid]?.dmPolicyEnum() ?: DmPolicy.OPEN,
                        onClick = { onSelectUser(uid, name, color, tier) }
                    )
                }
            }

            if (filteredOthers.isNotEmpty()) {
                Text(
                    text = "People on VOX",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                filteredOthers.forEach { entry ->
                    val resolvedName = entry.effectiveDisplayName()
                        .ifBlank { entry.displayName }
                        .ifBlank { entry.handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member" }
                    NewChatPickerRow(
                        userId = entry.userId,
                        name = resolvedName,
                        handle = entry.handle,
                        colorHex = entry.avatarColorHex,
                        tier = entry.tierEnum(),
                        presenceStatus = entry.displayedStatusFor(
                            viewerIsStaff = viewerIsStaff,
                            nowMillis = nowMillis
                        ),
                        dmPolicy = entry.dmPolicyEnum(),
                        onClick = {
                            onSelectUser(entry.userId, resolvedName, entry.avatarColorHex, entry.tierEnum())
                        }
                    )
                }
            }

            if (filteredFriends.isEmpty() && filteredOthers.isEmpty()) {
                Text(
                    text = "No matching users found yet. Invite friends to sign in with Google!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        }
    }
}

@Composable
internal fun AddFriendsQuickWindowContent(
    friendships: List<Friendship>,
    directoryUsers: List<DirectoryEntry>,
    currentUserId: String,
    viewerIsStaff: Boolean,
    nowMillis: Long,
    onClose: () -> Unit,
    onOpenFullFriends: () -> Unit,
    onSendFriendRequest: (DirectoryEntry) -> Unit,
    onSendFriendRequestByHandle: (String) -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onDeclineOrRemoveFriendship: (Friendship) -> Unit,
    onStartChat: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    val pageSize = 20
    var query by remember { mutableStateOf("") }
    var visibleUserLimit by remember { mutableIntStateOf(pageSize) }
    val cleanQuery = query.trim().removePrefix("@")
    val listState = rememberLazyListState()

    val incomingRequests = remember(friendships, currentUserId) {
        friendships.filter { it.isIncomingFor(currentUserId) }
    }
    val friendshipByOtherUid = remember(friendships, currentUserId) {
        friendships.associateBy { it.otherUserId(currentUserId) }
    }
    val filteredUsers = remember(directoryUsers, query, friendshipByOtherUid) {
        val q = query.trim().removePrefix("@")
        directoryUsers
            .filter { entry ->
                val resolvedName = entry.effectiveDisplayName().ifBlank { entry.displayName }
                q.isEmpty() ||
                    resolvedName.contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true))
            }
            .sortedWith(
                compareBy<DirectoryEntry> { entry ->
                    val f = friendshipByOtherUid[entry.userId]
                    when {
                        f == null -> 0
                        f.isIncomingFor(currentUserId) -> 1
                        f.isOutgoingFor(currentUserId) -> 2
                        else -> 3
                    }
                }.thenBy { entry ->
                    entry.effectiveDisplayName().ifBlank { entry.displayName }.lowercase()
                }
            )
    }
    val visibleUsers = remember(filteredUsers, visibleUserLimit) {
        filteredUsers.take(visibleUserLimit)
    }
    val hasMoreUsers = filteredUsers.size > visibleUsers.size

    LaunchedEffect(query) {
        visibleUserLimit = pageSize
        listState.scrollToItem(0)
    }

    LaunchedEffect(listState, filteredUsers.size) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible to info.totalItemsCount
        }.collect { (lastVisible, totalItems) ->
            if (totalItems > 0 && lastVisible >= totalItems - 3 && visibleUserLimit < filteredUsers.size) {
                visibleUserLimit = (visibleUserLimit + pageSize).coerceAtMost(filteredUsers.size)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Add Friends",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Browse usernames or search by @handle",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onOpenFullFriends,
                modifier = Modifier.testTag("chats_add_friends_open_full_button")
            ) {
                Text("Friends Page", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("close_add_friends_dialog_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close add friends popup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(40) },
            placeholder = {
                Text(
                    text = "Search username or @handle…",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chats_add_friends_search_input")
        )

        if (cleanQuery.length >= 2 && !cleanQuery.contains(" ")) {
            OutlinedButton(
                onClick = {
                    onSendFriendRequestByHandle(cleanQuery)
                    query = ""
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chats_add_friend_exact_handle_button")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Send Request to @$cleanQuery",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 420.dp)
                .testTag("chats_add_friends_user_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 6.dp)
        ) {
            if (incomingRequests.isNotEmpty() && cleanQuery.isEmpty()) {
                item(key = "incoming_requests_header") {
                    Text(
                        text = "Friend Requests (${incomingRequests.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(
                    items = incomingRequests,
                    key = { req -> "req_${req.id.ifBlank { req.otherUserId(currentUserId) }}" }
                ) { req ->
                    val otherUid = req.otherUserId(currentUserId)
                    val tier = req.otherTier(currentUserId)
                    val handle = req.otherHandle(currentUserId)
                    val name = req.otherName(currentUserId).ifBlank {
                        handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member"
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = name,
                                    colorHex = req.otherColorHex(currentUserId),
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 40.dp,
                                    userId = otherUid
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = usernameColor(tier, userId = otherUid),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (tier != StaffTier.ADMIN && handle.isNotBlank()) {
                                        Text(
                                            text = "@$handle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onAcceptFriendRequest(req) },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chats_dialog_accept_$otherUid")
                                ) {
                                    Text("Accept", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onDeclineOrRemoveFriendship(req) },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Decline", style = MaterialTheme.typography.labelMedium, color = LiveCoral)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "usernames_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (hasMoreUsers) {
                            "Usernames (${visibleUsers.size} of ${filteredUsers.size})"
                        } else {
                            "Usernames (${filteredUsers.size})"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasMoreUsers) {
                        Text(
                            text = "Scroll for more",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (filteredUsers.isEmpty()) {
                item(key = "empty_users") {
                    Text(
                        text = "No matching usernames found yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                items(
                    items = visibleUsers,
                    key = { person -> person.userId }
                ) { person ->
                    val tier = person.tierEnum()
                    val resolvedName = person.effectiveDisplayName()
                        .ifBlank { person.displayName }
                        .ifBlank { person.handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member" }
                    val existingFriendship = friendshipByOtherUid[person.userId]
                    val presenceStatus = person.displayedStatusFor(
                        viewerIsStaff = viewerIsStaff,
                        nowMillis = nowMillis
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUserProfile(person.userId) }
                            .testTag("chats_add_friend_row_${person.userId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SpeakingAvatarCircle(
                                displayName = resolvedName,
                                colorHex = person.avatarColorHex,
                                speakingLevel = 0f,
                                micActive = false,
                                size = 40.dp,
                                photoBase64 = person.photoBase64,
                                userId = person.userId
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PresenceStatusDot(status = presenceStatus)
                                    Text(
                                        text = resolvedName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = usernameColor(tier, isPro = person.isProActive(), userId = person.userId),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (tier != StaffTier.ADMIN && person.handle.isNotBlank()) {
                                        Text(
                                            text = "@${person.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    StaffTierBadge(
                                        tier = tier,
                                        userId = person.userId,
                                        isVipFallback = person.hasVipProfileBadge(),
                                        isProFallback = person.isProActive()
                                    )
                                }
                            }
                            when {
                                existingFriendship == null -> {
                                    Button(
                                        onClick = { onSendFriendRequest(person) },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("chats_dialog_add_${person.userId}")
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                existingFriendship.isAccepted() -> {
                                    OutlinedButton(
                                        onClick = {
                                            onStartChat(person.userId, resolvedName, person.avatarColorHex, tier)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("chats_dialog_chat_${person.userId}")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Chat", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                existingFriendship.isIncomingFor(currentUserId) -> {
                                    Button(
                                        onClick = { onAcceptFriendRequest(existingFriendship) },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Accept", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                else -> {
                                    OutlinedButton(
                                        onClick = { onDeclineOrRemoveFriendship(existingFriendship) },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Sent", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (hasMoreUsers) {
                    item(key = "load_more_users") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = {
                                    visibleUserLimit = (visibleUserLimit + pageSize).coerceAtMost(filteredUsers.size)
                                },
                                modifier = Modifier.testTag("chats_add_friends_load_more_button")
                            ) {
                                Text(
                                    text = "Load more (${(filteredUsers.size - visibleUsers.size).coerceAtMost(pageSize)} more)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewChatPickerRow(
    userId: String,
    name: String,
    handle: String,
    colorHex: String,
    tier: StaffTier,
    presenceStatus: PresenceStatus = PresenceStatus.OFFLINE,
    dmPolicy: DmPolicy = DmPolicy.OPEN,
    onClick: () -> Unit
) {
    val displayLabel = name.ifBlank {
        handle.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "VOX Member"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpeakingAvatarCircle(
                displayName = displayLabel,
                colorHex = colorHex,
                speakingLevel = 0f,
                micActive = false,
                size = 36.dp,
                userId = userId
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PresenceStatusDot(status = presenceStatus)
                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = usernameColor(tier, userId = userId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StaffTierBadge(tier = tier, userId = userId)
                }
                if (tier != StaffTier.ADMIN && handle.isNotBlank()) {
                    Text(
                        text = "@$handle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            when (dmPolicy) {
                DmPolicy.FRIENDS_ONLY -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SafetyEmerald.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = "Friends only private messages",
                                tint = SafetyEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Friends",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SafetyEmerald
                            )
                        }
                    }
                }
                DmPolicy.PAID -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ModAmber.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Paid private messages",
                                tint = ModAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "\$5 DM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ModAmber
                            )
                        }
                    }
                }
                DmPolicy.DISABLED -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = "Private messages off",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "DMs Off",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                DmPolicy.OPEN -> {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = "Start chat",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatsTopFilterPillButton(
    label: String,
    selected: Boolean,
    badgeCount: Int,
    accentColor: Color,
    highlighted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    iconContentDescription: String?,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val isAlertHighlight = highlighted && accentColor == LiveCoral
    val pillShape = RoundedCornerShape(999.dp)
    val contentTint = when {
        selected -> vox.activePillContent
        isAlertHighlight -> vox.dangerBadge.content
        highlighted -> accentColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderStroke = when {
        selected -> null
        isAlertHighlight -> BorderStroke(1.dp, vox.dangerBadge.border)
        highlighted -> BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
        else -> BorderStroke(1.dp, vox.cardBorder)
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .wrapContentWidth()
                .clip(pillShape)
                .then(
                    when {
                        selected -> Modifier.background(vox.activePillBrush, pillShape)
                        isAlertHighlight -> Modifier.background(vox.dangerBadge.container, pillShape)
                        highlighted -> Modifier.background(accentColor.copy(alpha = 0.12f), pillShape)
                        else -> Modifier.background(vox.cardSurface, pillShape)
                    }
                )
                .then(if (borderStroke != null) Modifier.border(borderStroke, pillShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(horizontal = if (compact) 11.dp else 13.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = iconContentDescription,
                    tint = when {
                        selected -> vox.activePillContent
                        isAlertHighlight -> vox.dangerBadge.content
                        highlighted -> accentColor
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                    },
                    modifier = Modifier.size(if (compact) 12.dp else 13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = if (compact) 11.5.sp else 12.5.sp,
                    fontWeight = if (selected || highlighted) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp
                ),
                color = contentTint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        selected -> vox.activePillContent.copy(alpha = 0.24f)
                        isAlertHighlight -> vox.dangerBadge.content
                        highlighted -> accentColor
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = when {
                            selected -> vox.activePillContent
                            isAlertHighlight -> Color.White
                            highlighted -> accentColor.contrastingForeground()
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 1.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                }
            }
        }
    }
}

private val VOX_POST_STYLE_TAG_REGEX = Regex("""\[\[VOX_POST_STYLE:[^\]]*\]\]\s*""")
private val VOX_STORY_TAG_REGEX = Regex("""\[\[VOX_STORY:[^\]]*\]\]\s*""")

internal fun stripVoxPostStyleTag(raw: String): String {
    if (raw.isBlank()) return ""
    return runCatching {
        VOX_STORY_TAG_REGEX.replace(
            VOX_POST_STYLE_TAG_REGEX.replace(raw, ""),
            ""
        ).trim()
    }.getOrElse { raw.trim() }
}
