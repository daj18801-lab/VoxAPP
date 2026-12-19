package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.BELL_FIRESTORE_PAGE_SIZE
import com.example.notifications.BellNotificationFeedItem
import com.example.notifications.BellNotificationFirestoreStore
import com.example.notifications.BellNotificationSync
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.mergePaginatedBellFeedItems
import com.example.notifications.shouldTriggerBellLoadMore
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.launch
import com.example.data.AlertSeverity
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.PostComment
import com.example.data.ProfilePost
import com.example.data.ReelChunk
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
import com.example.notifications.PostActivityNotificationEvent
import com.example.ui.components.AddStaffNoteDialog
import com.example.ui.components.AddUserToDirectThreadDialog
import com.example.ui.components.AskForAdminDialog
import com.example.ui.components.ConfirmRemoveDirectThreadDialog
import com.example.ui.components.DirectThreadLongPressDialog
import com.example.ui.components.FeatureRestrictionsDialog
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.OpenReportUserLongPressMenuDialog
import com.example.ui.components.OpenReportedUserItem
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.QuickCreatePostSheet
import com.example.ui.components.RemoveUserFromDirectThreadDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.RequestBanOrAdminBanDialog
import com.example.ui.components.ResolveReportActionMenuDialog
import com.example.ui.components.StaffMuteDurationDialog
import com.example.ui.components.StaffUserReportsDialog
import com.example.ui.components.UserStoryGroup
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.flow.Flow

@Stable
internal class ChatsHomeModalState {
    var showNewChatSheet by mutableStateOf(false)
    var showAddFriendsDialog by mutableStateOf(false)
    var showQuickCreateSheet by mutableStateOf(false)
    var quickCreateInitialMode by mutableStateOf(QuickCreateMode.POST)
    var viewingStoryGroupIndex by mutableStateOf<Int?>(null)
    var viewingStoryInitialSlideIndex by mutableIntStateOf(0)
    var viewingFriendsOnlyStories by mutableStateOf(false)
    var reportTarget by mutableStateOf<ReportContentTarget?>(null)
    var profilePeekUserId by mutableStateOf<String?>(null)
    var showPostActivityNotifSheet by mutableStateOf(false)
    var bellSheetNewlyOpenedIds by mutableStateOf<Set<String>>(emptySet())
    var showWelcomeGuide by mutableStateOf(false)

    var longPressedThread by mutableStateOf<DirectThread?>(null)
    var addUserTargetThread by mutableStateOf<DirectThread?>(null)
    var removeUserTargetThread by mutableStateOf<DirectThread?>(null)
    var confirmRemoveDmThread by mutableStateOf<DirectThread?>(null)

    var showCreateTicketDialog by mutableStateOf(false)
    var ticketTargetStaff by mutableStateOf<DirectoryEntry?>(null)
    var ticketBeingReplied by mutableStateOf<SupportTicket?>(null)
    var longPressedTicket by mutableStateOf<SupportTicket?>(null)
    var viewingTicket by mutableStateOf<SupportTicket?>(null)
    var editingTicket by mutableStateOf<SupportTicket?>(null)
    var deletingTicket by mutableStateOf<SupportTicket?>(null)

    var longPressedReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var viewingReportsTarget by mutableStateOf<OpenReportedUserItem?>(null)
    var resolvingReportTarget by mutableStateOf<OpenReportedUserItem?>(null)
    var sendingAlertToReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var askingAdminForReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var addingNoteToReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var mutingReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var banningReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var suspendingReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var restrictingReportUser by mutableStateOf<OpenReportedUserItem?>(null)
    var loadedRestrictProfile by mutableStateOf<UserProfile?>(null)
    var loadingRestrictProfile by mutableStateOf(false)

    fun closeBellSheet() {
        bellSheetNewlyOpenedIds = emptySet()
        showPostActivityNotifSheet = false
    }

    val hasAnyQuickOrStoryDialog: Boolean
        get() = showWelcomeGuide ||
            showNewChatSheet ||
            showAddFriendsDialog ||
            showQuickCreateSheet ||
            viewingStoryGroupIndex != null ||
            reportTarget != null ||
            profilePeekUserId != null

    val hasAnyThreadActionDialog: Boolean
        get() = longPressedThread != null ||
            addUserTargetThread != null ||
            removeUserTargetThread != null ||
            confirmRemoveDmThread != null

    val hasAnyReportModerationDialog: Boolean
        get() = longPressedReportUser != null ||
            viewingReportsTarget != null ||
            resolvingReportTarget != null ||
            sendingAlertToReportUser != null ||
            askingAdminForReportUser != null ||
            addingNoteToReportUser != null ||
            mutingReportUser != null ||
            banningReportUser != null ||
            suspendingReportUser != null ||
            restrictingReportUser != null

    val hasAnyBellOrSupportDialog: Boolean
        get() = showPostActivityNotifSheet ||
            showCreateTicketDialog ||
            ticketBeingReplied != null ||
            longPressedTicket != null ||
            viewingTicket != null ||
            editingTicket != null ||
            deletingTicket != null

    fun hasAnyBackOverlay(swipedOpenThreadId: String?): Boolean =
        reportTarget != null ||
            viewingStoryGroupIndex != null ||
            showQuickCreateSheet ||
            showNewChatSheet ||
            showPostActivityNotifSheet ||
            hasAnyThreadActionDialog ||
            swipedOpenThreadId != null ||
            deletingTicket != null ||
            editingTicket != null ||
            viewingTicket != null ||
            longPressedTicket != null ||
            ticketBeingReplied != null ||
            showCreateTicketDialog ||
            hasAnyReportModerationDialog ||
            showWelcomeGuide

