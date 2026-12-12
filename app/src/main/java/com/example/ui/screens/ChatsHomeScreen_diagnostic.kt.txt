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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import com.example.ui.components.TalkStreakBadge
import com.example.ui.components.TopBarSafetyShieldButton
import com.example.ui.navigation.NavigationBreadcrumbManager
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.openReportUsernameBorder
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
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
        onUpdated: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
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
    suppressAutoWelcomeGuide: Boolean = false
) {
    val threadCountLabel = when (directThreadsState) {
        is UiState.Loading -> "Loading..."
        is UiState.Error -> "Error: ${directThreadsState.message}"
        is UiState.Success -> "${directThreadsState.data.size} threads"
    }
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ChatsHomeScreen Diagnostic Probe",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "UID: $currentUserId",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Tier: ${staffCapabilities.tier.name} · Profile: ${userProfile?.displayName ?: "null"} · $threadCountLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = { showNewChatSheet = true }) {
                Text("Test New Chat Dialog")
            }
        }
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
            .width(64.dp)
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
                    size = 7.dp
                )
            }
            Text(
                text = name.substringBefore(" "),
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
    otherPhotoBase64: String,
    otherStatus: PresenceStatus,
    typingLabel: String? = null,
    isActivePtt: Boolean = false,
    isActiveVoiceCall: Boolean = false,
    isActiveVideo: Boolean = false,
    hasFreshChirp: Boolean = false,
    isPinned: Boolean = false,
    isAlwaysPttSelected: Boolean = false,
    isVolumeDownVttTarget: Boolean = false,
    isVolumeDownVoiceNoteTarget: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onEndVoiceCall: (() -> Unit)? = null,
    onToggleQuickPtt: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onAvatarClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null
) {
    val isGroup = thread.isGroup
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
        otherDirectoryEntry != null -> otherDirectoryEntry.tierEnum()
        else -> thread.otherTier(currentUserId)
    }
    val otherTier = when {
        isGroup || isVoxOfficial -> StaffTier.USER
        !otherUidForBadges.isNullOrBlank() && otherUidForBadges in LocalDisguisedAdminUserIds.current ->
            LocalEffectiveStaffTiersByUserId.current[otherUidForBadges] ?: StaffTier.USER
        rawOtherTier == StaffTier.USER && !otherUidForBadges.isNullOrBlank() ->
            LocalEffectiveStaffTiersByUserId.current[otherUidForBadges] ?: StaffTier.USER
        else -> rawOtherTier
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
    val hasVipBadge = !otherUidForBadges.isNullOrBlank() && otherUidForBadges in LocalVipBadgeUserIds.current
    val hasProBadge = !otherUidForBadges.isNullOrBlank() && otherUidForBadges in LocalProUserIds.current
    val hasSecondaryBadges = isVoxOfficial ||
        isGroup ||
        otherTier != StaffTier.USER ||
        hasVipBadge ||
        hasProBadge ||
        talkStreak >= 3 ||
        (isAlwaysPttSelected && !isVoxOfficial) ||
        isVolumeDownVttTarget ||
        isVolumeDownVoiceNoteTarget ||
        (!isActiveVoiceCall && !isActiveVideo && hasFreshChirp)

    val dividerColor = when {
        isGiftReceived -> vox.streakBadge.border
        isVoxOfficial -> vox.dangerBadge.border
        isActiveVoiceOrPtt -> SafetyEmerald.copy(alpha = 0.7f)
        isVolumeDownVoiceNoteTarget -> vox.dangerBadge.border
        isVolumeDownVttTarget -> vox.proBadge.border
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
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isVoxOfficial) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (isGiftReceived) ModAmber else SnapBlue)
                        .border(
                            width = if (isUnread) 2.dp else 1.dp,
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
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else if (isGroup) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActiveVoiceOrPtt) SafetyEmerald.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .border(
                            width = if (isActiveVoiceOrPtt || isUnread) 2.dp else 1.dp,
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
                        modifier = Modifier.size(24.dp)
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
                        size = 46.dp,
                        photoBase64 = otherPhotoBase64,
                        userId = otherUidAvatar,
                        modifier = Modifier.clickable(onClick = onAvatarClick)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                // Full-width username row so every DM sender's username fits clearly without crowding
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
                    val otherUid = if (isGroup || isVoxOfficial) null else thread.otherUserId(currentUserId)
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            lineHeight = 19.sp,
                            fontWeight = if (isUnread || isVoxOfficial) FontWeight.ExtraBold else FontWeight.Bold
                        ),
                        color = when {
                            isGiftReceived -> ModAmber
                            isVoxOfficial -> SnapBlue
                            isGroup -> MaterialTheme.colorScheme.onSurface
                            else -> usernameColor(otherTier, userId = otherUid)
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .openReportUsernameBorder(otherUid)
                    )
                }

                if (hasSecondaryBadges) {
                    Spacer(modifier = Modifier.height(3.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isVoxOfficial) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isGiftReceived) ModAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isGiftReceived) "VOX Gift Relay" else "Official",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isGiftReceived) ModAmber else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        } else if (isGroup) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Group · ${thread.participantIds.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            if (thread.isBannedInGroup(currentUserId)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = LiveCoral.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Banned",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = LiveCoral,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (thread.isBouncedInGroup(currentUserId)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ModAmber.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "Bounced",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ModAmber,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (thread.isGroupAdmin(currentUserId)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ModAmber.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Admin",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ModAmber,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            } else if (thread.isGroupSupport(currentUserId)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SafetyEmerald.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Support",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SafetyEmerald,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        } else {
                            StaffTierBadge(tier = otherTier, userId = otherUidForBadges)
                            if (otherTier == StaffTier.USER && !hasVipBadge && hasProBadge) {
                                ProMemberBadge(tier = otherTier)
                            }
                            if (talkStreak >= 3) {
                                TalkStreakBadge(
                                    streakDays = talkStreak,
                                    expiringToday = thread.isTalkStreakExpiringToday(),
                                    compact = true,
                                    modifier = Modifier.testTag("chat_talk_streak_${thread.id}")
                                )
                            }
                        }
                        if (isAlwaysPttSelected && !isVoxOfficial) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vox.supportBadge.container,
                                border = BorderStroke(0.9.dp, vox.supportBadge.border),
                                modifier = Modifier.testTag("chat_always_ptt_badge_${thread.id}")
                            ) {
                                Text(
                                    text = "ALWAYS PTT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp
                                    ),
                                    color = vox.supportBadge.content,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isVolumeDownVttTarget && !isVoxOfficial) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vox.proBadge.container,
                                border = BorderStroke(0.9.dp, vox.proBadge.border),
                                modifier = Modifier.testTag("chat_vol_vtt_badge_${thread.id}")
                            ) {
                                Text(
                                    text = "VOL- VTT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp
                                    ),
                                    color = vox.proBadge.content,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isVolumeDownVoiceNoteTarget && !isVoxOfficial) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vox.dangerBadge.container,
                                border = BorderStroke(0.9.dp, vox.dangerBadge.border),
                                modifier = Modifier.testTag("chat_vol_voice_note_badge_${thread.id}")
                            ) {
                                Text(
                                    text = "VOL- VOICE NOTE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp
                                    ),
                                    color = vox.dangerBadge.content,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!isActiveVoiceCall && !isActiveVideo && hasFreshChirp) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vox.streakBadge.container,
                                border = BorderStroke(0.9.dp, vox.streakBadge.border),
                                modifier = Modifier.testTag("chat_fresh_chirp_badge_${thread.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "New chirp",
                                        tint = vox.streakBadge.content,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "CHIRP",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = vox.streakBadge.content,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isActiveVoiceCall || isActiveVideo) {
                        val statusColor = when {
                            isActiveVideo && !isActiveVoiceCall -> LiveCoral
                            else -> SafetyEmerald
                        }
                        val statusIcon = when {
                            isActiveVoiceCall -> Icons.Rounded.Call
                            else -> Icons.Rounded.Videocam
                        }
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
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else if (isUnread) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "New Chat",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else if (lastSentByMe && thread.lastMessageText.isNotBlank()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Delivered",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Delivered",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .border(1.8.dp, SnapBlue, RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = if (thread.lastMessageText.isBlank()) "Tap to chat" else "Received",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = "· ${formatTimestampShort(thread.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (!typingLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SafetyEmerald,
                        modifier = Modifier.testTag("thread_typing_preview_${thread.id}")
                    ) {
                        Text(
                            text = typingLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                } else if (thread.lastMessageText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = thread.lastMessageText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (onToggleQuickPtt != null && !isVoxOfficial) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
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
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (isVoxOfficial && onRemoveClick != null) {
                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier
                        .size(width = 36.dp, height = 44.dp)
                        .testTag("chats_remove_vox_official_${thread.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove VOX Official DM",
                        tint = LiveCoral,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else if (onTogglePin != null && !isVoxOfficial) {
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier
                        .size(width = 34.dp, height = 44.dp)
                        .testTag("chat_pin_button_${thread.id}")
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (isPinned) "Unpin $title" else "Pin $title",
                        tint = if (isPinned) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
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
private fun NewPrivateChatSheetContent(
    friends: List<Friendship>,
    directoryUsers: List<DirectoryEntry>,
    directoryByUid: Map<String, DirectoryEntry>,
    currentUserId: String,
    viewerIsStaff: Boolean,
    nowMillis: Long,
    onClose: () -> Unit = {},
    onSelectUser: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit
) {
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
private fun AddFriendsQuickWindowContent(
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
    var query by remember { mutableStateOf("") }
    val cleanQuery = query.trim().removePrefix("@")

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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (incomingRequests.isNotEmpty() && cleanQuery.isEmpty()) {
                Text(
                    text = "Friend Requests (${incomingRequests.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                incomingRequests.forEach { req ->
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

            Text(
                text = "Usernames (${filteredUsers.size})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (filteredUsers.isEmpty()) {
                Text(
                    text = "No matching usernames found yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                filteredUsers.forEach { person ->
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
                                    StaffTierBadge(tier = tier, userId = person.userId)
                                    val resolvedPersonTier = when {
                                        person.userId in LocalDisguisedAdminUserIds.current ->
                                            LocalEffectiveStaffTiersByUserId.current[person.userId] ?: StaffTier.USER
                                        tier == StaffTier.USER ->
                                            LocalEffectiveStaffTiersByUserId.current[person.userId] ?: StaffTier.USER
                                        else -> tier
                                    }
                                    if (resolvedPersonTier == StaffTier.USER &&
                                        person.userId !in LocalVipBadgeUserIds.current &&
                                        (person.isProActive() || person.userId in LocalProUserIds.current)
                                    ) {
                                        ProMemberBadge(tier = resolvedPersonTier)
                                    }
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
                    val resolvedPickerTier = when {
                        userId in LocalDisguisedAdminUserIds.current ->
                            LocalEffectiveStaffTiersByUserId.current[userId] ?: StaffTier.USER
                        tier == StaffTier.USER ->
                            LocalEffectiveStaffTiersByUserId.current[userId] ?: StaffTier.USER
                        else -> tier
                    }
                    if (resolvedPickerTier == StaffTier.USER &&
                        userId !in LocalVipBadgeUserIds.current &&
                        userId in LocalProUserIds.current
                    ) {
                        ProMemberBadge(tier = resolvedPickerTier)
                    }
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
            .heightIn(min = 34.dp)
            .clip(pillShape)
            .then(
                when {
                    selected -> Modifier.background(vox.activePillBrush, pillShape)
                    isAlertHighlight -> Modifier.background(vox.dangerBadge.container, pillShape)
                    highlighted -> Modifier.background(accentColor.copy(alpha = 0.12f), pillShape)
                    else -> Modifier.background(vox.cardSurface, pillShape)
                }
            )
            .then(if (borderStroke != null) Modifier.border(borderStroke, pillShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp, Alignment.CenterHorizontally)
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
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.5.sp else 11.5.sp,
                    fontWeight = if (selected || highlighted) FontWeight.Bold else FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp
                ),
                color = contentTint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        selected -> vox.activePillContent.copy(alpha = 0.22f)
                        isAlertHighlight -> vox.dangerBadge.content
                        highlighted -> accentColor
                        else -> vox.neutralBadge.container
                    }
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = when {
                            selected -> vox.activePillContent
                            isAlertHighlight -> Color.White
                            highlighted -> accentColor.contrastingForeground()
                            else -> vox.neutralBadge.content
                        },
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

