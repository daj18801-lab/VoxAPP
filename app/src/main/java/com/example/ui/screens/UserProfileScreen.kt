package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CreatorSubscription
import com.example.data.DirectoryEntry
import com.example.data.DmPolicy
import com.example.data.Friendship
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.ProfilePost
import com.example.data.ReportCategory
import com.example.data.UserSex
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatCompactViewCount
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Shield
import com.example.ui.components.FullScreenPhotoDialog
import com.example.ui.components.LocalContentViewRecorder
import com.example.ui.components.LocalStaffUserQuickActions
import com.example.ui.components.ViewCountOverlayPill
import com.example.ui.components.PostCommentsDialog
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.EditProfilePostDialog
import com.example.ui.components.ProfilePostCard
import com.example.ui.components.StaffQuickMenuTarget
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.SharePostDialog
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.TopSnackbarOverlay
import com.example.ui.components.UserConnectionsListDialog
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.rememberBlurredBase64ImageBitmap
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.resolveConnectionItemsFromUserIds
import com.example.ui.components.showTopMessage
import com.example.ui.components.ProMemberBadge
import com.example.ui.components.VipProfileBadge
import com.example.ui.components.VoxProfileCoverBanner
import com.example.ui.components.openReportUsernameBorder
import com.example.ui.components.usernameColor
import com.example.ui.navigation.NavigationBreadcrumbManager
import com.example.ui.navigation.OriginBreadcrumbBar
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme
import com.example.viewmodel.UserProfileViewModel
import kotlinx.coroutines.flow.Flow