    fun dismissTopBackOverlay(): Boolean {
        when {
            reportTarget != null -> reportTarget = null
            viewingStoryGroupIndex != null -> {
                viewingStoryGroupIndex = null
                viewingStoryInitialSlideIndex = 0
                viewingFriendsOnlyStories = false
            }
            showQuickCreateSheet -> showQuickCreateSheet = false
            showNewChatSheet -> showNewChatSheet = false
            showPostActivityNotifSheet -> closeBellSheet()
            longPressedThread != null -> longPressedThread = null
            addUserTargetThread != null -> addUserTargetThread = null
            removeUserTargetThread != null -> removeUserTargetThread = null
            confirmRemoveDmThread != null -> confirmRemoveDmThread = null
            deletingTicket != null -> deletingTicket = null
            editingTicket != null -> editingTicket = null
            viewingTicket != null -> viewingTicket = null
            longPressedTicket != null -> longPressedTicket = null
            ticketBeingReplied != null -> ticketBeingReplied = null
            showCreateTicketDialog -> {
                showCreateTicketDialog = false
                ticketTargetStaff = null
            }
            longPressedReportUser != null -> longPressedReportUser = null
            viewingReportsTarget != null -> viewingReportsTarget = null
            resolvingReportTarget != null -> resolvingReportTarget = null
            sendingAlertToReportUser != null -> sendingAlertToReportUser = null
            askingAdminForReportUser != null -> askingAdminForReportUser = null
            addingNoteToReportUser != null -> addingNoteToReportUser = null
            mutingReportUser != null -> mutingReportUser = null
            banningReportUser != null -> banningReportUser = null
            suspendingReportUser != null -> suspendingReportUser = null
            restrictingReportUser != null -> restrictingReportUser = null
            showWelcomeGuide -> showWelcomeGuide = false
            else -> return false
        }
        return true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatsHomeQuickAndStoryDialogs(
    context: Context,
    modalState: ChatsHomeModalState,
    currentUserId: String,
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    directThreadsState: UiState<List<DirectThread>>,
    friendships: List<Friendship>,
    acceptedFriends: List<Friendship>,
    otherDirectoryUsers: List<DirectoryEntry>,
    directoryByUid: Map<String, DirectoryEntry>,
    nowMillis: Long,
    isPublishingPost: Boolean,
    viewerIsAdultVerified: Boolean,
    activeStories: List<ProfilePost>,
    groupedStories: List<UserStoryGroup>,
    friendStoryGroups: List<UserStoryGroup>,
    suppressAutoWelcomeGuide: Boolean,
    onStartChatWithUser: (String, String, String, StaffTier) -> Unit,
    onCreateQuickPost: (String, String, Boolean, Boolean, () -> Unit, () -> Unit) -> Unit,
    onRequestAgeVerification: () -> Unit,
    onOpenBuyPoints: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenFriendsTab: () -> Unit,
    onOpenProfileTab: () -> Unit,
    onSendFriendRequest: (DirectoryEntry) -> Unit,
    onSendFriendRequestByHandle: (String) -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onDeclineOrRemoveFriendship: (Friendship) -> Unit,
    onCreateStory: (String, String, String, PreparedReelVideo?, () -> Unit) -> Unit,
    onReactToStory: (ProfilePost, String) -> Unit,
    onLikeStory: (ProfilePost) -> Unit,
    onObserveStoryComments: (String) -> Flow<List<PostComment>>,
    onAddStoryComment: (ProfilePost, String, () -> Unit) -> Unit,
    onEditStoryComment: ((String, PostComment, String, () -> Unit) -> Unit)?,
    onDeleteStoryComment: (String, String) -> Unit,
    onEditStory: (ProfilePost, String) -> Unit,
    onDeleteStory: (ProfilePost) -> Unit,
    onLoadStoryVideoChunks: suspend (String) -> Result<List<ReelChunk>>,
    onQuickReplyToStoryAuthor: (String, String, String, StaffTier, String, String, (Boolean, String?) -> Unit) -> Unit,
    onReplyStoryComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)?,
    onToggleStoryCommentReaction: ((String, String, String) -> Unit)?,
    onReportContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)?,
    onLoadUserRecentPosts: (suspend (String) -> List<ProfilePost>)?,
    onOpenPost: ((ProfilePost) -> Unit)?
) {
    if (modalState.showWelcomeGuide && !suppressAutoWelcomeGuide) {
        com.example.ui.components.VoxWelcomeGuideDialog(
            onDismiss = {
                modalState.showWelcomeGuide = false
                com.example.ui.components.VoxQuickStartPrefs.markWelcomeTourSeen(context, currentUserId)
            }
        )
    }

    if (modalState.showNewChatSheet) {
        Dialog(
            onDismissRequest = { modalState.showNewChatSheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val vox = VoxTheme.colors
            val popupStyle = VoxTheme.popupStyle
            Surface(
                shape = popupStyle.dialogShape,
                color = popupStyle.surfaceColor(vox),
                tonalElevation = 0.dp,
                shadowElevation = popupStyle.shadowElevation,
                border = popupStyle.borderStroke(vox),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 520.dp)
                    .testTag("new_private_chat_dialog")
            ) {
                com.example.ui.components.VoxLayoutAccentFrame {
                    NewPrivateChatSheetContent(
                        friends = acceptedFriends,
                        directoryUsers = otherDirectoryUsers,
                        directoryByUid = directoryByUid,
                        currentUserId = currentUserId,
                        currentUsername = userProfile?.handle,
                        viewerIsStaff = staffCapabilities.isStaff,
                        nowMillis = nowMillis,
                        onClose = { modalState.showNewChatSheet = false },
                        onSelectUser = { uid, name, color, tier ->
                            modalState.showNewChatSheet = false
                            onStartChatWithUser(uid, name, color, tier)
                        }
                    )
                }
            }
        }
    }

    if (modalState.showAddFriendsDialog) {
        Dialog(
            onDismissRequest = { modalState.showAddFriendsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val vox = VoxTheme.colors
            val popupStyle = VoxTheme.popupStyle
            Surface(
                shape = popupStyle.dialogShape,
                color = popupStyle.surfaceColor(vox),
                tonalElevation = 0.dp,
                shadowElevation = popupStyle.shadowElevation,
                border = popupStyle.borderStroke(vox),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 540.dp)
                    .heightIn(max = 640.dp)
                    .testTag("chats_add_friends_dialog")
            ) {
                com.example.ui.components.VoxLayoutAccentFrame {
                    AddFriendsQuickWindowContent(
                        friendships = friendships,
                        directoryUsers = otherDirectoryUsers,
                        currentUserId = currentUserId,
                        viewerIsStaff = staffCapabilities.isStaff,
                        nowMillis = nowMillis,
                        onClose = { modalState.showAddFriendsDialog = false },
                        onOpenFullFriends = {
                            modalState.showAddFriendsDialog = false
                            onOpenFriendsTab()
                        },
                        onSendFriendRequest = onSendFriendRequest,
                        onSendFriendRequestByHandle = onSendFriendRequestByHandle,
                        onAcceptFriendRequest = onAcceptFriendRequest,
                        onDeclineOrRemoveFriendship = onDeclineOrRemoveFriendship,
                        onStartChat = { uid, name, color, tier ->
                            modalState.showAddFriendsDialog = false
                            onStartChatWithUser(uid, name, color, tier)
                        },
                        onOpenUserProfile = { uid ->
                            modalState.showAddFriendsDialog = false
                            onOpenUserProfile(uid)
                        }
                    )
                }
            }
        }
    }

    if (modalState.showQuickCreateSheet) {
        val quickCreateSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val vox = VoxTheme.colors
        val popupStyle = VoxTheme.popupStyle
        ModalBottomSheet(
            onDismissRequest = { modalState.showQuickCreateSheet = false },
            sheetState = quickCreateSheetState,
            shape = popupStyle.sheetShape,
            containerColor = popupStyle.surfaceColor(vox),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            QuickCreatePostSheet(
                isPublishingPost = isPublishingPost,
                viewerIsAdultVerified = viewerIsAdultVerified,
                onRequestAgeVerification = onRequestAgeVerification,
                onCreatePost = onCreateQuickPost,
                onInsufficientPointsForBoost = onOpenBuyPoints,
                onDismiss = { modalState.showQuickCreateSheet = false },
                initialMode = modalState.quickCreateInitialMode,
                userProfile = userProfile,
                staffTier = staffCapabilities.tier,
                onCreateStory = onCreateStory
            )
        }
    }

    modalState.viewingStoryGroupIndex?.let { initialIdx ->
        val viewerGroups = if (modalState.viewingFriendsOnlyStories) friendStoryGroups else groupedStories
        if (viewerGroups.isNotEmpty()) {
            FullScreenStoryViewerDialog(
                storyGroups = viewerGroups,
                initialGroupIndex = initialIdx.coerceIn(0, viewerGroups.lastIndex),
                initialStoryIndex = modalState.viewingStoryInitialSlideIndex,
                sourceScreen = "chats",
                currentUserId = currentUserId,
                isAdmin = staffCapabilities.isAdmin,
                onReactToStory = onReactToStory,
                onDeleteStory = onDeleteStory,
                onMessageAuthor = { authorId, authorName, authorColor, authorTier ->
                    onStartChatWithUser(authorId, authorName, authorColor, authorTier)
                },
                onOpenAuthorProfile = onOpenUserProfile,
                onDismiss = {
                    modalState.viewingStoryGroupIndex = null
                    modalState.viewingStoryInitialSlideIndex = 0
                    modalState.viewingFriendsOnlyStories = false
                },
                onLoadStoryVideoChunks = onLoadStoryVideoChunks,
                onEditStory = onEditStory,
                onLikeStory = onLikeStory,
                onObserveStoryComments = onObserveStoryComments,
                onAddStoryComment = onAddStoryComment,
                onReplyStoryComment = onReplyStoryComment,
                onToggleStoryCommentReaction = onToggleStoryCommentReaction,
                onEditStoryComment = onEditStoryComment,
                onDeleteStoryComment = onDeleteStoryComment,
                onQuickReplyToStory = onQuickReplyToStoryAuthor,
                onReportContent = onReportContent
            )
        } else {
            modalState.viewingStoryGroupIndex = null
            modalState.viewingStoryInitialSlideIndex = 0
            modalState.viewingFriendsOnlyStories = false
        }
    }

    modalState.reportTarget?.let { target ->
        ReportContentDialog(
            contentTypeLabel = target.contentTypeLabel,
            targetAuthorName = target.targetAuthorName,
            contentPreview = target.contentPreview,
            onDismiss = { modalState.reportTarget = null },
            onSubmit = { category, details ->
                onReportContent?.invoke(
                    target.post,
                    target.contentTypeLabel,
                    category,
                    details,
                    target.comment
                ) {
                    modalState.reportTarget = null
                }
            }
        )
    }

    modalState.profilePeekUserId?.let { peekUid ->
        val isPeekingSelf = peekUid == currentUserId
        val rawPeekEntry = directoryByUid[peekUid]
        val peekEntry = if (isPeekingSelf && userProfile != null) {
            (rawPeekEntry ?: DirectoryEntry(userId = peekUid)).copy(
                userId = peekUid,
                displayName = userProfile.displayName.ifBlank { rawPeekEntry?.displayName.orEmpty() },
                customDisplayName = userProfile.customDisplayName,
                handle = userProfile.handle.ifBlank { rawPeekEntry?.handle.orEmpty() },
                bio = userProfile.bio,
                avatarColorHex = userProfile.avatarColorHex.ifBlank { rawPeekEntry?.avatarColorHex ?: "#0088FF" },
                photoBase64 = userProfile.photoBase64.ifBlank { rawPeekEntry?.photoBase64.orEmpty() },
                staffTier = staffCapabilities.tier.name,
                proMember = userProfile.proMember,
                proExpiresAtMillis = userProfile.proExpiresAtMillis,
                proLifetime = userProfile.proLifetime,
                proTier = userProfile.proTier,
                profileBoostedUntilMillis = userProfile.profileBoostedUntilMillis,
                tempVipBadgeUntilMillis = userProfile.tempVipBadgeUntilMillis,
                online = true,
                appearanceStatus = userProfile.appearanceStatus,
                lastActiveAt = rawPeekEntry?.lastActiveAt ?: com.google.firebase.Timestamp.now()
            )
        } else {
            rawPeekEntry
        }
        val peekFriendship = friendships.firstOrNull { it.otherUserId(currentUserId) == peekUid }
        val peekThreads = (directThreadsState as? UiState.Success)?.data.orEmpty()
        val peekThread = peekThreads.firstOrNull { !it.isGroup && it.otherUserId(currentUserId) == peekUid }
        val fallbackName = peekEntry?.effectiveDisplayName()?.ifBlank { null }
            ?: (if (isPeekingSelf) userProfile?.effectiveDisplayName()?.ifBlank { null } else null)
            ?: peekFriendship?.otherName(currentUserId)?.ifBlank { null }
            ?: peekThread?.otherName(currentUserId)?.ifBlank { null }
            ?: "Member"
        val fallbackColor = peekEntry?.avatarColorHex?.ifBlank { null }
            ?: (if (isPeekingSelf) userProfile?.avatarColorHex?.ifBlank { null } else null)
            ?: peekFriendship?.otherColorHex(currentUserId)?.ifBlank { null }
            ?: peekThread?.otherColorHex(currentUserId)?.ifBlank { null }
            ?: "#0088FF"
        val fallbackTier = peekEntry?.tierEnum()
            ?: (if (isPeekingSelf) staffCapabilities.tier else null)
            ?: peekFriendship?.otherTier(currentUserId)
            ?: peekThread?.otherTier(currentUserId)
            ?: StaffTier.USER
        ProfilePeekBottomSheet(
            targetUserId = peekUid,
            directoryEntry = peekEntry,
            fallbackDisplayName = fallbackName,
            fallbackColorHex = fallbackColor,
            fallbackPhotoBase64 = peekEntry?.photoBase64.orEmpty(),
            fallbackTier = fallbackTier,
            currentUserId = currentUserId,
            isViewerStaff = staffCapabilities.isStaff,
            friendship = peekFriendship,
            activeStories = activeStories,
            onLoadRecentPosts = onLoadUserRecentPosts,
            onOpenPost = onOpenPost,
            showMessageButton = !isPeekingSelf,
            onWatchStory = { group ->
                modalState.profilePeekUserId = null
                val groupIdx = groupedStories.indexOfFirst { it.authorId == group.authorId }
                if (groupIdx >= 0) {
                    modalState.viewingFriendsOnlyStories = false
                    modalState.viewingStoryInitialSlideIndex = 0
                    modalState.viewingStoryGroupIndex = groupIdx
                } else if (isPeekingSelf) {
                    onOpenProfileTab()
                } else {
                    onOpenUserProfile(peekUid)
                }
            },
            onAddFriend = { entry -> onSendFriendRequest(entry) },
            onAcceptFriendRequest = { f -> onAcceptFriendRequest(f) },
            onMessageUser = {
                onStartChatWithUser(peekUid, fallbackName, fallbackColor, fallbackTier)
            },
            onOpenFullProfile = {
                if (isPeekingSelf) {
                    onOpenProfileTab()
                } else {
                    onOpenUserProfile(peekUid)
                }
            },
            onDismiss = { modalState.profilePeekUserId = null }
        )
    }
}

