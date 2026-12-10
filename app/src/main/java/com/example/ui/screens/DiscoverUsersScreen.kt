package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AgeFilterRange
import com.example.data.DirectoryEntry
import com.example.data.DmPolicy
import com.example.data.Friendship
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProfilePost
import com.example.data.Reel
import com.example.data.ReelChunk
import com.example.data.ReportCategory
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.SupportTicket
import com.example.data.SupportTicketCategory
import com.example.data.SupportTicketStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserSex
import com.example.media.PreparedReelVideo
import com.example.media.StoryViewTracker
import com.example.notifications.FriendCustomizationPrefs
import com.example.ui.components.DiscoveryPhotoGridRow
import com.example.ui.components.DiscoveryPhotoPostDialog
import com.example.ui.components.DiscoveryPhotoPreviewDialog
import com.example.ui.components.DiscoveryRecentPhotosQuotaCard
import com.example.ui.components.DiscoveryStoryCard
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.PostCommentsDialog
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.EditProfilePostDialog
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.ProfilePostCard
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.QuickCreatePostSheet
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.SharePostDialog
import com.example.ui.components.LocalMinutePackGiftController
import com.example.ui.components.MinutePackGiftTarget
import com.example.ui.components.PromoteOwnReelPickerDialog
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.TopBarSafetyShieldButton
import com.example.ui.components.computeTop10Reels
import com.example.ui.components.discoverTopReelsTabItems
import com.example.ui.components.filterAndGroupStories
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.usernameColor
import com.example.ui.navigation.NavigationBreadcrumbManager
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow

@OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)
@Composable
fun DiscoverUsersScreen(
    currentUserId: String,
    staffCapabilities: StaffCapabilities,
    directoryEntries: List<DirectoryEntry>,
    friendships: List<Friendship>,
    recentPostsState: UiState<List<ProfilePost>>,
    myPointsBalance: Long,
    subscribedCreatorIds: Set<String>,
    viewerIsAdultVerified: Boolean,
    isProcessingWallet: Boolean,
    onRequestAgeVerification: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onSendFriendRequest: (DirectoryEntry) -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onRemoveOrDeclineFriendship: (Friendship) -> Unit,
    onMessageUser: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit,
    onToggleLikePost: (ProfilePost) -> Unit,
    onTogglePostReaction: (ProfilePost, String) -> Unit = { _, _ -> },
    onDeletePost: (ProfilePost) -> Unit,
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
    blockedUserIds: Set<String> = emptySet(),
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
    myUserProfile: UserProfile? = null,
    isPublishingPost: Boolean = false,
    onCreateDiscoveryPhotoPost: (
        text: String,
        imageBase64: String,
        locked: Boolean,
        boostToTop: Boolean,
        onInsufficientPoints: () -> Unit,
        onPosted: () -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    followerCountsByUserId: Map<String, Int> = emptyMap(),
    pttUsedSecondsByUserId: Map<String, Long> = emptyMap(),
    joinedAtMillisByUserId: Map<String, Long> = emptyMap(),
    safetyBadgeCount: Int = 0,
    onOpenSafety: () -> Unit = {},
    resetToPostsToken: Int = 0,
    activeStories: List<ProfilePost> = emptyList(),
    onCreateStory: (
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        preparedVideo: PreparedReelVideo?,
        onPosted: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onLoadStoryVideoChunks: suspend (String) -> Result<List<ReelChunk>> = { Result.failure(IllegalStateException("Video unavailable")) },
    onEditPost: (ProfilePost, String, String?, () -> Unit) -> Unit = { _, _, _, _ -> },
    onQuickReplyToStoryAuthor: (
        authorUserId: String,
        authorName: String,
        authorColorHex: String,
        authorTier: StaffTier,
        storyCaptionSnippet: String,
        replyText: String,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit = { _, _, _, _, _, _, cb -> cb(false, null) },
    onReplyPostComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)? = null,
    onTogglePostCommentReaction: ((String, String, String) -> Unit)? = null,
    onReportContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)? = null,
    onLoadUserRecentPosts: (suspend (String) -> List<ProfilePost>)? = null,
    onOpenPost: ((ProfilePost) -> Unit)? = null,
    reelsState: UiState<List<Reel>> = UiState.Success(emptyList()),
    onOpenReelInFeed: (String) -> Unit = {},
    onToggleLikeReel: (Reel) -> Unit = {},
    onToggleSaveReel: (Reel) -> Unit = {},
    onBoostReel: (Reel, () -> Unit) -> Unit = { _, _ -> },
    onOpenCreateReel: () -> Unit = {},
    canNavigateBackTab: Boolean = false,
    onNavigateBackTab: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(2) } // 2=Posts (default), 7=Stories, 0=People, 3=Suggested, 4=Friends, 6=Top 10
    var selectedTop10Mode by remember { mutableIntStateOf(0) } // 0=Most Followed, 1=PTT Minutes Used, 2=Newest Users
    val subTabHistory = remember { mutableStateListOf<Int>() }
    fun selectDiscoverTab(nextTab: Int) {
        if (nextTab != selectedTab) {
            subTabHistory.add(selectedTab)
            if (subTabHistory.size > 20) subTabHistory.removeAt(0)
            selectedTab = nextTab
        }
    }
    LaunchedEffect(resetToPostsToken) {
        if (resetToPostsToken > 0) {
            subTabHistory.clear()
            selectedTab = 2
        }
    }
    LaunchedEffect(Unit) {
        StoryViewTracker.load(context)
    }
    val viewedStoryIds by StoryViewTracker.viewedIds.collectAsStateWithLifecycle()
    var viewingStoryGroupIndex by remember { mutableStateOf<Int?>(null) }
    var viewingStoryInitialSlideIndex by remember { mutableIntStateOf(0) }

    val pendingStoryResume by NavigationBreadcrumbManager.pendingStoryResume.collectAsStateWithLifecycle()
    LaunchedEffect(pendingStoryResume) {
        val resume = NavigationBreadcrumbManager.consumeStoryResumeIfMatches("discover")
        if (resume != null) {
            viewingStoryInitialSlideIndex = resume.storyIndex
            viewingStoryGroupIndex = resume.groupIndex
        }
    }
    var showAddStorySheet by remember { mutableStateOf(false) }
    var supportSubFilter by remember { mutableIntStateOf(0) } // legacy kept unused
    var showBuyPointsDialog by remember { mutableStateOf(false) }
    var buyPointsNeededCount by remember { mutableIntStateOf(2) }
    var activeCommentsPost by remember { mutableStateOf<ProfilePost?>(null) }
    var activeSharePost by remember { mutableStateOf<ProfilePost?>(null) }
    var editingPost by remember { mutableStateOf<ProfilePost?>(null) }
    var reactionUsersTarget by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var showCreateTicketDialog by remember { mutableStateOf(false) }
    var ticketTargetStaff by remember { mutableStateOf<DirectoryEntry?>(null) }
    var ticketBeingReplied by remember { mutableStateOf<SupportTicket?>(null) }
    var longPressedTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var viewingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var editingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var deletingTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var showPostDiscoveryPhotoDialog by remember { mutableStateOf(false) }
    var previewPhotoPostId by remember { mutableStateOf<String?>(null) }

    // People tab filters (Age, Sex, Online/Offline)
    var peopleSexFilter by remember { mutableStateOf<UserSex?>(null) }
    var peopleAgeFilter by remember { mutableStateOf(AgeFilterRange.ALL) }
    var peoplePresenceFilter by remember { mutableStateOf("ALL") } // "ALL", "ONLINE", "OFFLINE"
    var showPeopleFilters by remember { mutableStateOf(false) }

    // Posts tab filters (All, Friends, Male, Female)
    var postsFriendsOnly by remember { mutableStateOf(false) }
    var postsSexFilter by remember { mutableStateOf<UserSex?>(null) }

    // Recent Photos tab filters (Age, Sex)
    var photosSexFilter by remember { mutableStateOf<UserSex?>(null) }
    var photosAgeFilter by remember { mutableStateOf(AgeFilterRange.ALL) }
    var showPhotosFilters by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<ReportContentTarget?>(null) }
    var profilePeekUserId by remember { mutableStateOf<String?>(null) }
    var confirmPromoteReel by remember { mutableStateOf<Reel?>(null) }
    var showPromoteReelPicker by remember { mutableStateOf(false) }

    val hasAnyOpenOverlay = profilePeekUserId != null ||
        reportTarget != null ||
        confirmPromoteReel != null ||
        showPromoteReelPicker ||
        viewingStoryGroupIndex != null ||
        previewPhotoPostId != null ||
        reactionUsersTarget != null ||
        activeCommentsPost != null ||
        editingPost != null ||
        activeSharePost != null ||
        showAddStorySheet ||
        showPostDiscoveryPhotoDialog ||
        showBuyPointsDialog ||
        deletingTicket != null ||
        editingTicket != null ||
        viewingTicket != null ||
        longPressedTicket != null ||
        ticketBeingReplied != null ||
        showCreateTicketDialog ||
        showPeopleFilters ||
        showPhotosFilters ||
        searchOpen ||
        searchQuery.isNotEmpty()

    BackHandler(enabled = hasAnyOpenOverlay || subTabHistory.isNotEmpty() || canNavigateBackTab) {
        when {
            profilePeekUserId != null -> profilePeekUserId = null
            reportTarget != null -> reportTarget = null
            confirmPromoteReel != null -> confirmPromoteReel = null
            showPromoteReelPicker -> showPromoteReelPicker = false
            viewingStoryGroupIndex != null -> {
                viewingStoryGroupIndex = null
                viewingStoryInitialSlideIndex = 0
            }
            previewPhotoPostId != null -> previewPhotoPostId = null
            reactionUsersTarget != null -> reactionUsersTarget = null
            activeCommentsPost != null -> activeCommentsPost = null
            editingPost != null -> editingPost = null
            activeSharePost != null -> activeSharePost = null
            showAddStorySheet -> showAddStorySheet = false
            showPostDiscoveryPhotoDialog -> showPostDiscoveryPhotoDialog = false
            showBuyPointsDialog -> showBuyPointsDialog = false
            deletingTicket != null -> deletingTicket = null
            editingTicket != null -> editingTicket = null
            viewingTicket != null -> viewingTicket = null
            longPressedTicket != null -> longPressedTicket = null
            ticketBeingReplied != null -> ticketBeingReplied = null
            showCreateTicketDialog -> {
                showCreateTicketDialog = false
                ticketTargetStaff = null
            }
            showPeopleFilters -> showPeopleFilters = false
            showPhotosFilters -> showPhotosFilters = false
            searchOpen || searchQuery.isNotEmpty() -> {
                searchOpen = false
                searchQuery = ""
            }
            subTabHistory.isNotEmpty() -> {
                selectedTab = subTabHistory.removeAt(subTabHistory.lastIndex)
            }
            canNavigateBackTab -> onNavigateBackTab?.invoke()
        }
    }

    val nowMillis = rememberPresenceClockMillis()

    val normalizedDirectoryEntries = remember(directoryEntries) {
        directoryEntries
            .map { entry ->
                val resolvedUid = entry.userId.ifBlank { entry.id }
                val resolvedId = entry.id.ifBlank { resolvedUid }
                if (resolvedUid != entry.userId || resolvedId != entry.id) {
                    entry.copy(id = resolvedId, userId = resolvedUid)
                } else {
                    entry
                }
            }
            .filter { it.userId.isNotBlank() }
            .distinctBy { it.userId }
    }

    val directoryByUid = remember(normalizedDirectoryEntries) {
        normalizedDirectoryEntries.associateBy { it.userId }
    }
    val friendshipByOtherUid = remember(friendships, currentUserId) {
        friendships.associateBy { it.otherUserId(currentUserId) }
    }
    val incomingRequests = remember(friendships, currentUserId) {
        friendships.filter { it.isIncomingFor(currentUserId) }
    }
    val acceptedFriends = remember(friendships) {
        friendships.filter { it.isAccepted() }
    }
    val acceptedFriendUidSet = remember(acceptedFriends, currentUserId) {
        acceptedFriends.map { it.otherUserId(currentUserId) }.toSet()
    }
    val discoveryStoryGroups = remember(
        activeStories,
        currentUserId,
        acceptedFriendUidSet,
        directoryByUid,
        viewedStoryIds,
        staffCapabilities.isStaff,
        nowMillis,
        blockedUserIds,
        searchQuery
    ) {
        val baseGroups = filterAndGroupStories(
            stories = activeStories,
            currentUserId = currentUserId,
            acceptedFriendIds = acceptedFriendUidSet,
            directoryByUid = directoryByUid,
            viewedStoryIds = viewedStoryIds,
            viewerIsStaff = staffCapabilities.isStaff,
            nowMs = nowMillis,
            forPublicDiscovery = true,
            blockedUserIds = blockedUserIds
        )
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            baseGroups
        } else {
            baseGroups.filter { g ->
                g.authorName.contains(q, ignoreCase = true) ||
                    g.authorHandle.contains(q, ignoreCase = true) ||
                    g.stories.any { it.storyDisplayText().contains(q, ignoreCase = true) }
            }
        }
    }
    val unviewedDiscoveryStoriesCount = remember(discoveryStoryGroups) {
        discoveryStoryGroups.count { it.hasUnviewed }
    }
    val allDiscoverReels = remember(reelsState) {
        (reelsState as? UiState.Success)?.data.orEmpty()
    }
    val top10DiscoverReels = remember(allDiscoverReels, currentUserId, blockedUserIds, nowMillis, searchQuery) {
        computeTop10Reels(
            allReels = allDiscoverReels,
            currentUserId = currentUserId,
            blockedUserIds = blockedUserIds,
            nowMs = nowMillis,
            searchQuery = searchQuery
        )
    }
    val myDiscoverReels = remember(allDiscoverReels, currentUserId) {
        allDiscoverReels.filter { it.authorId == currentUserId }
    }
    val outgoingRequests = remember(friendships, currentUserId) {
        friendships.filter { it.isOutgoingFor(currentUserId) }
    }

    val browseUsers = remember(
        normalizedDirectoryEntries,
        currentUserId,
        searchQuery,
        peopleSexFilter,
        peopleAgeFilter,
        peoplePresenceFilter,
        nowMillis
    ) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { it.userId != currentUserId }
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .filter { entry ->
                peopleSexFilter == null || entry.sexEnum() == peopleSexFilter
            }
            .filter { entry ->
                peopleAgeFilter.matches(entry.effectiveAge())
            }
            .filter { entry ->
                val shown = entry.displayedStatusFor(
                    viewerIsStaff = staffCapabilities.isStaff,
                    nowMillis = nowMillis
                )
                when (peoplePresenceFilter) {
                    "ONLINE" -> shown == PresenceStatus.ONLINE || shown == PresenceStatus.IDLE
                    "OFFLINE" -> shown == PresenceStatus.OFFLINE
                    else -> true
                }
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { it.isProfileBoosted(nowMillis) }
                    .thenByDescending { it.profileBoostedUntilMillis }
                    .thenByDescending {
                        it.displayedStatusFor(viewerIsStaff = staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.ONLINE
                    }
                    .thenByDescending {
                        it.displayedStatusFor(viewerIsStaff = staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.IDLE
                    }
                    .thenByDescending { it.photoBase64.isNotBlank() }
                    .thenByDescending { it.postCount }
                    .thenBy { it.displayName.lowercase() }
            )
    }

    val suggestedFriends = remember(
        acceptedFriends,
        friendshipByOtherUid,
        directoryByUid,
        blockedUserIds,
        currentUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        val candidateToMutuals = linkedMapOf<String, MutableList<String>>()
        acceptedFriends.forEach { friend ->
            val friendId = friend.otherUserId(currentUserId)
            val friendEntry = directoryByUid[friendId] ?: return@forEach
            val friendName = friendEntry.effectiveDisplayName().ifBlank { friend.otherName(currentUserId) }
            friendEntry.acceptedFriendIds.forEach { fofId ->
                if (fofId.isNotBlank() &&
                    fofId != currentUserId &&
                    fofId !in friendshipByOtherUid.keys &&
                    fofId !in blockedUserIds
                ) {
                    val list = candidateToMutuals.getOrPut(fofId) { mutableListOf() }
                    if (friendName.isNotBlank() && friendName !in list) {
                        list.add(friendName)
                    }
                }
            }
        }
        candidateToMutuals.entries
            .mapNotNull { (candidateUid, mutualNames) ->
                val entry = directoryByUid[candidateUid] ?: return@mapNotNull null
                SuggestedFriend(entry = entry, mutualNames = mutualNames.toList())
            }
            .filter { suggestion ->
                val entry = suggestion.entry
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true)) ||
                    suggestion.mutualNames.any { it.contains(q, ignoreCase = true) }
            }
            .sortedWith(
                compareByDescending<SuggestedFriend> { it.mutualNames.size }
                    .thenBy { it.entry.effectiveDisplayName().lowercase() }
            )
    }

    val staffMembers = remember(normalizedDirectoryEntries, searchQuery, nowMillis) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { it.tierEnum() == StaffTier.ADMIN || it.tierEnum() == StaffTier.SUPPORT }
            .filter { entry ->
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareBy<DirectoryEntry> { if (it.tierEnum() == StaffTier.ADMIN) 0 else 1 }
                    .thenByDescending {
                        it.displayedStatusFor(viewerIsStaff = staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.ONLINE
                    }
                    .thenBy { it.effectiveDisplayName().lowercase() }
            )
    }

    val filteredSupportTickets = remember(supportTickets, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) supportTickets
        else supportTickets.filter { ticket ->
            ticket.subject.contains(q, ignoreCase = true) ||
                ticket.effectiveMessage().contains(q, ignoreCase = true) ||
                ticket.categoryEnum().label.contains(q, ignoreCase = true) ||
                ticket.requesterName.contains(q, ignoreCase = true) ||
                ticket.assignedStaffName.contains(q, ignoreCase = true)
        }
    }
    val openTicketCount = remember(supportTickets) {
        supportTickets.count { it.statusEnum() != SupportTicketStatus.RESOLVED }
    }

    val allRecentPosts = (recentPostsState as? UiState.Success)?.data.orEmpty()
    val filteredPosts = remember(
        allRecentPosts,
        searchQuery,
        postsFriendsOnly,
        postsSexFilter,
        acceptedFriendUidSet,
        directoryByUid
    ) {
        val q = searchQuery.trim()
        allRecentPosts
            .filter { post ->
                q.isEmpty() ||
                    post.authorName.contains(q, ignoreCase = true) ||
                    (post.authorTierEnum() != StaffTier.ADMIN && post.authorHandle.contains(q, ignoreCase = true)) ||
                    post.text.contains(q, ignoreCase = true)
            }
            .filter { post ->
                !postsFriendsOnly || post.authorId in acceptedFriendUidSet
            }
            .filter { post ->
                postsSexFilter == null || directoryByUid[post.authorId]?.sexEnum() == postsSexFilter
            }
    }

    val allRecentPhotoPosts = remember(allRecentPosts) {
        allRecentPosts
            .filter { it.imageBase64.isNotBlank() }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val filteredRecentPhotoPosts = remember(
        allRecentPhotoPosts,
        searchQuery,
        photosSexFilter,
        photosAgeFilter,
        directoryByUid
    ) {
        val q = searchQuery.trim()
        allRecentPhotoPosts
            .filter { post ->
                q.isEmpty() ||
                    post.authorName.contains(q, ignoreCase = true) ||
                    (post.authorTierEnum() != StaffTier.ADMIN && post.authorHandle.contains(q, ignoreCase = true)) ||
                    post.text.contains(q, ignoreCase = true)
            }
            .filter { post ->
                photosSexFilter == null || directoryByUid[post.authorId]?.sexEnum() == photosSexFilter
            }
            .filter { post ->
                photosAgeFilter.matches(directoryByUid[post.authorId]?.effectiveAge() ?: 0)
            }
    }
    val filteredRecentPhotoRows = remember(filteredRecentPhotoPosts) {
        filteredRecentPhotoPosts.chunked(2)
    }

    val top10FollowedUsers = remember(normalizedDirectoryEntries, followerCountsByUserId, searchQuery) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { followerCountsByUserId[it.userId] ?: 0 }
                    .thenByDescending { it.postCount }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(10)
    }

    val top10PttMinutesUsers = remember(normalizedDirectoryEntries, pttUsedSecondsByUserId, searchQuery) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    pttUsedSecondsByUserId[entry.userId] ?: entry.totalTimeSpentSec
                }
                    .thenByDescending { it.totalTimeSpentSec }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(10)
    }

    val top10NewestUsers = remember(normalizedDirectoryEntries, joinedAtMillisByUserId, searchQuery) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (entry.tierEnum() != StaffTier.ADMIN && entry.handle.contains(q, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    val joinedMs = joinedAtMillisByUserId[entry.userId] ?: 0L
                    if (joinedMs > 0L) 1 else 0
                }
                    .thenByDescending { entry ->
                        joinedAtMillisByUserId[entry.userId] ?: (entry.updatedAt?.toDate()?.time ?: 0L)
                    }
                    .thenBy { it.totalTimeSpentSec }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(10)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            // Sticky Chat-tab-style Top Header + Search + Horizontal Pill Navigation
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Discover",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (selectedTab) {
                                    0 -> "${browseUsers.size} members"
                                    1 -> "${filteredRecentPhotoPosts.size} recent photos"
                                    2 -> "${filteredPosts.size} community posts"
                                    3 -> "${suggestedFriends.size} mutual suggestions"
                                    4 -> "${acceptedFriends.size} friends"
                                    7 -> "${discoveryStoryGroups.size} active stories"
                                    8 -> "Top ${top10DiscoverReels.size} trending & promoted Reels"
                                    else -> when (selectedTop10Mode) {
                                        1 -> "Top 10 PTT minutes used"
                                        2 -> "Top 10 newest users"
                                        else -> "Top 10 most followed"
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        searchOpen = !searchOpen
                                        if (!searchOpen) searchQuery = ""
                                    },
                                    modifier = Modifier.testTag("discover_search_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = if (searchOpen) "Close search" else "Search discover",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            TopBarSafetyShieldButton(
                                badgeCount = safetyBadgeCount,
                                onClick = onOpenSafety
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = searchOpen || searchQuery.isNotEmpty(),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it.take(40) },
                            placeholder = { Text(stringResource(R.string.hint_search_discover)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search users",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 10.dp)
                                .testTag("discover_search_input")
                        )
                    }

                    // Two neat non-scrolling rows so all Discovery tabs are visible at once without horizontal scrolling
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DiscoverChatStylePill(
                                label = "Posts",
                                selected = selectedTab == 2,
                                icon = Icons.Rounded.DynamicFeed,
                                compact = true,
                                onClick = { selectDiscoverTab(2) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_tab_2")
                            )
                            DiscoverChatStylePill(
                                label = "Top Reels",
                                selected = selectedTab == 8,
                                icon = Icons.Rounded.LocalFireDepartment,
                                selectedColor = LiveCoral,
                                badgeText = if (top10DiscoverReels.isNotEmpty()) top10DiscoverReels.size.toString() else null,
                                compact = true,
                                onClick = { selectDiscoverTab(8) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_tab_top_reels")
                            )
                            DiscoverChatStylePill(
                                label = "Stories",
                                selected = selectedTab == 7,
                                icon = Icons.Rounded.AutoAwesome,
                                selectedColor = LiveCoral,
                                accentAlert = unviewedDiscoveryStoriesCount > 0,
                                compact = true,
                                onClick = { selectDiscoverTab(7) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_tab_stories")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DiscoverChatStylePill(
                                label = "People",
                                selected = selectedTab == 0,
                                icon = Icons.Rounded.People,
                                compact = true,
                                onClick = { selectDiscoverTab(0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_tab_0")
                            )
                            DiscoverChatStylePill(
                                label = "Suggested",
                                selected = selectedTab == 3,
                                icon = Icons.Rounded.PersonSearch,
                                compact = true,
                                onClick = { selectDiscoverTab(3) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_tab_3")
                            )
                            DiscoverChatStylePill(
                                label = "Friends",
                                selected = selectedTab == 4,
                                icon = Icons.Rounded.Group,
                                badgeText = if (incomingRequests.isNotEmpty()) {
                                    "+${incomingRequests.size}"
                                } else if (acceptedFriends.isNotEmpty()) {
                                    acceptedFriends.size.toString()
                                } else null,
                                accentAlert = incomingRequests.isNotEmpty(),
                                compact = true,
                                onClick = { selectDiscoverTab(4) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_tab_4")
                            )
                            DiscoverChatStylePill(
                                label = "Top 10",
                                selected = selectedTab == 6,
                                icon = Icons.Rounded.EmojiEvents,
                                selectedColor = ModAmber,
                                compact = true,
                                onClick = { selectDiscoverTab(6) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_tab_top10")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                key(selectedTab) {
                    val tabListState = rememberLazyListState()
                    LazyColumn(
                        state = tabListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = if (selectedTab == 0) 8.dp else 12.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (selectedTab == 0) 7.dp else 10.dp)
                    ) {
            when (selectedTab) {
                // TAB 0: BROWSE USERS (Filter by Age, Male, Female, Online, Offline)
                0 -> {
                    item(key = "discover_people_filters") {
                        val activePeopleFilterCount = listOf(
                            peopleSexFilter != null,
                            peopleAgeFilter != AgeFilterRange.ALL,
                            peoplePresenceFilter != "ALL"
                        ).count { it }
                        DiscoverCollapsibleFilterSection(
                            title = "Filter People (${browseUsers.size})",
                            activeFilterCount = activePeopleFilterCount,
                            expanded = showPeopleFilters,
                            onToggleExpanded = { showPeopleFilters = !showPeopleFilters },
                            onClear = {
                                peopleSexFilter = null
                                peopleAgeFilter = AgeFilterRange.ALL
                                peoplePresenceFilter = "ALL"
                            },
                            toggleTestTag = "discover_people_filters_toggle",
                            clearTestTag = "discover_people_clear_filters"
                        ) {
                            // Sex + Online/Offline Chat-style Pills
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DiscoverChatStylePill(
                                    label = "Male",
                                    selected = peopleSexFilter == UserSex.MALE,
                                    onClick = {
                                        peopleSexFilter = if (peopleSexFilter == UserSex.MALE) null else UserSex.MALE
                                    },
                                    modifier = Modifier.testTag("discover_people_filter_male")
                                )
                                DiscoverChatStylePill(
                                    label = "Female",
                                    selected = peopleSexFilter == UserSex.FEMALE,
                                    onClick = {
                                        peopleSexFilter = if (peopleSexFilter == UserSex.FEMALE) null else UserSex.FEMALE
                                    },
                                    modifier = Modifier.testTag("discover_people_filter_female")
                                )
                                DiscoverChatStylePill(
                                    label = "Online",
                                    selected = peoplePresenceFilter == "ONLINE",
                                    onClick = {
                                        peoplePresenceFilter = if (peoplePresenceFilter == "ONLINE") "ALL" else "ONLINE"
                                    },
                                    modifier = Modifier.testTag("discover_people_filter_online")
                                )
                                DiscoverChatStylePill(
                                    label = "Offline",
                                    selected = peoplePresenceFilter == "OFFLINE",
                                    onClick = {
                                        peoplePresenceFilter = if (peoplePresenceFilter == "OFFLINE") "ALL" else "OFFLINE"
                                    },
                                    modifier = Modifier.testTag("discover_people_filter_offline")
                                )
                            }

                            // Age Range Chat-style Pills
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AgeFilterRange.entries.forEach { range ->
                                    DiscoverChatStylePill(
                                        label = range.label,
                                        selected = peopleAgeFilter == range,
                                        onClick = { peopleAgeFilter = range },
                                        modifier = Modifier.testTag("discover_people_age_${range.name}")
                                    )
                                }
                            }
                        }
                    }

                    if (browseUsers.isEmpty()) {
                        item(key = "discover_people_empty") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Group,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "No matching people found",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Try adjusting your Age, Male/Female, or Online/Offline filters.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = browseUsers,
                            key = { idx, person -> "browse_${person.userId.ifBlank { person.id }}_$idx" }
                        ) { _, person ->
                            DiscoverUserCard(
                                entry = person,
                                presenceStatus = person.displayedStatusFor(
                                    viewerIsStaff = staffCapabilities.isStaff,
                                    nowMillis = nowMillis
                                ),
                                idleLastSeenText = person.idleLastSeenText(
                                    viewerIsStaff = staffCapabilities.isStaff,
                                    nowMillis = nowMillis
                                ),
                                staffTrueOnlineHiddenLabel = if (staffCapabilities.isStaff && person.isHidingTrueOnlineStatus(nowMillis)) {
                                    "True: Online (Appearing ${person.appearanceStatusEnum().label})"
                                } else null,
                                currentUserId = currentUserId,
                                friendship = friendshipByOtherUid[person.userId],
                                onClickProfile = { profilePeekUserId = person.userId },
                                onSendFriendRequest = { onSendFriendRequest(person) },
                                onAcceptFriendRequest = { f -> onAcceptFriendRequest(f) },
                                onMessageUser = {
                                    onMessageUser(
                                        person.userId,
                                        person.displayName,
                                        person.avatarColorHex,
                                        person.tierEnum()
                                    )
                                }
                            )
                        }
                    }
                }

                // TAB 1: RECENTLY ADDED MEMBER PHOTOS (Filter by Age & Sex + Free 2/week quota)
                1 -> {
                    item(key = "discover_recent_photos_quota") {
                        DiscoveryRecentPhotosQuotaCard(
                            myUserProfile = myUserProfile,
                            myStaffTier = staffCapabilities.tier,
                            isPublishingPost = isPublishingPost,
                            onPostPhotoClick = { showPostDiscoveryPhotoDialog = true },
                            onOpenBuyPoints = onOpenBuyPoints
                        )
                    }

                    item(key = "discover_recent_photos_filters") {
                        val activePhotoFilterCount = listOf(
                            photosSexFilter != null,
                            photosAgeFilter != AgeFilterRange.ALL
                        ).count { it }
                        DiscoverCollapsibleFilterSection(
                            title = "Filter Recent Photos (${filteredRecentPhotoPosts.size})",
                            activeFilterCount = activePhotoFilterCount,
                            expanded = showPhotosFilters,
                            onToggleExpanded = { showPhotosFilters = !showPhotosFilters },
                            onClear = {
                                photosSexFilter = null
                                photosAgeFilter = AgeFilterRange.ALL
                            },
                            toggleTestTag = "discover_photos_filters_toggle",
                            clearTestTag = "discover_photos_clear_filters"
                        ) {
                            // Sex Pills (Chat-style)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DiscoverChatStylePill(
                                    label = "All",
                                    selected = photosSexFilter == null,
                                    onClick = { photosSexFilter = null },
                                    modifier = Modifier.testTag("discover_photos_filter_all")
                                )
                                DiscoverChatStylePill(
                                    label = "Male",
                                    selected = photosSexFilter == UserSex.MALE,
                                    onClick = {
                                        photosSexFilter = if (photosSexFilter == UserSex.MALE) null else UserSex.MALE
                                    },
                                    modifier = Modifier.testTag("discover_photos_filter_male")
                                )
                                DiscoverChatStylePill(
                                    label = "Female",
                                    selected = photosSexFilter == UserSex.FEMALE,
                                    onClick = {
                                        photosSexFilter = if (photosSexFilter == UserSex.FEMALE) null else UserSex.FEMALE
                                    },
                                    modifier = Modifier.testTag("discover_photos_filter_female")
                                )
                            }

                            // Age Range Pills (Chat-style)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AgeFilterRange.entries.forEach { range ->
                                    DiscoverChatStylePill(
                                        label = range.label,
                                        selected = photosAgeFilter == range,
                                        onClick = { photosAgeFilter = range },
                                        modifier = Modifier.testTag("discover_photos_age_${range.name}")
                                    )
                                }
                            }
                        }
                    }

                    when (recentPostsState) {
                        is UiState.Loading -> {
                            item(key = "discover_photos_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        is UiState.Error -> {
                            item(key = "discover_photos_error") {
                                Text(
                                    text = recentPostsState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        is UiState.Success -> {
                            if (filteredRecentPhotoRows.isEmpty()) {
                                item(key = "discover_photos_empty") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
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
                                                text = "No matching recent photos",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "Tap \"Post Photo to Discovery\" above to share a photo, or adjust your Age and Sex filters.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = filteredRecentPhotoRows,
                                    key = { idx, row -> "photo_row_${idx}_${row.joinToString("_") { it.id }}" }
                                ) { _, pair ->
                                    DiscoveryPhotoGridRow(
                                        pair = pair,
                                        directoryByUid = directoryByUid,
                                        currentUserId = currentUserId,
                                        subscribedCreatorIds = subscribedCreatorIds,
                                        viewerIsAdultVerified = viewerIsAdultVerified,
                                        onSelectPost = { selected -> previewPhotoPostId = selected.id },
                                        onAuthorClick = { uid -> profilePeekUserId = uid },
                                        onReportPhoto = onReportContent?.let {
                                            { reportedPost ->
                                                reportTarget = ReportContentTarget(
                                                    post = reportedPost,
                                                    contentTypeLabel = "Picture"
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // TAB 2: COMMUNITY POSTS FEED (Always-visible filter bar: All, Friends, Male, Female)
                2 -> {
                    item(key = "discover_posts_filters") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("discover_posts_filters_bar")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Browse Posts",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${filteredPosts.size} ${if (filteredPosts.size == 1) "post" else "posts"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DiscoverChatStylePill(
                                        label = "All",
                                        selected = !postsFriendsOnly && postsSexFilter == null,
                                        onClick = {
                                            postsFriendsOnly = false
                                            postsSexFilter = null
                                        },
                                        modifier = Modifier.testTag("discover_posts_filter_all")
                                    )
                                    DiscoverChatStylePill(
                                        label = "Friends",
                                        selected = postsFriendsOnly && postsSexFilter == null,
                                        onClick = {
                                            postsFriendsOnly = true
                                            postsSexFilter = null
                                        },
                                        modifier = Modifier.testTag("discover_posts_filter_friends")
                                    )
                                    DiscoverChatStylePill(
                                        label = "Male",
                                        selected = !postsFriendsOnly && postsSexFilter == UserSex.MALE,
                                        onClick = {
                                            postsFriendsOnly = false
                                            postsSexFilter = UserSex.MALE
                                        },
                                        modifier = Modifier.testTag("discover_posts_filter_male")
                                    )
                                    DiscoverChatStylePill(
                                        label = "Female",
                                        selected = !postsFriendsOnly && postsSexFilter == UserSex.FEMALE,
                                        onClick = {
                                            postsFriendsOnly = false
                                            postsSexFilter = UserSex.FEMALE
                                        },
                                        modifier = Modifier.testTag("discover_posts_filter_female")
                                    )
                                }
                            }
                        }
                    }

                    when (recentPostsState) {
                        is UiState.Loading -> {
                            item(key = "discover_posts_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        is UiState.Error -> {
                            item(key = "discover_posts_error") {
                                Text(
                                    text = recentPostsState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        is UiState.Success -> {
                            if (filteredPosts.isEmpty()) {
                                item(key = "discover_posts_empty") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Text(
                                                text = "No matching posts yet",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "Try clearing your Friends/Male/Female filters, or visit your Profile tab to share a new post!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = filteredPosts,
                                    key = { idx, post -> "feed_${post.id}_$idx" }
                                ) { _, post ->
                                    val unlocked = post.isUnlockedFor(
                                        uid = currentUserId,
                                        subscribedCreatorIds = subscribedCreatorIds,
                                        viewerIsAdultVerified = viewerIsAdultVerified
                                    )
                                    ProfilePostCard(
                                        post = post,
                                        currentUserId = currentUserId,
                                        canDelete = post.authorId == currentUserId || staffCapabilities.isStaff,
                                        latestAuthorPhotoBase64 = directoryByUid[post.authorId]?.photoBase64,
                                        isUnlocked = unlocked,
                                        viewerIsAdultVerified = viewerIsAdultVerified,
                                        isProcessingUnlock = isProcessingWallet,
                                        onAuthorClick = { profilePeekUserId = post.authorId },
                                        onOriginalAuthorClick = { uid -> profilePeekUserId = uid },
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
                                        onBoostPost = if (post.authorId == currentUserId) {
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
                                        onToggleReaction = { emoji -> onTogglePostReaction(post, emoji) },
                                        onLongPressReaction = { emoji, uids -> reactionUsersTarget = emoji to uids },
                                        isStaffFreePerks = staffCapabilities.isStaff,
                                        onToggleLike = { onToggleLikePost(post) },
                                        canEdit = post.authorId == currentUserId,
                                        onEdit = { editingPost = post },
                                        onDelete = { onDeletePost(post) },
                                        onReportPost = if (post.authorId != currentUserId && onReportContent != null) {
                                            { reportedPost ->
                                                reportTarget = ReportContentTarget(
                                                    post = reportedPost,
                                                    contentTypeLabel = "Post"
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onReportPhoto = if (post.authorId != currentUserId && onReportContent != null) {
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
                }

                // TAB 3: SUGGESTED FRIENDS (FRIENDS OF YOUR FRIENDS)
                3 -> {
                    item(key = "discover_suggested_header") {
                        Text(
                            text = "Suggested Friends (${suggestedFriends.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (suggestedFriends.isEmpty()) {
                        item(key = "discover_suggested_empty") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Group,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "No suggested friends yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Friends of your accepted friends will appear here automatically so you can connect through mutual friends.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = suggestedFriends,
                            key = { idx, suggestion -> "suggested_${suggestion.entry.userId}_$idx" }
                        ) { _, suggestion ->
                            SuggestedFriendCard(
                                suggestion = suggestion,
                                presenceStatus = suggestion.entry.displayedStatusFor(
                                    viewerIsStaff = staffCapabilities.isStaff,
                                    nowMillis = nowMillis
                                ),
                                onClickProfile = { profilePeekUserId = suggestion.entry.userId },
                                onSendFriendRequest = { onSendFriendRequest(suggestion.entry) },
                                onMessageUser = {
                                    onMessageUser(
                                        suggestion.entry.userId,
                                        suggestion.entry.effectiveDisplayName(),
                                        suggestion.entry.avatarColorHex,
                                        suggestion.entry.tierEnum()
                                    )
                                }
                            )
                        }
                    }
                }

                // TAB 4: FRIENDS & REQUESTS
                4 -> {
                    if (incomingRequests.isNotEmpty()) {
                        item(key = "disc_in_header") {
                            Text(
                                text = "Friend Requests (${incomingRequests.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        itemsIndexed(
                            items = incomingRequests,
                            key = { idx, req -> "disc_in_${req.id}_$idx" }
                        ) { _, req ->
                            val otherId = req.otherUserId(currentUserId)
                            val entry = directoryByUid[otherId]
                            val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
                                ?: req.otherName(currentUserId).ifBlank { "Member" }
                            val name = FriendCustomizationPrefs.resolveDisplayName(context, otherId, liveName)
                            val handle = entry?.handle?.ifBlank { null } ?: req.otherHandle(currentUserId)
                            val color = entry?.avatarColorHex?.ifBlank { null } ?: req.otherColorHex(currentUserId)
                            val tier = entry?.tierEnum() ?: req.otherTier(currentUserId)
                            val photo = entry?.photoBase64.orEmpty()

                            val giftController = LocalMinutePackGiftController.current
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { profilePeekUserId = otherId },
                                        onLongClick = {
                                            if (otherId != currentUserId) {
                                                giftController?.onOpenGiftForUser(
                                                    MinutePackGiftTarget(otherId, name, handle)
                                                )
                                            }
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val presenceStatus = entry?.displayedStatusFor(
                                        viewerIsStaff = staffCapabilities.isStaff,
                                        nowMillis = nowMillis
                                    ) ?: PresenceStatus.OFFLINE
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(modifier = Modifier.size(44.dp)) {
                                            SpeakingAvatarCircle(
                                                displayName = name,
                                                colorHex = color,
                                                speakingLevel = 0f,
                                                micActive = false,
                                                size = 44.dp,
                                                photoBase64 = photo,
                                                userId = otherId
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .padding(1.5.dp)
                                            ) {
                                                PresenceStatusDot(
                                                    status = presenceStatus,
                                                    size = 8.dp,
                                                    modifier = Modifier.testTag("discover_request_presence_$otherId")
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    ),
                                                    color = usernameColor(
                                                        tier,
                                                        isPro = entry?.isProActive() == true,
                                                        userId = otherId
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                StaffTierBadge(tier = tier, userId = otherId)
                                            }
                                            Text(
                                                text = if (tier == StaffTier.ADMIN) {
                                                    "Wants to be friends"
                                                } else {
                                                    "@$handle wants to be friends"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { onRemoveOrDeclineFriendship(req) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.5f)),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Decline",
                                                tint = LiveCoral,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                "Decline",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = LiveCoral
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = { onAcceptFriendRequest(req) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Text("Accept", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "disc_friends_header") {
                        Text(
                            text = "My Friends (${acceptedFriends.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (acceptedFriends.isEmpty()) {
                        item(key = "disc_friends_empty") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "You haven't added friends yet. Switch to People to browse profiles and send friend requests!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = acceptedFriends,
                            key = { idx, friend -> "disc_fr_${friend.id}_$idx" }
                        ) { _, friend ->
                            val otherId = friend.otherUserId(currentUserId)
                            val entry = directoryByUid[otherId]
                            val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
                                ?: friend.otherName(currentUserId).ifBlank { "Member" }
                            val name = FriendCustomizationPrefs.resolveDisplayName(context, otherId, liveName)
                            val handle = entry?.handle?.ifBlank { null } ?: friend.otherHandle(currentUserId)
                            val color = entry?.avatarColorHex?.ifBlank { null } ?: friend.otherColorHex(currentUserId)
                            val tier = entry?.tierEnum() ?: friend.otherTier(currentUserId)
                            val photo = entry?.photoBase64.orEmpty()

                            val giftController = LocalMinutePackGiftController.current
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { profilePeekUserId = otherId },
                                        onLongClick = {
                                            if (otherId != currentUserId) {
                                                giftController?.onOpenGiftForUser(
                                                    MinutePackGiftTarget(otherId, name, handle)
                                                )
                                            }
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val presenceStatus = entry?.displayedStatusFor(
                                        viewerIsStaff = staffCapabilities.isStaff,
                                        nowMillis = nowMillis
                                    ) ?: PresenceStatus.OFFLINE
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(modifier = Modifier.size(44.dp)) {
                                            SpeakingAvatarCircle(
                                                displayName = name,
                                                colorHex = color,
                                                speakingLevel = 0f,
                                                micActive = false,
                                                size = 44.dp,
                                                photoBase64 = photo,
                                                userId = otherId
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .padding(1.5.dp)
                                            ) {
                                                PresenceStatusDot(
                                                    status = presenceStatus,
                                                    size = 8.dp,
                                                    modifier = Modifier.testTag("discover_friend_presence_$otherId")
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    ),
                                                    color = usernameColor(
                                                        tier,
                                                        isPro = entry?.isProActive() == true,
                                                        userId = otherId
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                StaffTierBadge(tier = tier, userId = otherId)
                                            }
                                            Text(
                                                text = if (tier == StaffTier.ADMIN) {
                                                    presenceStatus.label
                                                } else {
                                                    "@$handle · ${presenceStatus.label}"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = when (presenceStatus) {
                                                    PresenceStatus.ONLINE -> PresenceOnlineGreen
                                                    PresenceStatus.IDLE -> ModAmber
                                                    PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { onRemoveOrDeclineFriendship(friend) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonRemove,
                                                contentDescription = "Remove friend",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Remove",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = { onMessageUser(otherId, name, color, tier) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Icon(Icons.Rounded.ChatBubble, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Chat", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (outgoingRequests.isNotEmpty()) {
                        item(key = "disc_out_header") {
                            Text(
                                text = "Sent Requests (${outgoingRequests.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        itemsIndexed(
                            items = outgoingRequests,
                            key = { idx, req -> "disc_out_${req.id}_$idx" }
                        ) { _, req ->
                            val otherId = req.otherUserId(currentUserId)
                            val entry = directoryByUid[otherId]
                            val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
                                ?: req.otherName(currentUserId).ifBlank { "Member" }
                            val name = FriendCustomizationPrefs.resolveDisplayName(context, otherId, liveName)
                            val handle = entry?.handle?.ifBlank { null } ?: req.otherHandle(currentUserId)
                            val color = entry?.avatarColorHex?.ifBlank { null } ?: req.otherColorHex(currentUserId)
                            val tier = entry?.tierEnum() ?: req.otherTier(currentUserId)
                            val photo = entry?.photoBase64.orEmpty()

                            val giftController = LocalMinutePackGiftController.current
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { profilePeekUserId = otherId },
                                        onLongClick = {
                                            if (otherId != currentUserId) {
                                                giftController?.onOpenGiftForUser(
                                                    MinutePackGiftTarget(otherId, name, handle)
                                                )
                                            }
                                        }
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val presenceStatus = entry?.displayedStatusFor(
                                        viewerIsStaff = staffCapabilities.isStaff,
                                        nowMillis = nowMillis
                                    ) ?: PresenceStatus.OFFLINE
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(modifier = Modifier.size(42.dp)) {
                                            SpeakingAvatarCircle(
                                                displayName = name,
                                                colorHex = color,
                                                speakingLevel = 0f,
                                                micActive = false,
                                                size = 42.dp,
                                                photoBase64 = photo,
                                                userId = otherId
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .padding(1.5.dp)
                                            ) {
                                                PresenceStatusDot(
                                                    status = presenceStatus,
                                                    size = 8.dp,
                                                    modifier = Modifier.testTag("discover_outgoing_presence_$otherId")
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    ),
                                                    color = usernameColor(
                                                        tier,
                                                        isPro = entry?.isProActive() == true,
                                                        userId = otherId
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                StaffTierBadge(tier = tier, userId = otherId)
                                            }
                                            Text(
                                                text = if (tier == StaffTier.ADMIN) "Pending" else "@$handle · Pending",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        OutlinedButton(
                                            onClick = { onRemoveOrDeclineFriendship(req) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Text("Cancel", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 5: ADMIN / SUPPORT DIRECTORY & SUPPORT TICKETS
                5 -> {
                    val openOnlyTickets = filteredSupportTickets.filter { it.statusEnum() != SupportTicketStatus.RESOLVED }
                    val resolvedOnlyTickets = filteredSupportTickets.filter { it.statusEnum() == SupportTicketStatus.RESOLVED }
                    val displayedTickets = when (supportSubFilter) {
                        1 -> openOnlyTickets
                        2 -> resolvedOnlyTickets
                        else -> filteredSupportTickets
                    }

                    item(key = "discover_support_banner") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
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
                                        ticketTargetStaff = null
                                        showCreateTicketDialog = true
                                    },
                                    modifier = Modifier.testTag("discover_create_support_ticket_button")
                                )
                            }
                        }
                    }

                    // Compact Support sub-navigation pills (All, Open, Resolved, Staff)
                    item(key = "discover_support_subfilters") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            data class SupportFilterSpec(
                                val index: Int,
                                val label: String,
                                val count: Int,
                                val tag: String,
                                val selectedColor: Color,
                                val accentAlert: Boolean = false
                            )
                            val filterSpecs = listOf(
                                SupportFilterSpec(
                                    index = 0,
                                    label = "All",
                                    count = filteredSupportTickets.size,
                                    tag = "discover_support_filter_all",
                                    selectedColor = MaterialTheme.colorScheme.primary
                                ),
                                SupportFilterSpec(
                                    index = 1,
                                    label = "Open",
                                    count = openOnlyTickets.size,
                                    tag = "discover_support_filter_open",
                                    selectedColor = LiveCoral,
                                    accentAlert = openOnlyTickets.isNotEmpty()
                                ),
                                SupportFilterSpec(
                                    index = 2,
                                    label = "Resolved",
                                    count = resolvedOnlyTickets.size,
                                    tag = "discover_support_filter_resolved",
                                    selectedColor = MaterialTheme.colorScheme.primary
                                ),
                                SupportFilterSpec(
                                    index = 3,
                                    label = "Staff",
                                    count = staffMembers.size,
                                    tag = "discover_support_filter_staff",
                                    selectedColor = MaterialTheme.colorScheme.primary
                                )
                            )
                            filterSpecs.forEach { spec ->
                                val isSelected = supportSubFilter == spec.index
                                val onSelectedColor = spec.selectedColor.contrastingForeground()
                                val bgColor = when {
                                    isSelected -> spec.selectedColor
                                    spec.accentAlert -> spec.selectedColor.copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val fgColor = when {
                                    isSelected -> onSelectedColor
                                    spec.accentAlert -> spec.selectedColor
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val borderColor = when {
                                    isSelected -> spec.selectedColor
                                    spec.accentAlert -> spec.selectedColor.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(bgColor)
                                        .border(1.dp, borderColor, RoundedCornerShape(999.dp))
                                        .clickable { supportSubFilter = spec.index }
                                        .padding(horizontal = 4.dp)
                                        .testTag(spec.tag)
                                ) {
                                    Text(
                                        text = spec.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected || spec.accentAlert) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = fgColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (spec.count > 0) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    when {
                                                        isSelected -> onSelectedColor.copy(alpha = 0.22f)
                                                        spec.accentAlert -> spec.selectedColor
                                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                                    }
                                                )
                                                .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                        ) {
                                            Text(
                                                text = spec.count.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = when {
                                                    isSelected || spec.accentAlert -> onSelectedColor
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (supportSubFilter == 3) {
                        if (staffMembers.isEmpty()) {
                            item(key = "discover_staff_empty") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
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
                            itemsIndexed(
                                items = staffMembers,
                                key = { idx, member -> "staff_${member.userId}_$idx" }
                            ) { _, member ->
                                SupportStaffMemberCard(
                                    entry = member,
                                    presenceStatus = member.displayedStatusFor(
                                        viewerIsStaff = staffCapabilities.isStaff,
                                        nowMillis = nowMillis
                                    ),
                                    isSelf = member.userId == currentUserId,
                                    onClickProfile = { profilePeekUserId = member.userId },
                                    onMessageStaff = {
                                        onMessageUser(
                                            member.userId,
                                            member.displayName,
                                            member.avatarColorHex,
                                            member.tierEnum()
                                        )
                                    },
                                    onOpenTicketWithStaff = {
                                        ticketTargetStaff = member
                                        showCreateTicketDialog = true
                                    }
                                )
                            }
                        }
                    } else {
                        if (displayedTickets.isEmpty()) {
                            item(key = "discover_tickets_empty") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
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
                            itemsIndexed(
                                items = displayedTickets,
                                key = { idx, ticket -> "ticket_${ticket.id}_$idx" }
                            ) { _, ticket ->
                                SupportTicketCard(
                                    ticket = ticket,
                                    currentUserId = currentUserId,
                                    isStaff = staffCapabilities.isStaff,
                                    onViewTicket = { viewingTicket = ticket },
                                    onLongPressTicket = { longPressedTicket = ticket },
                                    onReplyTicket = { ticketBeingReplied = ticket },
                                    onCloseTicket = { onCloseSupportTicket(ticket.id) }
                                )
                            }
                        }
                    }
                }

                // TAB 6: TOP 10 LEADERBOARDS (Most Followed, PTT Minutes Used, Newest Users)
                6 -> {
                    val activeTop10Users = when (selectedTop10Mode) {
                        1 -> top10PttMinutesUsers
                        2 -> top10NewestUsers
                        else -> top10FollowedUsers
                    }
                    val top10Accent = when (selectedTop10Mode) {
                        1 -> VoiceCyan
                        2 -> SafetyEmerald
                        else -> ModAmber
                    }
                    val top10BannerIcon = when (selectedTop10Mode) {
                        1 -> Icons.Rounded.Mic
                        2 -> Icons.Rounded.PersonAdd
                        else -> Icons.Rounded.EmojiEvents
                    }
                    val top10BannerTitle = when (selectedTop10Mode) {
                        1 -> "Top 10 PTT Minutes Used"
                        2 -> "Top 10 Newest Users"
                        else -> "Top 10 Most Followed"
                    }
                    val top10BannerSubtitle = when (selectedTop10Mode) {
                        1 -> "Members ranked by Push-to-Talk minutes used on VOX."
                        2 -> "Most recently joined members across VOX."
                        else -> "Members ranked live by total followers across VOX."
                    }

                    item(key = "discover_top10_mode_buttons") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DiscoverChatStylePill(
                                label = "Followed",
                                selected = selectedTop10Mode == 0,
                                icon = Icons.Rounded.Group,
                                selectedColor = ModAmber,
                                compact = true,
                                onClick = { selectedTop10Mode = 0 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_top10_btn_followed")
                            )
                            DiscoverChatStylePill(
                                label = "PTT Time",
                                selected = selectedTop10Mode == 1,
                                icon = Icons.Rounded.Mic,
                                selectedColor = VoiceCyan,
                                compact = true,
                                onClick = { selectedTop10Mode = 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_top10_btn_ptt")
                            )
                            DiscoverChatStylePill(
                                label = "Newest",
                                selected = selectedTop10Mode == 2,
                                icon = Icons.Rounded.PersonAdd,
                                selectedColor = SafetyEmerald,
                                compact = true,
                                onClick = { selectedTop10Mode = 2 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("discover_top10_btn_newest")
                            )
                        }
                    }

                    item(key = "discover_top10_header") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = top10Accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, top10Accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("discover_top10_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = top10Accent,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = top10BannerIcon,
                                            contentDescription = top10BannerTitle,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = top10BannerTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = top10BannerSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (activeTop10Users.isEmpty()) {
                        item(key = "discover_top10_empty") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No members found yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = activeTop10Users,
                            key = { idx, entry -> "top10_${selectedTop10Mode}_${entry.userId}_$idx" }
                        ) { index, entry ->
                            val rank = index + 1
                            val followerCount = followerCountsByUserId[entry.userId] ?: 0
                            val hasExactPtt = pttUsedSecondsByUserId.containsKey(entry.userId)
                            val pttSeconds = pttUsedSecondsByUserId[entry.userId] ?: entry.totalTimeSpentSec
                            val pttTotalMin = (pttSeconds / 60L).coerceAtLeast(0L)
                            val pttMetricLabel = when {
                                pttSeconds <= 0L -> if (hasExactPtt) "0m PTT" else "0m"
                                pttTotalMin == 0L -> if (hasExactPtt) "<1m PTT" else "<1m"
                                pttTotalMin >= 60L -> {
                                    val hrs = pttTotalMin / 60L
                                    val rem = pttTotalMin % 60L
                                    val base = if (rem > 0L) "${hrs}h ${rem}m" else "${hrs}h"
                                    if (hasExactPtt) "$base PTT" else "$base active"
                                }
                                else -> if (hasExactPtt) "${pttTotalMin}m PTT" else "${pttTotalMin}m active"
                            }
                            val joinedMs = joinedAtMillisByUserId[entry.userId] ?: 0L
                            val newestMetricLabel = remember(joinedMs, entry.updatedAt) {
                                val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                                when {
                                    joinedMs > 0L -> "Joined ${fmt.format(Date(joinedMs))}"
                                    entry.updatedAt != null -> "Active ${fmt.format(entry.updatedAt.toDate())}"
                                    else -> "New member"
                                }
                            }
                            val metricIcon = when (selectedTop10Mode) {
                                1 -> Icons.Rounded.Mic
                                2 -> Icons.Rounded.PersonAdd
                                else -> Icons.Rounded.Group
                            }
                            val metricText = when (selectedTop10Mode) {
                                1 -> pttMetricLabel
                                2 -> newestMetricLabel
                                else -> if (followerCount == 1) "1 follower" else "$followerCount followers"
                            }
                            val tier = entry.tierEnum()
                            val presenceStatus = entry.displayedStatusFor(
                                viewerIsStaff = staffCapabilities.isStaff,
                                nowMillis = nowMillis
                            )
                            val rankBadgeColor = when (rank) {
                                1 -> Color(0xFFD97706) // Gold
                                2 -> Color(0xFF64748B) // Silver
                                3 -> Color(0xFFB45309) // Bronze
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val giftController = LocalMinutePackGiftController.current
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (rank <= 3) 1.5.dp else 1.dp,
                                    color = if (rank <= 3) rankBadgeColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { profilePeekUserId = entry.userId },
                                        onLongClick = {
                                            if (entry.userId != currentUserId) {
                                                giftController?.onOpenGiftForUser(
                                                    MinutePackGiftTarget(
                                                        userId = entry.userId,
                                                        displayName = entry.effectiveDisplayName(),
                                                        handle = entry.handle
                                                    )
                                                )
                                            }
                                        }
                                    )
                                    .testTag("discover_top10_card_$rank")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Avatar with overlaid rank pill (#1..#10) & presence dot so usernames
                                    // keep generous horizontal width even when the Side Rail layout is active.
                                    Box(
                                        modifier = Modifier.size(50.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SpeakingAvatarCircle(
                                            displayName = entry.effectiveDisplayName(),
                                            colorHex = entry.avatarColorHex,
                                            speakingLevel = 0f,
                                            micActive = false,
                                            size = 44.dp,
                                            photoBase64 = entry.photoBase64,
                                            userId = entry.userId
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = rankBadgeColor,
                                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .height(20.dp)
                                                .widthIn(min = 22.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            ) {
                                                Text(
                                                    text = "#$rank",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surface)
                                                .padding(2.dp)
                                        ) {
                                            PresenceStatusDot(
                                                status = presenceStatus,
                                                size = 9.dp,
                                                modifier = Modifier.testTag("discover_top10_presence_${entry.userId}")
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = entry.effectiveDisplayName(),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("discover_top10_name_${entry.userId}")
                                        )
                                        val handleLine = buildList {
                                            if (tier != StaffTier.ADMIN && entry.handle.isNotBlank()) {
                                                add("@${entry.handle}")
                                            }
                                            if (entry.userId == currentUserId) {
                                                add("You")
                                            }
                                        }.joinToString(" · ")
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            StaffTierBadge(tier = tier, userId = entry.userId)
                                            if (handleLine.isNotBlank()) {
                                                Text(
                                                    text = handleLine,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = rankBadgeColor.copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = metricIcon,
                                                    contentDescription = null,
                                                    tint = rankBadgeColor,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = metricText,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    ),
                                                    color = rankBadgeColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    if (entry.userId != currentUserId) {
                                        Surface(
                                            onClick = {
                                                onMessageUser(
                                                    entry.userId,
                                                    entry.displayName,
                                                    entry.avatarColorHex,
                                                    tier
                                                )
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .testTag("discover_top10_chat_${entry.userId}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ChatBubble,
                                                    contentDescription = "Chat with ${entry.effectiveDisplayName()}",
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                7 -> {
                    item(key = "discover_stories_header") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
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
                                    color = LiveCoral.copy(alpha = 0.14f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Discover Stories",
                                            tint = LiveCoral,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Discover Stories",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Online & unviewed Stories appear first · Auto-delete after 24h",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showAddStorySheet = true },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("discover_add_story_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add Story",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Add Story",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    if (myUserProfile?.storyFriendsOnly == true) {
                        item(key = "discover_stories_privacy_notice") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ModAmber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Friends only story privacy",
                                        tint = ModAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Your Stories are set to Friends Only in Settings, so they stay private on Chats and never appear in public Discovery.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (discoveryStoryGroups.isEmpty()) {
                        item(key = "discover_stories_empty") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "No public stories",
                                        tint = LiveCoral,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "No Stories match \"$searchQuery\"" else "No public Stories right now",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Post a photo, text card, or short video clip so new people can discover your profile. Stories auto-delete after 24 hours.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { showAddStorySheet = true },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = LiveCoral),
                                        modifier = Modifier.testTag("discover_empty_add_story_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share Your Story", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        val storyRows = discoveryStoryGroups.chunked(2)
                        itemsIndexed(
                            items = storyRows,
                            key = { rowIdx, row ->
                                "discover_story_row_${rowIdx}_${row.joinToString("_") { it.authorId }}"
                            }
                        ) { rowIdx, rowGroups ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowGroups.forEachIndexed { colIdx, group ->
                                    val flatIndex = rowIdx * 2 + colIdx
                                    DiscoveryStoryCard(
                                        group = group,
                                        isMine = group.authorId == currentUserId,
                                        onOpenStory = { viewingStoryGroupIndex = flatIndex },
                                        onOpenProfile = { profilePeekUserId = group.authorId },
                                        onMessageAuthor = {
                                            onMessageUser(
                                                group.authorId,
                                                group.authorName,
                                                group.authorColorHex,
                                                group.authorTier
                                            )
                                        },
                                        onReportStory = if (group.authorId != currentUserId && onReportContent != null) {
                                            { reportedStory ->
                                                reportTarget = ReportContentTarget(
                                                    post = reportedStory,
                                                    contentTypeLabel = "Story"
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowGroups.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                8 -> {
                    discoverTopReelsTabItems(
                        reelsState = reelsState,
                        top10Reels = top10DiscoverReels,
                        myReels = myDiscoverReels,
                        currentUserId = currentUserId,
                        nowMillis = nowMillis,
                        isStaff = staffCapabilities.isStaff,
                        onOpenReelInFeed = onOpenReelInFeed,
                        onToggleLikeReel = onToggleLikeReel,
                        onToggleSaveReel = onToggleSaveReel,
                        onRequestPromoteReel = { reel -> confirmPromoteReel = reel },
                        onOpenPromotePicker = { showPromoteReelPicker = true },
                        onOpenCreateReel = onOpenCreateReel,
                        onOpenUserProfile = { uid -> profilePeekUserId = uid }
                    )
                }
            }

            item(key = "discover_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
                    }
                }
            }
        }
    }

    if (showPromoteReelPicker && myDiscoverReels.isNotEmpty()) {
        PromoteOwnReelPickerDialog(
            myReels = myDiscoverReels,
            pointsBalance = myPointsBalance,
            isStaff = staffCapabilities.isStaff,
            onSelectReelToPromote = { selected ->
                showPromoteReelPicker = false
                confirmPromoteReel = selected
            },
            onDismiss = { showPromoteReelPicker = false }
        )
    }

    val promoteTarget = confirmPromoteReel
    if (promoteTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmPromoteReel = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = ModAmber,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = { Text("Promote Reel to Top 10") },
            text = {
                Text(
                    if (staffCapabilities.isStaff) {
                        "Feature your Reel in Discovery's Top 10 Reels for 24 hours? (Free Staff Perk)"
                    } else {
                        "Spend 5 points (\$5) to feature your Reel in Discovery's Top 10 Reels for 24 hours?\n\nYour current balance: $myPointsBalance pts."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = promoteTarget
                        confirmPromoteReel = null
                        onBoostReel(target) {
                            buyPointsNeededCount = Reel.BOOST_PRICE_POINTS.toInt()
                            showBuyPointsDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.Black),
                    modifier = Modifier.testTag("discover_confirm_promote_reel_btn")
                ) {
                    Text(if (staffCapabilities.isStaff) "Promote Free" else "Promote (5 pts)")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPromoteReel = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBuyPointsDialog) {
        AlertDialog(
            onDismissRequest = { showBuyPointsDialog = false },
            title = { Text("Need More Points") },
            text = {
                Text(
                    "You currently have $myPointsBalance pts. Boosting a post to the top of Discovery costs 5 points (\$5) for 24 hours. Buy points in Profile Settings."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBuyPointsDialog = false
                        onOpenBuyPoints()
                    },
                    modifier = Modifier.testTag("discover_dialog_buy_points")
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
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onAuthorClick = { uid ->
                activeCommentsPost = null
                profilePeekUserId = uid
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

    reactionUsersTarget?.let { (emoji, uids) ->
        val reactors = remember(emoji, uids, directoryByUid, myUserProfile) {
            com.example.ui.components.resolveReactionReactors(
                userIds = uids,
                currentUserId = currentUserId,
                myProfile = myUserProfile,
                directoryByUid = directoryByUid
            )
        }
        com.example.ui.components.ReactionUsersDialog(
            emoji = emoji,
            reactors = reactors,
            currentUserId = currentUserId,
            onDismiss = { reactionUsersTarget = null },
            onOpenUserProfile = { uid ->
                reactionUsersTarget = null
                profilePeekUserId = uid
            }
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

    if (showCreateTicketDialog) {
        CreateSupportTicketDialog(
            initialStaffMember = ticketTargetStaff,
            onDismiss = {
                showCreateTicketDialog = false
                ticketTargetStaff = null
            },
            onSubmit = { category, subject, details, assignedStaffId, assignedStaffName ->
                onCreateSupportTicket(
                    category,
                    subject,
                    details,
                    assignedStaffId,
                    assignedStaffName
                ) {
                    showCreateTicketDialog = false
                    ticketTargetStaff = null
                }
            }
        )
    }

    ticketBeingReplied?.let { ticket ->
        RespondSupportTicketDialog(
            ticket = ticket,
            onDismiss = { ticketBeingReplied = null },
            onSubmit = { status, response ->
                onRespondToSupportTicket(ticket.id, status, response) {
                    ticketBeingReplied = null
                }
            }
        )
    }

    longPressedTicket?.let { ticket ->
        val requesterEntry = directoryByUid[ticket.requesterId]
        val requesterName = ticket.requesterName.ifBlank { requesterEntry?.displayName ?: "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        SupportTicketLongPressMenuDialog(
            ticket = ticket,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            requesterEntry = requesterEntry,
            onViewTicket = { viewingTicket = ticket },
            onReplyTicket = { ticketBeingReplied = ticket },
            onEditTicket = { editingTicket = ticket },
            onViewUserProfile = { onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                onMessageUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDeleteTicket = { deletingTicket = ticket },
            onQuickUpdateStatus = { newStatus ->
                onRespondToSupportTicket(ticket.id, newStatus, ticket.staffResponse) {}
            },
            onDismiss = { longPressedTicket = null }
        )
    }

    viewingTicket?.let { ticket ->
        val requesterEntry = directoryByUid[ticket.requesterId]
        val requesterName = ticket.requesterName.ifBlank { requesterEntry?.displayName ?: "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        ViewSupportTicketDialog(
            ticket = ticket,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onReply = { ticketBeingReplied = ticket },
            onEdit = { editingTicket = ticket },
            onViewUserProfile = { onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                onMessageUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDismiss = { viewingTicket = null }
        )
    }

    editingTicket?.let { ticket ->
        EditSupportTicketDialog(
            ticket = ticket,
            onDismiss = { editingTicket = null },
            onSubmit = { category, subject, details ->
                onEditSupportTicket(ticket.id, category, subject, details) {
                    editingTicket = null
                }
            }
        )
    }

    deletingTicket?.let { ticket ->
        ConfirmDeleteSupportTicketDialog(
            ticket = ticket,
            isStaff = staffCapabilities.isStaff,
            onConfirm = {
                onDeleteSupportTicket(ticket) {
                    deletingTicket = null
                }
            },
            onDismiss = { deletingTicket = null }
        )
    }

    if (showPostDiscoveryPhotoDialog) {
        DiscoveryPhotoPostDialog(
            myUserProfile = myUserProfile,
            myStaffTier = staffCapabilities.tier,
            viewerIsAdultVerified = viewerIsAdultVerified,
            isPublishingPost = isPublishingPost,
            onRequestAgeVerification = onRequestAgeVerification,
            onOpenBuyPoints = onOpenBuyPoints,
            onSubmitPhotoPost = { caption, imageBase64, _, onDone ->
                onCreateDiscoveryPhotoPost(
                    caption,
                    imageBase64,
                    false,
                    false,
                    {
                        buyPointsNeededCount = 5
                        showBuyPointsDialog = true
                    },
                    onDone
                )
            },
            onDismiss = { showPostDiscoveryPhotoDialog = false }
        )
    }

    val previewPost = remember(previewPhotoPostId, allRecentPosts) {
        previewPhotoPostId?.let { id -> allRecentPosts.firstOrNull { it.id == id } }
    }
    if (previewPost != null) {
        val unlocked = previewPost.isUnlockedFor(
            uid = currentUserId,
            subscribedCreatorIds = subscribedCreatorIds,
            viewerIsAdultVerified = viewerIsAdultVerified
        )
        DiscoveryPhotoPreviewDialog(
            post = previewPost,
            currentUserId = currentUserId,
            canDelete = previewPost.authorId == currentUserId || staffCapabilities.isStaff,
            latestAuthorPhotoBase64 = directoryByUid[previewPost.authorId]?.photoBase64,
            isUnlocked = unlocked,
            viewerIsAdultVerified = viewerIsAdultVerified,
            isProcessingUnlock = isProcessingWallet,
            onAuthorClick = {
                previewPhotoPostId = null
                profilePeekUserId = previewPost.authorId
            },
            onOriginalAuthorClick = { uid ->
                previewPhotoPostId = null
                profilePeekUserId = uid
            },
            onRequestAgeVerification = onRequestAgeVerification,
            onUnlockPost = {
                if (!viewerIsAdultVerified) {
                    onRequestAgeVerification()
                } else {
                    onUnlockPost(previewPost) {
                        buyPointsNeededCount = 2
                        showBuyPointsDialog = true
                    }
                }
            },
            onSubscribeCreator = {
                if (!viewerIsAdultVerified) {
                    onRequestAgeVerification()
                } else {
                    onSubscribeCreator(previewPost.authorId, previewPost.authorName)
                }
            },
            onBoostPost = if (previewPost.authorId == currentUserId) {
                {
                    onBoostPost(previewPost) {
                        buyPointsNeededCount = 5
                        showBuyPointsDialog = true
                    }
                }
            } else null,
            onOpenComments = { activeCommentsPost = previewPost },
            onSharePost = { activeSharePost = previewPost },
            onToggleReaction = { emoji -> onTogglePostReaction(previewPost, emoji) },
            onLongPressReaction = { emoji, uids ->
                previewPhotoPostId = null
                reactionUsersTarget = emoji to uids
            },
            onToggleLike = { onToggleLikePost(previewPost) },
            canEdit = previewPost.authorId == currentUserId,
            onEdit = { editingPost = previewPost },
            onDelete = { onDeletePost(previewPost) },
            onReportPost = if (previewPost.authorId != currentUserId && onReportContent != null) {
                { reportedPost ->
                    reportTarget = ReportContentTarget(
                        post = reportedPost,
                        contentTypeLabel = "Post"
                    )
                }
            } else {
                null
            },
            onReportPhoto = if (previewPost.authorId != currentUserId && onReportContent != null) {
                { reportedPost ->
                    reportTarget = ReportContentTarget(
                        post = reportedPost,
                        contentTypeLabel = "Picture"
                    )
                }
            } else {
                null
            },
            onDismiss = { previewPhotoPostId = null }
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

    if (showAddStorySheet) {
        val addStorySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddStorySheet = false },
            sheetState = addStorySheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) }
        ) {
            QuickCreatePostSheet(
                isPublishingPost = isPublishingPost,
                viewerIsAdultVerified = viewerIsAdultVerified,
                onRequestAgeVerification = onRequestAgeVerification,
                onCreatePost = onCreateDiscoveryPhotoPost,
                onInsufficientPointsForBoost = {
                    buyPointsNeededCount = 5
                    showBuyPointsDialog = true
                },
                onDismiss = { showAddStorySheet = false },
                initialMode = QuickCreateMode.STORY,
                userProfile = myUserProfile,
                staffTier = staffCapabilities.tier,
                onCreateStory = onCreateStory
            )
        }
    }

    viewingStoryGroupIndex?.let { initialIdx ->
        if (discoveryStoryGroups.isNotEmpty()) {
            FullScreenStoryViewerDialog(
                storyGroups = discoveryStoryGroups,
                initialGroupIndex = initialIdx.coerceIn(0, discoveryStoryGroups.lastIndex),
                initialStoryIndex = viewingStoryInitialSlideIndex,
                sourceScreen = "discover",
                currentUserId = currentUserId,
                isAdmin = staffCapabilities.isAdmin,
                onReactToStory = onTogglePostReaction,
                onDeleteStory = onDeletePost,
                onMessageAuthor = { authorId, authorName, authorColor, authorTier ->
                    onMessageUser(authorId, authorName, authorColor, authorTier)
                },
                onOpenAuthorProfile = { uid ->
                    viewingStoryGroupIndex = null
                    viewingStoryInitialSlideIndex = 0
                    profilePeekUserId = uid
                },
                onDismiss = {
                    viewingStoryGroupIndex = null
                    viewingStoryInitialSlideIndex = 0
                },
                onLoadStoryVideoChunks = onLoadStoryVideoChunks,
                onEditStory = { story, encodedText ->
                    onEditPost(story, encodedText, null) {}
                },
                onLikeStory = onToggleLikePost,
                onObserveStoryComments = onObservePostComments,
                onAddStoryComment = onAddPostComment,
                onReplyStoryComment = onReplyPostComment,
                onToggleStoryCommentReaction = onTogglePostCommentReaction,
                onEditStoryComment = onEditPostComment,
                onDeleteStoryComment = onDeletePostComment,
                onQuickReplyToStory = onQuickReplyToStoryAuthor,
                onReportContent = onReportContent
            )
        } else {
            viewingStoryGroupIndex = null
            viewingStoryInitialSlideIndex = 0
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

    profilePeekUserId?.let { peekUid ->
        val peekEntry = directoryByUid[peekUid]
        val peekFriendship = friendshipByOtherUid[peekUid]
        val peekPostFallback = remember(peekUid, allRecentPosts) {
            allRecentPosts.firstOrNull { it.authorId == peekUid }
        }
        val peekStoryFallback = remember(peekUid, discoveryStoryGroups) {
            discoveryStoryGroups.firstOrNull { it.authorId == peekUid }
        }
        val isPeekingSelf = peekUid == currentUserId
        val fallbackName = peekEntry?.effectiveDisplayName()?.ifBlank { null }
            ?: (if (isPeekingSelf) myUserProfile?.effectiveDisplayName()?.ifBlank { null } else null)
            ?: peekFriendship?.otherName(currentUserId)?.ifBlank { null }
            ?: peekPostFallback?.authorName?.ifBlank { null }
            ?: peekStoryFallback?.authorName?.ifBlank { null }
            ?: "Member"
        val fallbackColor = peekEntry?.avatarColorHex?.ifBlank { null }
            ?: (if (isPeekingSelf) myUserProfile?.avatarColorHex?.ifBlank { null } else null)
            ?: peekFriendship?.otherColorHex(currentUserId)?.ifBlank { null }
            ?: peekPostFallback?.authorColorHex?.ifBlank { null }
            ?: peekStoryFallback?.authorColorHex?.ifBlank { null }
            ?: "#0088FF"
        val fallbackPhoto = peekEntry?.photoBase64?.ifBlank { null }
            ?: (if (isPeekingSelf) myUserProfile?.photoBase64?.ifBlank { null } else null)
            ?: peekPostFallback?.authorPhotoBase64?.ifBlank { null }
            ?: peekStoryFallback?.authorPhotoBase64?.ifBlank { null }
            ?: ""
        val fallbackTier = peekEntry?.tierEnum()
            ?: (if (isPeekingSelf) staffCapabilities.tier else null)
            ?: peekFriendship?.otherTier(currentUserId)
            ?: peekPostFallback?.authorTierEnum()
            ?: peekStoryFallback?.authorTier
            ?: StaffTier.USER
        ProfilePeekBottomSheet(
            targetUserId = peekUid,
            directoryEntry = peekEntry,
            fallbackDisplayName = fallbackName,
            fallbackColorHex = fallbackColor,
            fallbackPhotoBase64 = fallbackPhoto,
            fallbackTier = fallbackTier,
            currentUserId = currentUserId,
            isViewerStaff = staffCapabilities.isStaff,
            friendship = peekFriendship,
            activeStories = activeStories,
            recentPosts = allRecentPosts,
            onLoadRecentPosts = onLoadUserRecentPosts,
            onOpenPost = onOpenPost,
            showMessageButton = !isPeekingSelf,
            onWatchStory = { group ->
                profilePeekUserId = null
                val groupIdx = discoveryStoryGroups.indexOfFirst { it.authorId == group.authorId }
                if (groupIdx >= 0) {
                    viewingStoryInitialSlideIndex = 0
                    viewingStoryGroupIndex = groupIdx
                } else {
                    onOpenUserProfile(peekUid)
                }
            },
            onAddFriend = { entry -> onSendFriendRequest(entry) },
            onAcceptFriendRequest = { f -> onAcceptFriendRequest(f) },
            onMessageUser = {
                onMessageUser(peekUid, fallbackName, fallbackColor, fallbackTier)
            },
            onOpenFullProfile = { onOpenUserProfile(peekUid) },
            onDismiss = { profilePeekUserId = null }
        )
    }
}

private fun Color.contrastingForeground(): Color =
    if (this == Color.Unspecified) Color.White else if (luminance() > 0.5f) Color(0xFF0F172A) else Color.White

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DiscoverUserCard(
    entry: DirectoryEntry,
    presenceStatus: PresenceStatus,
    idleLastSeenText: String? = null,
    staffTrueOnlineHiddenLabel: String? = null,
    currentUserId: String,
    friendship: Friendship?,
    onClickProfile: () -> Unit,
    onSendFriendRequest: () -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onMessageUser: () -> Unit
) {
    val tier = entry.tierEnum()
    val isPromoted = entry.isProfileBoosted()
    val giftController = LocalMinutePackGiftController.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = if (isPromoted) 1.25.dp else 1.dp,
            color = if (isPromoted) {
                ModAmber.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClickProfile,
                onLongClick = {
                    if (entry.userId != currentUserId) {
                        giftController?.onOpenGiftForUser(
                            MinutePackGiftTarget(
                                userId = entry.userId,
                                displayName = entry.effectiveDisplayName(),
                                handle = entry.handle
                            )
                        )
                    }
                }
            )
            .testTag("discover_user_card_${entry.userId}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(42.dp)) {
                    SpeakingAvatarCircle(
                        displayName = entry.effectiveDisplayName(),
                        colorHex = entry.avatarColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        size = 42.dp,
                        photoBase64 = entry.photoBase64,
                        userId = entry.userId
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(1.5.dp)
                    ) {
                        PresenceStatusDot(
                            status = presenceStatus,
                            size = 8.dp,
                            modifier = Modifier.testTag("discover_user_presence_${entry.userId}")
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = entry.effectiveDisplayName(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isPromoted) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ModAmber.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "PROMOTED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 8.5.sp
                                    ),
                                    color = ModAmber,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        StaffTierBadge(tier = tier, userId = entry.userId)
                    }

                    val demoParts = buildList {
                        if (entry.effectiveAge() >= 18) add("${entry.effectiveAge()}")
                        if (entry.sexEnum() != UserSex.UNSPECIFIED) add(entry.sexEnum().label)
                    }
                    val metaText = buildString {
                        if (tier != StaffTier.ADMIN) {
                            append("@${entry.handle} · ")
                        }
                        append("${entry.postCount} ${if (entry.postCount == 1L) "post" else "posts"}")
                        if (demoParts.isNotEmpty()) {
                            append(" · ${demoParts.joinToString(" · ")}")
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = metaText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        when (entry.dmPolicyEnum()) {
                            DmPolicy.FRIENDS_ONLY -> {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Friends DM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            DmPolicy.PAID -> {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ModAmber.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "\$5 DM",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        ),
                                        color = ModAmber,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            DmPolicy.DISABLED -> {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "DMs Off",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            DmPolicy.OPEN -> Unit
                        }
                    }

                    if (!staffTrueOnlineHiddenLabel.isNullOrBlank()) {
                        Text(
                            text = staffTrueOnlineHiddenLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            ),
                            color = PresenceOnlineGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (presenceStatus == PresenceStatus.IDLE && !idleLastSeenText.isNullOrBlank()) {
                        Text(
                            text = "Idle · $idleLastSeenText",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp
                            ),
                            color = ModAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (entry.bio.isNotBlank()) {
                        Text(
                            text = entry.bio,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact inline action cluster
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        friendship == null -> {
                            Surface(
                                onClick = onSendFriendRequest,
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("discover_add_friend_${entry.userId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = "Add ${entry.displayName}",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        friendship.isAccepted() -> {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Friends",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Friends",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        friendship.isIncomingFor(currentUserId) -> {
                            Surface(
                                onClick = { onAcceptFriendRequest(friendship) },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Accept friend request",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Accept",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.HourglassTop,
                                        contentDescription = "Pending",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Pending",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onMessageUser,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("discover_message_${entry.userId}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = "Message ${entry.displayName}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverCollapsibleFilterSection(
    title: String,
    activeFilterCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onClear: () -> Unit,
    toggleTestTag: String,
    clearTestTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (activeFilterCount > 0) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .testTag(toggleTestTag),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Filters",
                        tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeFilterCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "$activeFilterCount active",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (activeFilterCount > 0) {
                        TextButton(
                            onClick = onClear,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(26.dp)
                                .testTag(clearTestTag)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (expanded) "Hide filters" else "Show filters",
                                tint = if (expanded) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    content()
                }
            }
        }
    }
}