@Composable
fun UserProfileScreen(
    viewModel: UserProfileViewModel,
    staffCapabilities: StaffCapabilities,
    friendship: Friendship?,
    myPointsBalance: Long,
    activeSubscription: CreatorSubscription?,
    viewerIsAdultVerified: Boolean,
    isProcessingWallet: Boolean,
    onRequestAgeVerification: () -> Unit,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onMessageUser: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit,
    onSendFriendRequest: (DirectoryEntry) -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onRemoveOrDeclineFriendship: (Friendship) -> Unit,
    onUnlockPost: (ProfilePost, onInsufficientPoints: () -> Unit) -> Unit,
    onBoostPost: (ProfilePost, onInsufficientPoints: () -> Unit) -> Unit,
    onObservePostComments: (String) -> Flow<List<PostComment>>,
    onAddPostComment: (ProfilePost, String, () -> Unit) -> Unit,
    onEditPostComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    onDeletePostComment: (String, String) -> Unit,
    onSharePostToFeed: (ProfilePost, String, () -> Unit) -> Unit,
    onExternalSharePost: (ProfilePost) -> Unit,
    onSubscribeCreator: (creatorId: String, creatorName: String) -> Unit,
    onOpenBuyPoints: () -> Unit,
    supportStaffMembers: List<DirectoryEntry> = emptyList(),
    onAdminSendToSupportChat: (
        targetUser: DirectoryEntry,
        supportMember: DirectoryEntry,
        reason: String,
        onSent: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    viewerProfile: com.example.data.UserProfile? = null,
    onGiftProPass: (
        targetUserId: String,
        targetName: String,
        giftNote: String,
        onInsufficientPoints: () -> Unit,
        onGifted: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    directoryEntries: List<DirectoryEntry> = emptyList(),
    onReplyPostComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)? = null,
    onTogglePostCommentReaction: ((String, String, String) -> Unit)? = null,
    onReportContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)? = null
) {
    val currentNavOrigin by NavigationBreadcrumbManager.currentOrigin.collectAsStateWithLifecycle()

    LaunchedEffect(viewerProfile?.userId, viewModel.targetUserId, staffCapabilities.tier) {
        viewModel.recordProfileViewIfNeeded(viewerProfile, staffCapabilities.tier)
    }

    LaunchedEffect(staffCapabilities.isStaff) {
        viewModel.setViewerIsStaff(staffCapabilities.isStaff)
    }

    val entryState by viewModel.directoryEntryState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val followers by viewModel.followersState.collectAsStateWithLifecycle()
    val following by viewModel.followingState.collectAsStateWithLifecycle()
    val isUpdatingFollow by viewModel.isUpdatingFollow.collectAsStateWithLifecycle()
    val targetUserProfileForStaff by viewModel.targetUserProfileForStaffState.collectAsStateWithLifecycle()
    val staffQuickController = LocalStaffUserQuickActions.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedProfileTab by remember { mutableIntStateOf(0) } // 0 = Posts, 1 = Photos
    val profileTabHistory = remember(viewModel.targetUserId) { mutableStateListOf<Int>() }
    var showFullAvatar by remember { mutableStateOf(false) }
    var fullScreenPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var fullScreenPhotoPost by remember { mutableStateOf<ProfilePost?>(null) }
    var showBuyPointsDialog by remember { mutableStateOf(false) }
    var buyPointsNeededCount by remember { mutableIntStateOf(2) }
    var activeCommentsPost by remember { mutableStateOf<ProfilePost?>(null) }
    var editingPost by remember { mutableStateOf<ProfilePost?>(null) }
    var activeSharePost by remember { mutableStateOf<ProfilePost?>(null) }
    var reactionUsersTarget by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var showSendToSupportDialog by remember { mutableStateOf(false) }
    var showGiftProDialog by remember { mutableStateOf(false) }
    var activeConnectionsPopup by remember { mutableStateOf<String?>(null) } // "FOLLOWERS" or "FOLLOWING"
    var reportTarget by remember { mutableStateOf<ReportContentTarget?>(null) }
    val nowMillis = rememberPresenceClockMillis(intervalMs = 15_000L)

    fun selectProfileTab(nextTab: Int) {
        if (nextTab != selectedProfileTab) {
            profileTabHistory.add(selectedProfileTab)
            if (profileTabHistory.size > 12) profileTabHistory.removeAt(0)
            selectedProfileTab = nextTab
        }
    }

    fun handleProfileBack() {
        when {
            reportTarget != null -> reportTarget = null
            fullScreenPhotoBase64 != null -> {
                fullScreenPhotoBase64 = null
                fullScreenPhotoPost = null
            }
            showFullAvatar -> showFullAvatar = false
            reactionUsersTarget != null -> reactionUsersTarget = null
            activeCommentsPost != null -> activeCommentsPost = null
            editingPost != null -> editingPost = null
            activeSharePost != null -> activeSharePost = null
            activeConnectionsPopup != null -> activeConnectionsPopup = null
            showBuyPointsDialog -> showBuyPointsDialog = false
            showSendToSupportDialog -> showSendToSupportDialog = false
            showGiftProDialog -> showGiftProDialog = false
            profileTabHistory.isNotEmpty() -> {
                selectedProfileTab = profileTabHistory.removeAt(profileTabHistory.lastIndex)
            }
            else -> onBack()
        }
    }

    BackHandler {
        handleProfileBack()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showTopMessage(msg)
        }
    }

    val entry = (entryState as? UiState.Success)?.data
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val photoPosts = remember(posts) { posts.filter { it.imageBase64.isNotBlank() } }
    val isSelf = viewModel.currentUserId == viewModel.targetUserId
    val disguisedAdminIds = com.example.ui.components.LocalDisguisedAdminUserIds.current
    val isDisguisedAdminForViewer = !isSelf &&
        (entry?.isAdminIdentityDisguised() == true || viewModel.targetUserId in disguisedAdminIds)
    val displayedPosts = if (isDisguisedAdminForViewer) emptyList() else posts
    val displayedPhotoPosts = if (isDisguisedAdminForViewer) emptyList() else photoPosts
    val isFollowing = remember(followers, viewModel.currentUserId) {
        followers.any { it.followerId == viewModel.currentUserId }
    }
    val rawTier = entry?.tierEnum() ?: StaffTier.USER
    val tier = if (isDisguisedAdminForViewer) {
        rawTier.takeIf { it != StaffTier.ADMIN } ?: StaffTier.USER
    } else {
        rawTier
    }
    val displayedName = entry?.effectiveDisplayName()?.ifBlank { "User Profile" } ?: "User Profile"
    val displayedHandle = entry?.effectiveHandle().orEmpty()
    val displayedBio = if (isDisguisedAdminForViewer) "" else entry?.effectiveBio().orEmpty()
    val displayedPhoto = if (isDisguisedAdminForViewer) "" else entry?.effectivePhotoBase64().orEmpty()
    val isSubscribed = activeSubscription?.isCurrentlyActive() == true
    val subscribedCreatorIds = remember(isSubscribed, viewModel.targetUserId) {
        if (isSubscribed) setOf(viewModel.targetUserId) else emptySet()
    }

    val vox = VoxTheme.colors
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = vox.cardSurface,
                shadowElevation = if (vox.isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { handleProfileBack() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("user_profile_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayedName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = usernameColor(tier, isPro = entry?.isProActive() == true, userId = entry?.userId),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.openReportUsernameBorder(entry?.userId)
                            )
                            if (entry != null && tier != StaffTier.ADMIN && displayedHandle.isNotBlank()) {
                                Text(
                                    text = "@$displayedHandle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    OriginBreadcrumbBar(
                        origin = currentNavOrigin,
                        onBackClick = { handleProfileBack() }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Profile Hero Header
                item(key = "user_profile_hero") {
                    com.example.ui.components.VoxChatBlockRow {
                        when (entryState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            is UiState.Error -> {
                                Text(
                                    text = (entryState as UiState.Error).message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }

                            is UiState.Success -> {
                                val user = entry
                                if (user == null) {
                                    Text(
                                        text = "This profile is not available yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        VoxProfileCoverBanner(
                                            accentHex = if (isDisguisedAdminForViewer) "#64748B" else user.avatarColorHex,
                                            height = 78.dp
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 18.dp, end = 18.dp, top = 30.dp, bottom = 18.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            val showStaffCommandIcon = staffCapabilities.isStaff && !isSelf && !isDisguisedAdminForViewer && staffQuickController != null
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (showStaffCommandIcon) {
                                                    // Mirror spacer on left so the user's picture stays dead-center
                                                    Spacer(modifier = Modifier.width(60.dp))
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surface,
                                                    shadowElevation = 3.dp,
                                                    modifier = Modifier.size(100.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        SpeakingAvatarCircle(
                                                            displayName = displayedName,
                                                            colorHex = if (isDisguisedAdminForViewer) "#64748B" else user.avatarColorHex,
                                                            speakingLevel = 0f,
                                                            micActive = false,
                                                            size = 92.dp,
                                                            photoBase64 = displayedPhoto,
                                                            userId = user.userId,
                                                            spotlightColorHex = if (isDisguisedAdminForViewer) null else user.activeSpotlightColorHex(),
                                                            modifier = Modifier
                                                                .clickable(enabled = !isDisguisedAdminForViewer && displayedPhoto.isNotBlank()) {
                                                                    showFullAvatar = true
                                                                }
                                                                .testTag("user_profile_avatar")
                                                        )
                                                    }
                                                }
                                                if (showStaffCommandIcon) {
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    val staffAccent = if (staffCapabilities.isAdmin) LiveCoral else SafetyEmerald
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shadowElevation = 2.dp,
                                                        border = BorderStroke(1.5.dp, staffAccent.copy(alpha = 0.65f)),
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                val statusNow = user.displayedStatusFor(
                                                                    viewerIsStaff = staffCapabilities.isStaff && !isDisguisedAdminForViewer,
                                                                    nowMillis = nowMillis
                                                                )
                                                                val idleNow = user.idleLastSeenText(
                                                                    viewerIsStaff = staffCapabilities.isStaff && !isDisguisedAdminForViewer,
                                                                    nowMillis = nowMillis
                                                                )
                                                                val lastSeenText = when (statusNow) {
                                                                    PresenceStatus.ONLINE -> "Online"
                                                                    PresenceStatus.IDLE -> idleNow ?: "Idle"
                                                                    PresenceStatus.OFFLINE -> idleNow ?: "Offline"
                                                                }
                                                                val roleSub = when {
                                                                    tier == StaffTier.ADMIN -> "App Admin"
                                                                    tier == StaffTier.SUPPORT -> "Support Staff"
                                                                    user.hasVipProfileBadge() -> "VIP Pro Member"
                                                                    user.isProActive() -> "VOX Pro Member"
                                                                    else -> ""
                                                                }
                                                                staffQuickController?.openQuickMenu(
                                                                    StaffQuickMenuTarget(
                                                                        userId = user.userId,
                                                                        displayName = displayedName,
                                                                        colorHex = user.avatarColorHex,
                                                                        photoBase64 = displayedPhoto,
                                                                        tier = tier,
                                                                        roleSubtitle = roleSub,
                                                                        lastSeenLabel = lastSeenText,
                                                                        liveProfileOverride = targetUserProfileForStaff
                                                                    )
                                                                )
                                                            }
                                                            .testTag("user_profile_staff_commands_icon_button")
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .background(staffAccent.copy(alpha = 0.14f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = if (staffCapabilities.isAdmin) {
                                                                    Icons.Rounded.AdminPanelSettings
                                                                } else {
                                                                    Icons.Rounded.Shield
                                                                },
                                                                contentDescription = if (staffCapabilities.isAdmin) {
                                                                    "Open Admin Commands"
                                                                } else {
                                                                    "Open Staff Commands"
                                                                },
                                                                tint = staffAccent,
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                        val effectiveViewerIsStaff = staffCapabilities.isStaff && !isDisguisedAdminForViewer
                                        val displayedStatus = user.displayedStatusFor(
                                            viewerIsStaff = effectiveViewerIsStaff,
                                            nowMillis = nowMillis
                                        )
                                        val isHidingTrueOnline = effectiveViewerIsStaff &&
                                            user.isHidingTrueOnlineStatus(nowMillis)
                                        val idleLastSeen = user.idleLastSeenText(
                                            viewerIsStaff = effectiveViewerIsStaff,
                                            nowMillis = nowMillis
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            PresenceStatusDot(
                                                status = displayedStatus,
                                                size = 11.dp,
                                                modifier = Modifier.testTag("user_profile_presence_dot")
                                            )
                                            Text(
                                                text = displayedName,
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = usernameColor(tier, isPro = user.isProActive(), userId = user.userId),
                                                modifier = Modifier.openReportUsernameBorder(user.userId)
                                            )
                                            StaffTierBadge(
                                                tier = tier,
                                                userId = user.userId,
                                                showMembershipBadge = false
                                            )
                                            if (!tier.isStaff() && user.hasVipProfileBadge()) {
                                                VipProfileBadge(tier = tier)
                                            } else if (!tier.isStaff() && user.isProActive()) {
                                                ProMemberBadge(tier = tier)
                                            }
                                        }

                                        if (isHidingTrueOnline) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = PresenceOnlineGreen.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, PresenceOnlineGreen.copy(alpha = 0.45f)),
                                                modifier = Modifier.testTag("user_profile_staff_true_status_badge")
                                            ) {
                                                val hiddenSuffix = if (!idleLastSeen.isNullOrBlank()) {
                                                    " · $idleLastSeen"
                                                } else {
                                                    ""
                                                }
                                                Text(
                                                    text = "True Status: Online (Appearing ${user.appearanceStatusEnum().label}$hiddenSuffix)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = PresenceOnlineGreen,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        } else if (displayedStatus == PresenceStatus.IDLE && !idleLastSeen.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = ModAmber.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.45f)),
                                                modifier = Modifier.testTag("user_profile_status_label")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    PresenceStatusDot(status = PresenceStatus.IDLE, size = 8.dp)
                                                    Text(
                                                        text = "Idle · $idleLastSeen",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = ModAmber,
                                                        modifier = Modifier.testTag("user_profile_idle_last_seen_timer")
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = displayedStatus.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = when (displayedStatus) {
                                                    PresenceStatus.ONLINE -> PresenceOnlineGreen
                                                    PresenceStatus.IDLE -> ModAmber
                                                    PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.testTag("user_profile_status_label")
                                            )
                                        }

                                        if (tier != StaffTier.ADMIN && displayedHandle.isNotBlank()) {
                                            Text(
                                                text = "@$displayedHandle",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        val displayedAge = if (isDisguisedAdminForViewer) 0 else user.effectiveAge()
                                        val displayedSex = if (isDisguisedAdminForViewer) UserSex.UNSPECIFIED else user.sexEnum()
                                        if (displayedAge in 13..120 || displayedSex != UserSex.UNSPECIFIED) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.testTag("user_profile_demographics_row")
                                            ) {
                                                if (displayedAge in 13..120) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                                                        modifier = Modifier.testTag("user_profile_age_badge")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Cake,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text(
                                                                text = "Age $displayedAge",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                                if (displayedSex != UserSex.UNSPECIFIED) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                                                        modifier = Modifier.testTag("user_profile_gender_badge")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (displayedSex == UserSex.FEMALE) Icons.Rounded.Female else Icons.Rounded.Male,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.secondary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = displayedSex.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = MaterialTheme.colorScheme.secondary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Dedicated Bio Section
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("user_profile_bio_section")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Bio",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (displayedBio.isBlank()) {
                                                    Text(
                                                        text = "No bio added yet.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.testTag("user_profile_bio_text")
                                                    )
                                                } else {
                                                    com.example.ui.components.LinkifiedText(
                                                        text = displayedBio,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.testTag("user_profile_bio_text")
                                                    )
                                                }
                                            }
                                        }

                                        // Interactive Followers & Following Counts Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                onClick = {
                                                    if (!isDisguisedAdminForViewer) {
                                                        activeConnectionsPopup = "FOLLOWERS"
                                                    }
                                                },
                                                enabled = !isDisguisedAdminForViewer,
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 46.dp)
                                                    .testTag("user_profile_followers_count")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = "${if (isDisguisedAdminForViewer) 0 else followers.size}",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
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
                                                onClick = {
                                                    if (!isDisguisedAdminForViewer) {
                                                        activeConnectionsPopup = "FOLLOWING"
                                                    }
                                                },
                                                enabled = !isDisguisedAdminForViewer,
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 46.dp)
                                                    .testTag("user_profile_following_count")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = "${if (isDisguisedAdminForViewer) 0 else following.size}",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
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
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 46.dp)
                                                    .testTag("user_profile_views_count")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Visibility,
                                                            contentDescription = "Profile views",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = if (isDisguisedAdminForViewer) "0" else formatCompactViewCount(user.profileViewCount),
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "Views",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 46.dp)
                                                    .testTag("user_profile_time_spent")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Schedule,
                                                            contentDescription = "Time on app",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = if (isDisguisedAdminForViewer) "0m" else user.formattedTimeSpent(),
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Text(
                                                        text = "App Time",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        // Compact, Neat Action Buttons (for other users)
                                        if (!isSelf) {
                                            val compactPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                            val compactShape = RoundedCornerShape(14.dp)
                                            val dmPolicy = user.dmPolicyEnum()
                                            val isFriendsOnlyBlocked = dmPolicy == DmPolicy.FRIENDS_ONLY &&
                                                friendship?.isAccepted() != true
                                            val targetTier = user.effectiveProTier(nowMillis)
                                            val canReceiveProGift = !user.proLifetime &&
                                                (targetTier == ProTier.FREE || targetTier == ProTier.PRO)

                                            // Row 1: Follow + Message
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (isFollowing) {
                                                    OutlinedButton(
                                                        onClick = { viewModel.toggleFollow(currentlyFollowing = true) },
                                                        enabled = !isUpdatingFollow,
                                                        shape = compactShape,
                                                        contentPadding = compactPadding,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(38.dp)
                                                            .testTag("user_profile_follow_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = "Following",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                } else {
                                                    Button(
                                                        onClick = { viewModel.toggleFollow(currentlyFollowing = false) },
                                                        enabled = !isUpdatingFollow,
                                                        shape = compactShape,
                                                        contentPadding = compactPadding,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = MaterialTheme.colorScheme.primary,
                                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(38.dp)
                                                            .testTag("user_profile_follow_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PersonAdd,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = "Follow",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                Button(
                                                    onClick = {
                                                        onMessageUser(
                                                            user.userId,
                                                            displayedName,
                                                            user.avatarColorHex,
                                                            tier
                                                        )
                                                    },
                                                    shape = compactShape,
                                                    contentPadding = compactPadding,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = when {
                                                            dmPolicy == DmPolicy.PAID -> ModAmber
                                                            dmPolicy == DmPolicy.DISABLED || isFriendsOnlyBlocked -> MaterialTheme.colorScheme.surfaceVariant
                                                            else -> MaterialTheme.colorScheme.primary
                                                        },
                                                        contentColor = when {
                                                            dmPolicy == DmPolicy.DISABLED || isFriendsOnlyBlocked -> MaterialTheme.colorScheme.onSurfaceVariant
                                                            else -> Color.White
                                                        }
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(38.dp)
                                                        .testTag("user_profile_message_button")
                                                ) {
                                                    Icon(
                                                        imageVector = when {
                                                            dmPolicy == DmPolicy.PAID || isFriendsOnlyBlocked -> Icons.Rounded.Lock
                                                            dmPolicy == DmPolicy.DISABLED -> Icons.Rounded.Block
                                                            else -> Icons.Rounded.ChatBubble
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = when {
                                                            dmPolicy == DmPolicy.PAID -> "DM (\$5)"
                                                            dmPolicy == DmPolicy.DISABLED -> "DMs Off"
                                                            isFriendsOnlyBlocked -> "Friends Only"
                                                            else -> "Message"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            // Row 2: Friend Action + Gift Pro (compact & neatly aligned)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                            ) {
                                                val friendBtnModifier = if (canReceiveProGift) {
                                                    Modifier
                                                        .weight(1f)
                                                        .height(38.dp)
                                                } else {
                                                    Modifier
                                                        .fillMaxWidth(0.55f)
                                                        .height(38.dp)
                                                }

                                                when {
                                                    friendship == null -> {
                                                        OutlinedButton(
                                                            onClick = { onSendFriendRequest(user) },
                                                            shape = compactShape,
                                                            contentPadding = compactPadding,
                                                            modifier = friendBtnModifier.testTag("user_profile_add_friend_button")
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.PersonAdd,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = "Add Friend",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    friendship.isAccepted() -> {
                                                        OutlinedButton(
                                                            onClick = { onRemoveOrDeclineFriendship(friendship) },
                                                            shape = compactShape,
                                                            contentPadding = compactPadding,
                                                            modifier = friendBtnModifier.testTag("user_profile_friends_button")
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = "Friends",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    friendship.isIncomingFor(viewModel.currentUserId) -> {
                                                        Button(
                                                            onClick = { onAcceptFriendRequest(friendship) },
                                                            shape = compactShape,
                                                            contentPadding = compactPadding,
                                                            modifier = friendBtnModifier.testTag("user_profile_accept_friend_button")
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = "Accept",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    else -> {
                                                        OutlinedButton(
                                                            onClick = { onRemoveOrDeclineFriendship(friendship) },
                                                            shape = compactShape,
                                                            contentPadding = compactPadding,
                                                            modifier = friendBtnModifier.testTag("user_profile_cancel_request_button")
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.HourglassTop,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Text(
                                                                text = "Requested",
                                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }

                                                if (canReceiveProGift) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            if (myPointsBalance < UserProfile.PRO_GIFT_POINTS) {
                                                                buyPointsNeededCount = UserProfile.PRO_GIFT_POINTS.toInt()
                                                                showBuyPointsDialog = true
                                                            } else {
                                                                showGiftProDialog = true
                                                            }
                                                        },
                                                        enabled = !isProcessingWallet,
                                                        shape = compactShape,
                                                        contentPadding = compactPadding,
                                                        border = BorderStroke(1.25.dp, ModAmber),
                                                        colors = ButtonDefaults.outlinedButtonColors(
                                                            contentColor = ModAmber
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(38.dp)
                                                            .testTag("user_profile_gift_pro_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CardGiftcard,
                                                            contentDescription = "Gift 1-Month VOX Pro Pass",
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text(
                                                            text = "Gift Pro (${UserProfile.PRO_GIFT_POINTS} pts)",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }

                                            // 1-tap Gift PTT / Voice Minutes button on full profile
                                            val minuteGiftController = com.example.ui.components.LocalMinutePackGiftController.current
                                            if (minuteGiftController != null && user.userId != viewModel.currentUserId) {
                                                OutlinedButton(
                                                    onClick = {
                                                        minuteGiftController.onOpenGiftForUser(
                                                            com.example.ui.components.MinutePackGiftTarget(
                                                                userId = user.userId,
                                                                displayName = displayedName,
                                                                handle = displayedHandle
                                                            )
                                                        )
                                                    },
                                                    enabled = !isProcessingWallet,
                                                    shape = compactShape,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                    border = BorderStroke(1.25.dp, ModAmber),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        containerColor = ModAmber.copy(alpha = 0.08f),
                                                        contentColor = ModAmber
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("user_profile_gift_minutes_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CardGiftcard,
                                                        contentDescription = "Gift PTT or Voice Minutes",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Gift PTT / Voice Minutes",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            // Direct 1-tap Block / Unblock button for Staff & Admins
                                            val quickStaffController = com.example.ui.components.LocalStaffUserQuickActions.current
                                            if (staffCapabilities.isStaff && !isDisguisedAdminForViewer && quickStaffController != null) {
                                                val isBlocked = viewerProfile?.blockedUserIds?.contains(user.userId) == true
                                                val blockSnapshot = remember(user.userId, displayedName, tier, isBlocked) {
                                                    quickStaffController.resolveSnapshot(
                                                        targetUserId = user.userId,
                                                        fallbackName = displayedName,
                                                        fallbackTier = tier
                                                    ).copy(isBlockedByViewer = isBlocked)
                                                }
                                                OutlinedButton(
                                                    onClick = { quickStaffController.toggleBlockUser(blockSnapshot) },
                                                    shape = compactShape,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                    border = BorderStroke(
                                                        1.25.dp,
                                                        if (isBlocked) SafetyEmerald else LiveCoral
                                                    ),
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        containerColor = (if (isBlocked) SafetyEmerald else LiveCoral).copy(alpha = 0.08f),
                                                        contentColor = if (isBlocked) SafetyEmerald else LiveCoral
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("user_profile_staff_block_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Block,
                                                        contentDescription = if (isBlocked) "Unblock user" else "Block user",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = if (isBlocked) "Blocked · Tap to Unblock" else "Block User",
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
                            }
                        }
                    }
                }

                // Segmented Posts / Photos Tabs
                item(key = "profile_content_tabs") {
                    com.example.ui.components.VoxChatBlockRow {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedProfileTab == 0,
                                onClick = { selectProfileTab(0) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DynamicFeed,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Posts (${displayedPosts.size})",
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("user_profile_tab_posts")
                            )
                            FilterChip(
                                selected = selectedProfileTab == 1,
                                onClick = { selectProfileTab(1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Photos (${displayedPhotoPosts.size})",
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("user_profile_tab_photos")
                            )
                        }
                    }
                }

                when (postsState) {
                    is UiState.Loading -> {
                        if (!isDisguisedAdminForViewer) {
                            item(key = "posts_loading") {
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
                    }

                    is UiState.Error -> {
                        if (!isDisguisedAdminForViewer) {
                            item(key = "posts_error") {
                                com.example.ui.components.VoxChatBlockRow {
                                    Text(
                                        text = (postsState as UiState.Error).message,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Success -> {
                        if (selectedProfileTab == 1) {
                            // PHOTOS GALLERY TAB (2-column grid with blurred locked photos + pay to unlock)
                            if (displayedPhotoPosts.isEmpty()) {
                                item(key = "photos_empty") {
                                    com.example.ui.components.VoxChatBlockRow {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Text(
                                                text = "No photos yet",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "Photos posted by ${displayedName.takeIf { it != "User Profile" } ?: "this user"} will appear in this gallery.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                val photoRows = displayedPhotoPosts.chunked(2)
                                items(photoRows, key = { row -> "photo_row_${row.first().id}" }) { rowPosts ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowPosts.forEach { photoPost ->
                                            UserProfilePhotoGridTile(
                                                post = photoPost,
                                                onClick = {
                                                    fullScreenPhotoBase64 = photoPost.imageBase64
                                                    fullScreenPhotoPost = photoPost
                                                },
                                                onLongClickReport = if (photoPost.authorId != viewModel.currentUserId && onReportContent != null) {
                                                    {
                                                        reportTarget = ReportContentTarget(
                                                            post = photoPost,
                                                            contentTypeLabel = "Picture"
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowPosts.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else if (displayedPosts.isEmpty()) {
                            item(key = "posts_empty") {
                                com.example.ui.components.VoxChatBlockRow {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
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
                                            text = stringResource(R.string.empty_other_posts_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(displayedPosts, key = { it.id }) { post ->
                                val unlocked = post.isUnlockedFor(
                                    uid = viewModel.currentUserId,
                                    subscribedCreatorIds = subscribedCreatorIds,
                                    viewerIsAdultVerified = viewerIsAdultVerified
                                )
                                ProfilePostCard(
                                    post = post,
                                    currentUserId = viewModel.currentUserId,
                                    canDelete = post.authorId == viewModel.currentUserId || staffCapabilities.isStaff,
                                    latestAuthorPhotoBase64 = displayedPhoto,
                                    isUnlocked = unlocked,
                                    viewerIsAdultVerified = viewerIsAdultVerified,
                                    isProcessingUnlock = isProcessingWallet,
                                    edgeToEdge = true,
                                    onAuthorClick = null,
                                    onOriginalAuthorClick = onOpenUserProfile,
                                    onRequestAgeVerification = onRequestAgeVerification,
                                    onUnlockPost = {
                                        if (!viewerIsAdultVerified) {
                                            onRequestAgeVerification()
                                        } else {
                                            onUnlockPost(post) {
                                                buyPointsNeededCount = 2
                                                showBuyPointsDialog = true
                                            }
                                        }
                                    },
                                    onSubscribeCreator = {
                                        if (!viewerIsAdultVerified) {
                                            onRequestAgeVerification()
                                        } else {
                                            onSubscribeCreator(post.authorId, post.authorName)
                                        }
                                    },
                                    onBoostPost = if (post.authorId == viewModel.currentUserId) {
                                        {
                                            onBoostPost(post) {
                                                buyPointsNeededCount = 5
                                                showBuyPointsDialog = true
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    onOpenComments = { activeCommentsPost = post },
                                    onSharePost = { activeSharePost = post },
                                    onToggleReaction = { emoji -> viewModel.togglePostReaction(post, emoji) },
                                    onLongPressReaction = { emoji, uids -> reactionUsersTarget = emoji to uids },
                                    isStaffFreePerks = staffCapabilities.isStaff,
                                    onToggleLike = { viewModel.toggleLikePost(post) },
                                    canEdit = post.authorId == viewModel.currentUserId,
                                    onEdit = { editingPost = post },
                                    onDelete = { viewModel.deletePost(post) },
                                    onReportPost = if (post.authorId != viewModel.currentUserId && onReportContent != null) {
                                        { reportedPost ->
                                            reportTarget = ReportContentTarget(
                                                post = reportedPost,
                                                contentTypeLabel = "Post"
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onReportPhoto = if (post.authorId != viewModel.currentUserId && onReportContent != null) {
                                        { reportedPost ->
                                            reportTarget = ReportContentTarget(
                                                post = reportedPost,
                                                contentTypeLabel = "Picture"
                                            )
                                        }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "user_profile_bottom_spacer") {
                    Spacer(modifier = Modifier.height(36.dp))
                }
            }
        }
        }

        TopSnackbarOverlay(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showFullAvatar && !isDisguisedAdminForViewer && displayedPhoto.isNotBlank()) {
        FullScreenPhotoDialog(
            photoBase64 = displayedPhoto,
            contentDescription = "$displayedName profile picture",
            onDismiss = { showFullAvatar = false }
        )
    }

    if (showBuyPointsDialog) {
        AlertDialog(
            onDismissRequest = { showBuyPointsDialog = false },
            title = { Text("Need More Points") },
            text = {
                val neededMsg = if (buyPointsNeededCount >= UserProfile.PRO_GIFT_POINTS.toInt()) {
                    "You currently have $myPointsBalance pts. Gifting a 1-Month VOX Pro Pass costs ${UserProfile.PRO_GIFT_POINTS} points. Earn points via streaks, referrals, or creator rewards — or buy points in Profile Settings."
                } else {
                    "You currently have $myPointsBalance pts. Boosting a post to the top of Discovery costs 5 points (\$5) for 24 hours. Buy points in Profile Settings."
                }
                Text(neededMsg)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBuyPointsDialog = false
                        onOpenBuyPoints()
                    },
                    modifier = Modifier.testTag("dialog_go_buy_points")
                ) {
                    Text("Buy Points")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBuyPointsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    activeCommentsPost?.let { post ->
        val commentsFlow = remember(post.id) { onObservePostComments(post.id) }
        PostCommentsDialog(
            post = post,
            commentsFlow = commentsFlow,
            currentUserId = viewModel.currentUserId,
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
                viewModel.updatePost(postToEdit, newText, newImageBase64) {
                    editingPost = null
                }
            },
            onDelete = { viewModel.deletePost(postToEdit) },
            onDismiss = { editingPost = null }
        )
    }

    reactionUsersTarget?.let { (emoji, uids) ->
        val directoryByUid = remember(directoryEntries, entry) {
            buildMap {
                directoryEntries.forEach { put(it.userId, it) }
                entry?.let { put(it.userId, it) }
            }
        }
        val reactors = remember(emoji, uids, directoryByUid, viewerProfile) {
            com.example.ui.components.resolveReactionReactors(
                userIds = uids,
                currentUserId = viewModel.currentUserId,
                myProfile = viewerProfile,
                directoryByUid = directoryByUid
            )
        }
        com.example.ui.components.ReactionUsersDialog(
            emoji = emoji,
            reactors = reactors,
            currentUserId = viewModel.currentUserId,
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

    fullScreenPhotoBase64?.let { photo ->
        val livePhotoPost = fullScreenPhotoPost?.let { target ->
            posts.firstOrNull { it.id == target.id } ?: target
        }
        FullScreenPhotoDialog(
            photoBase64 = photo,
            contentDescription = "Photo by ${entry?.displayName ?: "user"}",
            viewCount = livePhotoPost?.viewCount,
            onReportPhoto = livePhotoPost?.takeIf {
                it.authorId != viewModel.currentUserId && onReportContent != null
            }?.let { photoPost ->
                {
                    fullScreenPhotoBase64 = null
                    fullScreenPhotoPost = null
                    reportTarget = ReportContentTarget(
                        post = photoPost,
                        contentTypeLabel = "Picture"
                    )
                }
            },
            onDismiss = {
                fullScreenPhotoBase64 = null
                fullScreenPhotoPost = null
            }
        )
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

    if (showSendToSupportDialog && entry != null && staffCapabilities.isAdmin && !isSelf) {
        val eligibleSupportMembers = remember(supportStaffMembers, entry.userId) {
            supportStaffMembers
                .filter { it.userId != entry.userId && it.tierEnum().isStaff() }
                .sortedWith(
                    compareByDescending<DirectoryEntry> { it.tierEnum() == StaffTier.SUPPORT }
                        .thenByDescending { it.isCurrentlyOnline(nowMillis) }
                        .thenBy { it.displayName.lowercase() }
                )
        }
        var selectedSupportId by remember(eligibleSupportMembers) {
            mutableStateOf(eligibleSupportMembers.firstOrNull()?.userId.orEmpty())
        }
        var supportReason by remember { mutableStateOf("") }
        var isSendingSupportHandoff by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSendingSupportHandoff) showSendToSupportDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Send to Support Chat",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Connect ${entry.displayName} directly to a Support member's private chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (eligibleSupportMembers.isEmpty()) {
                        Text(
                            text = "No Support or Admin members are available right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(eligibleSupportMembers, key = { "support_pick_${it.userId}" }) { staff ->
                                val isSelected = selectedSupportId == staff.userId
                                val staffOnline = staff.isCurrentlyOnline(nowMillis)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedSupportId = staff.userId }
                                        .testTag("admin_pick_support_${staff.userId}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PresenceStatusDot(
                                            status = if (staffOnline) PresenceStatus.ONLINE else PresenceStatus.OFFLINE
                                        )
                                        Text(
                                            text = staff.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = usernameColor(staff.tierEnum(), isPro = staff.isProActive(), userId = staff.userId),
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StaffTierBadge(tier = staff.tierEnum())
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = supportReason,
                        onValueChange = { supportReason = it.take(180) },
                        label = { Text("Note / Topic (optional)") },
                        placeholder = { Text("e.g., Account help or moderation review") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_support_handoff_reason_input")
                    )
                }
            },
            confirmButton = {
                val chosenSupport = eligibleSupportMembers.firstOrNull { it.userId == selectedSupportId }
                Button(
                    onClick = {
                        if (chosenSupport != null) {
                            isSendingSupportHandoff = true
                            onAdminSendToSupportChat(entry, chosenSupport, supportReason) {
                                isSendingSupportHandoff = false
                                showSendToSupportDialog = false
                            }
                        }
                    },
                    enabled = chosenSupport != null && !isSendingSupportHandoff,
                    modifier = Modifier.testTag("admin_confirm_send_to_support_button")
                ) {
                    Text(if (isSendingSupportHandoff) "Sending…" else "Send Now")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSendToSupportDialog = false },
                    enabled = !isSendingSupportHandoff
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showGiftProDialog && entry != null && !isSelf) {
        var giftNote by remember { mutableStateOf("") }
        var isSendingGift by remember { mutableStateOf(false) }
        val recipientHasPro = entry.effectiveProTier(nowMillis) == ProTier.PRO

        AlertDialog(
            onDismissRequest = { if (!isSendingGift) showGiftProDialog = false },
            modifier = Modifier.testTag("user_profile_gift_pro_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = "Gift VOX Pro Pass",
                    tint = ModAmber,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Gift 1-Month VOX Pro",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (recipientHasPro) {
                            "Spend ${UserProfile.PRO_GIFT_POINTS} points to add +30 extra days of VOX Pro to $displayedName's membership. Your balance: $myPointsBalance pts."
                        } else {
                            "Spend ${UserProfile.PRO_GIFT_POINTS} points to gift a 1-Month VOX Pro Pass to $displayedName. Your balance: $myPointsBalance pts."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = giftNote,
                        onValueChange = { giftNote = it.take(80) },
                        label = { Text("Appreciation note (optional)") },
                        placeholder = { Text("e.g. Thanks for hosting awesome rooms!") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_profile_gift_pro_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSendingGift = true
                        onGiftProPass(
                            entry.userId,
                            displayedName.ifBlank { "Friend" },
                            giftNote.trim(),
                            {
                                isSendingGift = false
                                showGiftProDialog = false
                                buyPointsNeededCount = UserProfile.PRO_GIFT_POINTS.toInt()
                                showBuyPointsDialog = true
                            },
                            {
                                isSendingGift = false
                                showGiftProDialog = false
                            }
                        )
                    },
                    enabled = !isSendingGift && !isProcessingWallet,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ModAmber,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.testTag("user_profile_confirm_gift_pro_button")
                ) {
                    Text(if (isSendingGift) "Sending…" else "Gift Pro · ${UserProfile.PRO_GIFT_POINTS} pts")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showGiftProDialog = false },
                    enabled = !isSendingGift
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (!isDisguisedAdminForViewer) {
        activeConnectionsPopup?.let { mode ->
            val isFollowersMode = mode == "FOLLOWERS"
            val targetName = entry?.effectiveDisplayName()?.ifBlank { "This user" } ?: "This user"
            val connectionUserIds = remember(mode, followers, following) {
                if (isFollowersMode) {
                    followers.map { it.followerId }
                } else {
                    following.map { it.followingId }
                }
            }
            val resolvedItems = remember(connectionUserIds, directoryEntries, staffCapabilities.isStaff, nowMillis) {
                resolveConnectionItemsFromUserIds(
                    userIds = connectionUserIds,
                    directoryEntries = directoryEntries,
                    viewerIsStaff = staffCapabilities.isStaff,
                    nowMillis = nowMillis
                )
            }
            UserConnectionsListDialog(
                title = if (isFollowersMode) "$targetName's Followers (${resolvedItems.size})" else "$targetName is Following (${resolvedItems.size})",
                emptyMessage = if (isFollowersMode) {
                    "No one is following $targetName yet."
                } else {
                    "$targetName is not following anyone yet."
                },
                items = resolvedItems,
                currentUserId = viewModel.currentUserId,
                onOpenUserProfile = onOpenUserProfile,
                onDismiss = { activeConnectionsPopup = null }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfilePhotoGridTile(
    post: ProfilePost,
    onClick: () -> Unit,
    onLongClickReport: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sharpBitmap = rememberBase64ImageBitmap(post.imageBase64)
    val haptic = LocalHapticFeedback.current
    val contentViewRecorder = LocalContentViewRecorder.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    if (post.id.isNotBlank()) {
                        contentViewRecorder?.recordPostView(post.id)
                    }
                    onClick()
                },
                onLongClick = if (onLongClickReport != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClickReport()
                    }
                } else {
                    null
                }
            )
            .testTag("user_profile_photo_tile_${post.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (sharpBitmap != null) {
                Image(
                    bitmap = sharpBitmap,
                    contentDescription = "Photo by ${post.authorName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (post.likedByUserIds.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = LiveCoral,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${post.likedByUserIds.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
                ViewCountOverlayPill(
                    viewCount = post.viewCount,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    testTagValue = "user_profile_photo_views_${post.id}"
                )
            }
        }
    }
}