@Composable
internal fun ChatsHomeThreadActionDialogs(
    context: Context,
    modalState: ChatsHomeModalState,
    currentUserId: String,
    userProfile: UserProfile?,
    staffCapabilities: StaffCapabilities,
    allThreads: List<DirectThread>,
    otherDirectoryUsers: List<DirectoryEntry>,
    directoryByUid: Map<String, DirectoryEntry>,
    effectiveLivePttThreadId: String?,
    activeVoiceCallThreadId: String?,
    isVoiceCallActive: Boolean,
    isAnyPttOrVoiceCallLive: Boolean,
    volumeDownVoiceNoteTargetThreadId: String?,
    isVolVoiceNoteBannerHidden: Boolean,
    alwaysPttThreadIds: Set<String>,
    onStartVoiceCallForThread: (DirectThread) -> Unit,
    onRequestMicForVoiceCall: (DirectThread) -> Unit,
    onSelectVolumeDownVoiceNote: (DirectThread) -> Unit,
    onRequestMicForVolumeVoiceNote: (DirectThread) -> Unit,
    onConnectPttForThread: (DirectThread) -> Unit,
    onRequestMicForPtt: (DirectThread) -> Unit,
    onDisconnectPttForThread: (DirectThread) -> Unit,
    onAddUserToThread: (DirectThread, DirectoryEntry) -> Unit,
    onRemoveUserFromThread: (DirectThread, String, String) -> Unit,
    onRemoveDirectThread: (DirectThread) -> Unit
) {
    modalState.longPressedThread?.let { selectedThread ->
        val freshThread = allThreads.firstOrNull { it.id == selectedThread.id } ?: selectedThread
        val isSelectedForVolVoiceNote = !isAnyPttOrVoiceCallLive && volumeDownVoiceNoteTargetThreadId == freshThread.id
        val groupSelfDisabledIds by LivePttSessionManager.groupAlwaysPttSelfDisabledThreadIds.collectAsStateWithLifecycle()
        val isAlwaysPttOn = if (freshThread.isGroupConversation()) {
            freshThread.groupAlwaysPttEnabled &&
                !freshThread.isMemberSelfDisabledGroupAlwaysPtt(currentUserId) &&
                freshThread.id !in groupSelfDisabledIds
        } else {
            freshThread.id in alwaysPttThreadIds
        }
        val validThreadIdSet = allThreads.map { it.id }.toSet()
        val alwaysPttMaxLimit = userProfile?.maxAlwaysPttDms(staffCapabilities.tier) ?: com.example.data.ProTier.FREE.maxAlwaysPttDms
        val alwaysPttTierLabel = userProfile?.effectiveProTier(staffCapabilities.tier)?.label ?: com.example.data.ProTier.FREE.label
        val alwaysPttActiveCount = alwaysPttThreadIds.count { it in validThreadIdSet }
        DirectThreadLongPressDialog(
            thread = freshThread,
            currentUserId = currentUserId,
            isAppAdmin = staffCapabilities.isAdmin,
            myStaffTier = staffCapabilities.tier,
            activePttThreadId = effectiveLivePttThreadId,
            directoryByUid = directoryByUid,
            isVoiceCallActiveOnThread = isVoiceCallActive && activeVoiceCallThreadId == freshThread.id,
            isAnyPttOrVoiceCallLive = isAnyPttOrVoiceCallLive,
            isSelectedForVolumeDownVoiceNote = isSelectedForVolVoiceNote,
            isVolVoiceNoteBannerHidden = isVolVoiceNoteBannerHidden,
            isAlwaysPttSelected = isAlwaysPttOn,
            alwaysPttCount = alwaysPttActiveCount,
            alwaysPttMaxLimit = alwaysPttMaxLimit,
            onToggleAlwaysPtt = {
                modalState.longPressedThread = null
                if (freshThread.isGroupConversation()) {
                    val currentlySelfDisabled = freshThread.isMemberSelfDisabledGroupAlwaysPtt(currentUserId) ||
                        freshThread.id in groupSelfDisabledIds
                    val nextDisabled = !currentlySelfDisabled
                    LivePttSessionManager.toggleGroupMemberAlwaysPttDisabled(
                        context = context,
                        thread = freshThread,
                        userId = currentUserId,
                        disabled = nextDisabled
                    )
                    android.widget.Toast.makeText(
                        context,
                        when {
                            nextDisabled -> "Your Always PTT is OFF for this group"
                            freshThread.groupAlwaysPttEnabled -> "Your Always PTT is ON for this group"
                            else -> "Personal opt-out cleared (group owner Always PTT is currently OFF)"
                        },
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val nextAlways = !isAlwaysPttOn
                    val toggleResult = LivePttSessionManager.setThreadAlwaysPtt(
                        context = context,
                        threadId = freshThread.id,
                        enabled = nextAlways,
                        userId = currentUserId,
                        maxAllowed = alwaysPttMaxLimit,
                        tierLabel = alwaysPttTierLabel,
                        validThreadIds = validThreadIdSet
                    )
                    android.widget.Toast.makeText(
                        context,
                        if (toggleResult.success) {
                            if (toggleResult.enabled) {
                                "Always PTT ON (${toggleResult.activeCount}/${toggleResult.maxAllowed}) — auto-connects when anyone hits PTT Live"
                            } else {
                                "Always PTT OFF"
                            }
                        } else {
                            toggleResult.errorMessage ?: "Always PTT limit reached"
                        },
                        if (toggleResult.success) android.widget.Toast.LENGTH_SHORT else android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            },
            onStartVoiceCall = {
                modalState.longPressedThread = null
                LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                val hasMic = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    onStartVoiceCallForThread(freshThread)
                } else {
                    onRequestMicForVoiceCall(freshThread)
                }
            },
            onToggleVolumeDownVoiceNoteTarget = {
                modalState.longPressedThread = null
                if (isSelectedForVolVoiceNote) {
                    LivePttSessionManager.clearVolumeDownVoiceNoteTarget(ifMatchesThreadId = freshThread.id)
                    android.widget.Toast.makeText(
                        context,
                        "Vol Down Voice Notes target cleared",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else if (!LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()) {
                    val hasMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                        onSelectVolumeDownVoiceNote(freshThread)
                    } else {
                        onRequestMicForVolumeVoiceNote(freshThread)
                    }
                }
            },
            onToggleVolVoiceNoteBannerHidden = {
                modalState.longPressedThread = null
                val nextHidden = !isVolVoiceNoteBannerHidden
                LivePttSessionManager.setVolVoiceNoteBannerHidden(context, nextHidden)
                android.widget.Toast.makeText(
                    context,
                    if (nextHidden) {
                        "Vol- Voice Notes banner hidden — Vol Down still sends voice notes to this DM"
                    } else {
                        "Vol- Voice Notes banner shown"
                    },
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { modalState.longPressedThread = null },
            onAddUserToGroup = {
                modalState.longPressedThread = null
                modalState.addUserTargetThread = freshThread
            },
            onRemoveUser = {
                modalState.longPressedThread = null
                modalState.removeUserTargetThread = freshThread
            },
            onRemoveDm = {
                modalState.longPressedThread = null
                modalState.confirmRemoveDmThread = freshThread
            },
            onConnectPtt = {
                modalState.longPressedThread = null
                LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                val hasMic = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    onConnectPttForThread(freshThread)
                } else {
                    onRequestMicForPtt(freshThread)
                }
            },
            onDisconnectPtt = {
                modalState.longPressedThread = null
                onDisconnectPttForThread(freshThread)
            }
        )
    }

    modalState.addUserTargetThread?.let { targetThread ->
        val freshThread = allThreads.firstOrNull { it.id == targetThread.id } ?: targetThread
        AddUserToDirectThreadDialog(
            thread = freshThread,
            currentUserId = currentUserId,
            directoryUsers = otherDirectoryUsers,
            onDismiss = { modalState.addUserTargetThread = null },
            onSelectUser = { candidate ->
                modalState.addUserTargetThread = null
                onAddUserToThread(freshThread, candidate)
            }
        )
    }

    modalState.removeUserTargetThread?.let { targetThread ->
        val freshThread = allThreads.firstOrNull { it.id == targetThread.id } ?: targetThread
        RemoveUserFromDirectThreadDialog(
            thread = freshThread,
            currentUserId = currentUserId,
            directoryByUid = directoryByUid,
            myStaffTier = staffCapabilities.tier,
            onDismiss = { modalState.removeUserTargetThread = null },
            onConfirmRemoveUser = { uid, name ->
                modalState.removeUserTargetThread = null
                onRemoveUserFromThread(freshThread, uid, name)
            }
        )
    }

    modalState.confirmRemoveDmThread?.let { targetThread ->
        val freshThread = allThreads.firstOrNull { it.id == targetThread.id } ?: targetThread
        ConfirmRemoveDirectThreadDialog(
            thread = freshThread,
            currentUserId = currentUserId,
            isAppAdmin = staffCapabilities.isAdmin,
            onDismiss = { modalState.confirmRemoveDmThread = null },
            onConfirm = {
                modalState.confirmRemoveDmThread = null
                LivePttSessionManager.clearVolumeDownVoiceNoteTarget(ifMatchesThreadId = freshThread.id)
                onRemoveDirectThread(freshThread)
            }
        )
    }
}

@Composable
internal fun ChatsHomeReportModerationDialogs(
    modalState: ChatsHomeModalState,
    staffCapabilities: StaffCapabilities,
    openSafetyReports: List<SafetyReport>,
    onStartChatWithUser: (String, String, String, StaffTier) -> Unit,
    onObserveUserFileNotes: (String) -> Flow<List<UserFileNote>>,
    onDeleteUserFileNote: (String, String, String) -> Unit,
    onSendDirectAlert: (String, String, String, String, AlertSeverity) -> Unit,
    onAskForAdminForReport: (String, String, Int, String, String) -> Unit,
    onAddStaffNote: (String, String, String, String) -> Unit,
    onCloseReportsForUser: (List<String>, ReportStatus, String) -> Unit,
    onMuteUserFromReport: (String, String, Long, String, List<String>) -> Unit,
    onBanOrRequestBanFromReport: (String, String, String, List<String>) -> Unit,
    onSuspendUserFromReport: (String, String, Long, String, List<String>) -> Unit,
    onLoadUserProfileForRestrictions: suspend (String) -> UserProfile?,
    onRestrictPrivilegesFromReport: (String, String, List<String>?, Map<String, Long>, String, List<String>) -> Unit
) {
    LaunchedEffect(modalState.restrictingReportUser?.targetUserId) {
        val target = modalState.restrictingReportUser
        if (target == null) {
            modalState.loadedRestrictProfile = null
            modalState.loadingRestrictProfile = false
        } else {
            modalState.loadingRestrictProfile = true
            modalState.loadedRestrictProfile = onLoadUserProfileForRestrictions(target.targetUserId)
            modalState.loadingRestrictProfile = false
        }
    }

    modalState.longPressedReportUser?.let { item ->
        val freshReports = openSafetyReports.filter { it.targetUserId == item.targetUserId }
        val freshItem = item.copy(reports = freshReports.ifEmpty { item.reports })
        OpenReportUserLongPressMenuDialog(
            item = freshItem,
            isAdmin = staffCapabilities.isAdmin,
            onOpenReport = {
                modalState.longPressedReportUser = null
                modalState.viewingReportsTarget = freshItem
            },
            onResolve = {
                modalState.longPressedReportUser = null
                modalState.resolvingReportTarget = freshItem
            },
            onSendMessage = {
                modalState.longPressedReportUser = null
                modalState.sendingAlertToReportUser = freshItem
            },
            onOpenDm = {
                modalState.longPressedReportUser = null
                onStartChatWithUser(freshItem.targetUserId, freshItem.displayName, freshItem.avatarColorHex, freshItem.staffTier)
            },
            onAskForAdmin = {
                modalState.longPressedReportUser = null
                modalState.askingAdminForReportUser = freshItem
            },
            onAddNote = {
                modalState.longPressedReportUser = null
                modalState.addingNoteToReportUser = freshItem
            },
            onCloseReportAsResolved = {
                modalState.longPressedReportUser = null
                onCloseReportsForUser(
                    freshItem.reports.map { it.id },
                    ReportStatus.RESOLVED,
                    "Closed and marked resolved from Open Reports list"
                )
            },
            onDismiss = { modalState.longPressedReportUser = null }
        )
    }

    modalState.viewingReportsTarget?.let { item ->
        val freshReports = openSafetyReports.filter { it.targetUserId == item.targetUserId }
        val freshItem = item.copy(reports = freshReports.ifEmpty { item.reports })
        StaffUserReportsDialog(
            targetName = freshItem.displayName,
            reports = freshItem.reports,
            onOpenActions = { modalState.longPressedReportUser = freshItem },
            onResolve = { modalState.resolvingReportTarget = freshItem },
            onDismiss = { modalState.viewingReportsTarget = null }
        )
    }

    modalState.resolvingReportTarget?.let { item ->
        val freshReports = openSafetyReports.filter { it.targetUserId == item.targetUserId }
        val freshItem = item.copy(reports = freshReports.ifEmpty { item.reports })
        ResolveReportActionMenuDialog(
            item = freshItem,
            isAdmin = staffCapabilities.isAdmin,
            onMute = {
                modalState.resolvingReportTarget = null
                modalState.mutingReportUser = freshItem
            },
            onBanOrRequestBan = {
                modalState.resolvingReportTarget = null
                modalState.banningReportUser = freshItem
            },
            onSuspend = {
                modalState.resolvingReportTarget = null
                modalState.suspendingReportUser = freshItem
            },
            onRestrictPrivileges = {
                modalState.resolvingReportTarget = null
                modalState.restrictingReportUser = freshItem
            },
            onCloseReportNoAction = {
                modalState.resolvingReportTarget = null
                onCloseReportsForUser(
                    freshItem.reports.map { it.id },
                    ReportStatus.DISMISSED,
                    "Closed by staff (no action taken)"
                )
            },
            onDismiss = { modalState.resolvingReportTarget = null }
        )
    }

    if (staffCapabilities.isAdmin) {
        modalState.sendingAlertToReportUser?.let { item ->
            SendOrEditAlertDialog(
                existingAlert = null,
                targetName = item.displayName,
                onSave = { title, message, severity, _ ->
                    onSendDirectAlert(item.targetUserId, item.displayName, title, message, severity)
                    modalState.sendingAlertToReportUser = null
                },
                onDismiss = { modalState.sendingAlertToReportUser = null }
            )
        }
    }

    modalState.askingAdminForReportUser?.let { item ->
        AskForAdminDialog(
            targetName = item.displayName,
            openReportCount = item.openCount,
            onConfirm = { reason ->
                onAskForAdminForReport(
                    item.targetUserId,
                    item.displayName,
                    item.openCount,
                    item.reports.firstOrNull()?.id.orEmpty(),
                    reason
                )
                modalState.askingAdminForReportUser = null
            },
            onDismiss = { modalState.askingAdminForReportUser = null }
        )
    }

    modalState.addingNoteToReportUser?.let { item ->
        val notesFlow = remember(item.targetUserId) { onObserveUserFileNotes(item.targetUserId) }
        AddStaffNoteDialog(
            targetName = item.displayName,
            existingNotesFlow = notesFlow,
            isAdmin = staffCapabilities.isAdmin,
            onDeleteNote = if (staffCapabilities.isAdmin) {
                { note ->
                    onDeleteUserFileNote(item.targetUserId, item.displayName, note.id)
                }
            } else null,
            onSaveNote = { noteText ->
                onAddStaffNote(
                    item.targetUserId,
                    item.displayName,
                    noteText,
                    item.reports.firstOrNull()?.id.orEmpty()
                )
                modalState.addingNoteToReportUser = null
            },
            onDismiss = { modalState.addingNoteToReportUser = null }
        )
    }

    modalState.mutingReportUser?.let { item ->
        StaffMuteDurationDialog(
            targetName = item.displayName,
            onConfirmMute = { minutes, reason ->
                onMuteUserFromReport(
                    item.targetUserId,
                    item.displayName,
                    minutes,
                    reason,
                    item.reports.map { it.id }
                )
                modalState.mutingReportUser = null
            },
            onDismiss = { modalState.mutingReportUser = null }
        )
    }

    modalState.banningReportUser?.let { item ->
        RequestBanOrAdminBanDialog(
            targetName = item.displayName,
            isAdmin = staffCapabilities.isAdmin,
            onConfirm = { reason ->
                onBanOrRequestBanFromReport(
                    item.targetUserId,
                    item.displayName,
                    reason,
                    item.reports.map { it.id }
                )
                modalState.banningReportUser = null
            },
            onDismiss = { modalState.banningReportUser = null }
        )
    }

    modalState.suspendingReportUser?.let { item ->
        SuspendUserDialog(
            targetName = item.displayName,
            onSuspend = { minutes, reason ->
                onSuspendUserFromReport(
                    item.targetUserId,
                    item.displayName,
                    minutes,
                    reason,
                    item.reports.map { it.id }
                )
                modalState.suspendingReportUser = null
            },
            onDismiss = { modalState.suspendingReportUser = null }
        )
    }

    modalState.restrictingReportUser?.let { item ->
        FeatureRestrictionsDialog(
            targetName = item.displayName,
            targetProfile = modalState.loadedRestrictProfile,
            isLoadingProfile = modalState.loadingRestrictProfile,
            isAdmin = staffCapabilities.isAdmin,
            onSave = { disabledFeatures, featureSuspensions, reason ->
                onRestrictPrivilegesFromReport(
                    item.targetUserId,
                    item.displayName,
                    disabledFeatures,
                    featureSuspensions,
                    reason,
                    item.reports.map { it.id }
                )
                modalState.restrictingReportUser = null
            },
            onDismiss = { modalState.restrictingReportUser = null }
        )
    }
}

@Composable
internal fun ChatsHomeBellAndSupportDialogs(
    modalState: ChatsHomeModalState,
    currentUserId: String,
    staffCapabilities: StaffCapabilities,
    directoryByUid: Map<String, DirectoryEntry>,
    recentPostActivities: List<PostActivityNotificationEvent>,
    isSyncingBellNotifications: Boolean = false,
    followingUserIds: Set<String>,
    onOpenPostActivityNotification: (PostActivityNotificationEvent) -> Unit,
    onFollowBackUser: (String, String) -> Unit,
    onStartChatWithUser: (String, String, String, StaffTier) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onCreateSupportTicket: (SupportTicketCategory, String, String, String, String, () -> Unit) -> Unit,
    onRespondToSupportTicket: (String, SupportTicketStatus, String, ByteArray?, (Boolean) -> Unit) -> Unit,
    onEditSupportTicket: (String, SupportTicketCategory, String, String, () -> Unit) -> Unit,
    onDeleteSupportTicket: (SupportTicket, () -> Unit) -> Unit
) {
    if (modalState.showPostActivityNotifSheet) {
        val dialogContext = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        var localFollowedBackIds by remember(modalState.showPostActivityNotifSheet) {
            mutableStateOf<Set<String>>(emptySet())
        }
        var pagedItems by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf<List<BellNotificationFeedItem>>(emptyList())
        }
        var lastVisibleDoc by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf<DocumentSnapshot?>(null)
        }
        var hasMore by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf(false)
        }
        var isInitialLoading by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf(true)
        }
        var isLoadingMore by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf(false)
        }
        var loadErrorMessage by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf<String?>(null)
        }
        var loadMoreErrorMessage by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf<String?>(null)
        }
        var retryAttempt by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableIntStateOf(0)
        }
        var newlyViewedUnseenIds by remember(currentUserId, modalState.showPostActivityNotifSheet) {
            mutableStateOf<Set<String>>(emptySet())
        }
        val listState = rememberLazyListState()

        suspend fun markUnseenBatchSeen(batchItems: List<BellNotificationFeedItem>) {
            val unseenIds = batchItems
                .filter { item: BellNotificationFeedItem -> !item.seen && item.event.id.isNotBlank() }
                .map { item: BellNotificationFeedItem -> item.event.id }
                .toSet()
            if (unseenIds.isNotEmpty()) {
                val updatedHighlightIds = newlyViewedUnseenIds + unseenIds
                newlyViewedUnseenIds = updatedHighlightIds
                modalState.bellSheetNewlyOpenedIds = updatedHighlightIds
                DirectMessageNotificationHelper.markBellNotificationsSeen(
                    context = dialogContext,
                    userId = currentUserId,
                    ids = unseenIds
                )
                BellNotificationFirestoreStore.markNotificationsSeen(
                    context = dialogContext,
                    userId = currentUserId,
                    notificationIds = unseenIds
                )
            }
        }

        suspend fun loadNextNotificationsPage() {
            val cursor = lastVisibleDoc ?: return
            if (isLoadingMore || !hasMore || isInitialLoading) return
            isLoadingMore = true
            loadMoreErrorMessage = null
            var newlyLoadedItems: List<BellNotificationFeedItem> = emptyList()
            try {
                val nextResult = BellNotificationFirestoreStore.fetchNextPage(
                    context = dialogContext,
                    userId = currentUserId,
                    lastVisibleDoc = cursor,
                    pageSize = BELL_FIRESTORE_PAGE_SIZE
                )
                nextResult.fold(
                    onSuccess = { nextPage ->
                        pagedItems = mergePaginatedBellFeedItems(
                            existing = pagedItems,
                            incoming = nextPage.items
                        )
                        lastVisibleDoc = nextPage.lastVisibleDoc
                        hasMore = nextPage.hasMore
                        newlyLoadedItems = nextPage.items
                    },
                    onFailure = { err: Throwable ->
                        loadMoreErrorMessage = err.localizedMessage
                            ?.takeIf { msg: String -> msg.isNotBlank() }
                            ?: "Couldn't load older notifications. Tap to retry."
                    }
                )
            } finally {
                isLoadingMore = false
            }
            if (newlyLoadedItems.isNotEmpty()) {
                coroutineScope.launch {
                    markUnseenBatchSeen(newlyLoadedItems)
                }
            }
        }

        LaunchedEffect(modalState.showPostActivityNotifSheet, currentUserId, retryAttempt) {
            isInitialLoading = true
            loadErrorMessage = null
            loadMoreErrorMessage = null
            var initialLoadedItems: List<BellNotificationFeedItem> = emptyList()
            try {
                val directoryNames = directoryByUid.mapValues { entry: Map.Entry<String, DirectoryEntry> ->
                    entry.value.effectiveDisplayName()
                }
                var initialResult = BellNotificationFirestoreStore.fetchInitialPage(
                    context = dialogContext,
                    userId = currentUserId,
                    pageSize = BELL_FIRESTORE_PAGE_SIZE
                )
                // If users/{uid}/notifications has no synced docs yet, run backfill once and re-query
                val firstSuccess = initialResult.getOrNull()
                if (firstSuccess != null && firstSuccess.items.isEmpty()) {
                    BellNotificationSync.syncForUserNow(
                        context = dialogContext,
                        userId = currentUserId,
                        directoryNamesByUid = directoryNames,
                        forceRefresh = true
                    )
                    initialResult = BellNotificationFirestoreStore.fetchInitialPage(
                        context = dialogContext,
                        userId = currentUserId,
                        pageSize = BELL_FIRESTORE_PAGE_SIZE
                    )
                } else if (firstSuccess != null) {
                    BellNotificationSync.syncForUserAsync(
                        context = dialogContext,
                        userId = currentUserId,
                        directoryNamesByUid = directoryNames,
                        forceRefresh = true
                    )
                }

                initialResult.fold(
                    onSuccess = { page ->
                        pagedItems = page.items
                        lastVisibleDoc = page.lastVisibleDoc
                        hasMore = page.hasMore
                        initialLoadedItems = page.items
                    },
                    onFailure = { err: Throwable ->
                        loadErrorMessage = err.localizedMessage
                            ?.takeIf { msg: String -> msg.isNotBlank() }
                            ?: "Couldn't load notifications right now."
                        // Graceful fallback to locally cached history so a query failure never silently shows empty
                        if (recentPostActivities.isNotEmpty()) {
                            val seenLocal = DirectMessageNotificationHelper.seenBellNotificationIds.value
                            pagedItems = recentPostActivities
                                .take(BELL_FIRESTORE_PAGE_SIZE)
                                .map { event: PostActivityNotificationEvent ->
                                    BellNotificationFeedItem(
                                        event = event,
                                        seen = event.id in seenLocal
                                    )
                                }
                            hasMore = false
                            lastVisibleDoc = null
                        }
                    }
                )
            } finally {
                isInitialLoading = false
            }
            if (initialLoadedItems.isNotEmpty()) {
                coroutineScope.launch {
                    markUnseenBatchSeen(initialLoadedItems)
                }
            }
        }

        LaunchedEffect(listState, currentUserId, modalState.showPostActivityNotifSheet) {
            snapshotFlow {
                val layoutInfo = listState.layoutInfo
                val totalItemsCount = layoutInfo.totalItemsCount
                val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                val ready = shouldTriggerBellLoadMore(
                    lastVisibleIndex = lastVisibleIndex,
                    totalItemsCount = totalItemsCount,
                    isLoadingMore = isLoadingMore,
                    hasMore = hasMore
                ) && !isInitialLoading && loadMoreErrorMessage == null && lastVisibleDoc != null
                if (ready) lastVisibleDoc?.id else null
            }
                .distinctUntilChanged()
                .collect { cursorDocId ->
                    if (cursorDocId != null) {
                        loadNextNotificationsPage()
                    }
                }
        }

        Dialog(
            onDismissRequest = { modalState.closeBellSheet() },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val vox = VoxTheme.colors
            val popupStyle = VoxTheme.popupStyle
            Surface(
                shape = popupStyle.dialogShape,
                color = popupStyle.surfaceColor(vox),
                tonalElevation = 0.dp,
                shadowElevation = popupStyle.shadowElevation,
                border = popupStyle.borderStroke(vox),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 420.dp)
                    .testTag("chats_notifications_window")
            ) {
                com.example.ui.components.VoxLayoutAccentFrame {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Notifications",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (newlyViewedUnseenIds.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "${newlyViewedUnseenIds.size} New",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                            )
                                        }
                                    }
                                    if (pagedItems.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = if (hasMore) "${pagedItems.size}+" else "${pagedItems.size} All",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                            )
                                        }
                                    }
                                    if ((isSyncingBellNotifications || isInitialLoading) && pagedItems.isNotEmpty()) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.6.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(
                                    text = "All notifications stay saved here · Only new ones alert you",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { modalState.closeBellSheet() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chats_notifications_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close notifications",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                        if (loadErrorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chats_post_activity_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = loadErrorMessage.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { retryAttempt += 1 },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("chats_post_activity_retry_button")
                                    ) {
                                        Text(
                                            text = "Retry",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        if (pagedItems.isEmpty() && (isInitialLoading || isSyncingBellNotifications)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp)
                                    .testTag("chats_post_activity_loading"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Loading your notifications...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (pagedItems.isEmpty() && loadErrorMessage == null) {
                            Text(
                                text = "No notifications yet. Likes, comments, stories, followers, invites & alerts will always stay saved here so you can scroll through them anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else if (pagedItems.isNotEmpty()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp, max = 560.dp)
                                    .testTag("chats_post_activity_list"),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                contentPadding = PaddingValues(bottom = 6.dp)
                            ) {
                                items(
                                    count = pagedItems.size,
                                    key = { idx: Int ->
                                        val id = pagedItems[idx].event.id.ifBlank { "item_$idx" }
                                        "bell_$id"
                                    }
                                ) { idx: Int ->
                                    val feedItem = pagedItems[idx]
                                    val item = feedItem.event
                                    val isNew = !feedItem.seen || item.id in newlyViewedUnseenIds
                                    val isFollowerNotif = (item.isFollower || item.id.startsWith("new_follower_")) &&
                                        item.actorId.isNotBlank() &&
                                        item.actorId != currentUserId
                                    val alreadyFollowingBack = isFollowerNotif &&
                                        (item.actorId in followingUserIds || item.actorId in localFollowedBackIds)

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isNew) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            width = if (isNew) 1.2.dp else 1.dp,
                                            color = if (isNew) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                modalState.closeBellSheet()
                                                onOpenPostActivityNotification(item)
                                            }
                                            .testTag("chats_bell_item_${item.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isNew) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = item.badgeEmoji.ifBlank { "🔔" },
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    val cleanTitle = remember(item.title) {
                                                        stripVoxPostStyleTag(item.title).ifBlank { "Notification" }
                                                    }
                                                    Text(
                                                        text = cleanTitle,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = if (isNew) FontWeight.ExtraBold else FontWeight.SemiBold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (isNew) {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = MaterialTheme.colorScheme.primary
                                                        ) {
                                                            Text(
                                                                text = "NEW",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    fontSize = 8.5.sp
                                                                ),
                                                                color = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "Read",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.Medium,
                                                                fontSize = 9.sp
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                                        )
                                                    }
                                                }
                                                val cleanBody = remember(item.body) {
                                                    stripVoxPostStyleTag(item.body)
                                                }
                                                if (cleanBody.isNotBlank() && !isFollowerNotif) {
                                                    Text(
                                                        text = cleanBody,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (item.timestampMillis > 0L) {
                                                        Text(
                                                            text = formatTimestampShort(
                                                                com.google.firebase.Timestamp(java.util.Date(item.timestampMillis))
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                                        )
                                                    } else {
                                                        Spacer(modifier = Modifier.width(1.dp))
                                                    }
                                                    if (isFollowerNotif) {
                                                        if (alreadyFollowingBack) {
                                                            Surface(
                                                                shape = RoundedCornerShape(999.dp),
                                                                color = SafetyEmerald.copy(alpha = 0.16f),
                                                                border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.5f)),
                                                                modifier = Modifier.testTag("notif_following_badge_${item.actorId}")
                                                            ) {
                                                                Text(
                                                                    text = "Following ✓",
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 10.sp
                                                                    ),
                                                                    color = SafetyEmerald,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                                )
                                                            }
                                                        } else {
                                                            Button(
                                                                onClick = {
                                                                    localFollowedBackIds = localFollowedBackIds + item.actorId
                                                                    onFollowBackUser(item.actorId, item.actorName)
                                                                },
                                                                shape = RoundedCornerShape(999.dp),
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                                ),
                                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                                modifier = Modifier
                                                                    .height(26.dp)
                                                                    .testTag("notif_follow_back_${item.actorId}")
                                                            ) {
                                                                Text(
                                                                    text = "Follow Back",
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 10.sp
                                                                    ),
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
                                }
                                if (isLoadingMore) {
                                    item(key = "bell_loading_more_footer") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp)
                                                .testTag("chats_post_activity_loading_more"),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Loading older notifications...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else if (loadMoreErrorMessage != null) {
                                    item(key = "bell_load_more_error_footer") {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    coroutineScope.launch { loadNextNotificationsPage() }
                                                }
                                                .testTag("chats_post_activity_load_more_retry")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = loadMoreErrorMessage.orEmpty(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }
                                } else if (hasMore && lastVisibleDoc != null) {
                                    item(key = "bell_load_more_footer") {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    coroutineScope.launch { loadNextNotificationsPage() }
                                                }
                                                .testTag("chats_post_activity_load_more")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Scroll down or tap to load 10 more",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                } else if (pagedItems.size > BELL_FIRESTORE_PAGE_SIZE) {
                                    item(key = "bell_all_loaded_footer") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "All ${pagedItems.size} notifications loaded",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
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

    if (modalState.showCreateTicketDialog) {
        CreateSupportTicketDialog(
            initialStaffMember = modalState.ticketTargetStaff,
            onDismiss = {
                modalState.showCreateTicketDialog = false
                modalState.ticketTargetStaff = null
            },
            onSubmit = { category, subject, details, assignedStaffId, assignedStaffName ->
                onCreateSupportTicket(
                    category,
                    subject,
                    details,
                    assignedStaffId,
                    assignedStaffName
                ) {
                    modalState.showCreateTicketDialog = false
                    modalState.ticketTargetStaff = null
                }
            }
        )
    }

    modalState.ticketBeingReplied?.let { ticket ->
        RespondSupportTicketDialog(
            ticket = ticket,
            onDismiss = { modalState.ticketBeingReplied = null },
            onSubmit = { status: SupportTicketStatus, response: String, photoBytes: ByteArray?, onCompleted: (Boolean) -> Unit ->
                onRespondToSupportTicket(ticket.id, status, response, photoBytes) { success: Boolean ->
                    onCompleted(success)
                    if (success) {
                        modalState.ticketBeingReplied = null
                    }
                }
            }
        )
    }

    modalState.longPressedTicket?.let { ticket ->
        val requesterEntry = directoryByUid[ticket.requesterId]
        val requesterName = ticket.requesterName.ifBlank { requesterEntry?.displayName ?: "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        SupportTicketLongPressMenuDialog(
            ticket = ticket,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            requesterEntry = requesterEntry,
            onViewTicket = { modalState.viewingTicket = ticket },
            onReplyTicket = { modalState.ticketBeingReplied = ticket },
            onEditTicket = { modalState.editingTicket = ticket },
            onViewUserProfile = { onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                onStartChatWithUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDeleteTicket = { modalState.deletingTicket = ticket },
            onQuickUpdateStatus = { newStatus: SupportTicketStatus ->
                onRespondToSupportTicket(ticket.id, newStatus, "", null) { _: Boolean -> }
            },
            onDismiss = { modalState.longPressedTicket = null }
        )
    }

    modalState.viewingTicket?.let { ticket ->
        val requesterEntry = directoryByUid[ticket.requesterId]
        val requesterName = ticket.requesterName.ifBlank { requesterEntry?.displayName ?: "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        ViewSupportTicketDialog(
            ticket = ticket,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onReply = { modalState.ticketBeingReplied = ticket },
            onEdit = { modalState.editingTicket = ticket },
            onViewUserProfile = { onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                onStartChatWithUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDismiss = { modalState.viewingTicket = null }
        )
    }

    modalState.editingTicket?.let { ticket ->
        EditSupportTicketDialog(
            ticket = ticket,
            onDismiss = { modalState.editingTicket = null },
            onSubmit = { category, subject, details ->
                onEditSupportTicket(ticket.id, category, subject, details) {
                    modalState.editingTicket = null
                }
            }
        )
    }

    modalState.deletingTicket?.let { ticket ->
        ConfirmDeleteSupportTicketDialog(
            ticket = ticket,
            isStaff = staffCapabilities.isStaff,
            onConfirm = {
                onDeleteSupportTicket(ticket) {
                    modalState.deletingTicket = null
                }
            },
            onDismiss = { modalState.deletingTicket = null }
        )
    }
}
