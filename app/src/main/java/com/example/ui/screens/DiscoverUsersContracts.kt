package com.example.ui.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.AgeFilterRange
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.PostComment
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
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.UserStoryGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Compact input data holder for [DiscoverUsersScreen].
 * Keeping data, actions, and media callbacks in plain Kotlin classes avoids large
 * `@Composable` parameter lists and `$default` bitmasks that can fail ART bytecode verification.
 */
data class DiscoverUsersData(
    val currentUserId: String,
    val staffCapabilities: StaffCapabilities,
    val directoryEntries: List<DirectoryEntry>,
    val friendships: List<Friendship>,
    val recentPostsState: UiState<List<ProfilePost>>,
    val myPointsBalance: Long,
    val subscribedCreatorIds: Set<String>,
    val viewerIsAdultVerified: Boolean,
    val isProcessingWallet: Boolean,
    val blockedUserIds: Set<String> = emptySet(),
    val supportTickets: List<SupportTicket> = emptyList(),
    val myUserProfile: UserProfile? = null,
    val isPublishingPost: Boolean = false,
    val followerCountsByUserId: Map<String, Int> = emptyMap(),
    val pttUsedSecondsByUserId: Map<String, Long> = emptyMap(),
    val joinedAtMillisByUserId: Map<String, Long> = emptyMap(),
    val safetyBadgeCount: Int = 0,
    val resetToPostsToken: Int = 0,
    val activeStories: List<ProfilePost> = emptyList(),
    val reelsState: UiState<List<Reel>> = UiState.Success(emptyList()),
    val canNavigateBackTab: Boolean = false,
    val friendshipsLoadedFromServer: Boolean = true
)

/**
 * Support, Stories, Discovery Photo, and Reels callbacks for [DiscoverUsersScreen].
 */
class DiscoverUsersMediaActions(
    val onCreateSupportTicket: (
        category: SupportTicketCategory,
        subject: String,
        details: String,
        assignedStaffId: String,
        assignedStaffName: String,
        onCreated: () -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    val onRespondToSupportTicket: (
        ticketId: String,
        status: SupportTicketStatus,
        staffResponse: String,
        photoBytes: ByteArray?,
        onCompleted: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    val onEditSupportTicket: (
        ticketId: String,
        category: SupportTicketCategory,
        subject: String,
        details: String,
        onUpdated: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    val onDeleteSupportTicket: (
        ticket: SupportTicket,
        onDeleted: () -> Unit
    ) -> Unit = { _, _ -> },
    val onCloseSupportTicket: (ticketId: String) -> Unit = {},
    val onCreateDiscoveryPhotoPost: (
        text: String,
        imageBase64: String,
        locked: Boolean,
        boostToTop: Boolean,
        onInsufficientPoints: () -> Unit,
        onPosted: () -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    val onCreateStory: (
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        preparedVideo: PreparedReelVideo?,
        onPosted: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    val onLoadStoryVideoChunks: suspend (String) -> Result<List<ReelChunk>> = {
        Result.failure(IllegalStateException("Video unavailable"))
    },
    val onQuickReplyToStoryAuthor: (
        authorUserId: String,
        authorName: String,
        authorColorHex: String,
        authorTier: StaffTier,
        storyCaptionSnippet: String,
        replyText: String,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit = { _, _, _, _, _, _, cb -> cb(false, null) },
    val onOpenReelInFeed: (String) -> Unit = {},
    val onToggleLikeReel: (Reel) -> Unit = {},
    val onToggleSaveReel: (Reel) -> Unit = {},
    val onBoostReel: (Reel, () -> Unit) -> Unit = { _, _ -> },
    val onOpenCreateReel: () -> Unit = {}
)

/**
 * Primary user, friendship, post, comment, and navigation callbacks for [DiscoverUsersScreen].
 */
class DiscoverUsersActions(
    val onRequestAgeVerification: () -> Unit = {},
    val onOpenUserProfile: (String) -> Unit = {},
    val onSendFriendRequest: (DirectoryEntry) -> Unit = {},
    val onAcceptFriendRequest: (Friendship) -> Unit = {},
    val onRemoveOrDeclineFriendship: (Friendship) -> Unit = {},
    val onMessageUser: (userId: String, name: String, colorHex: String, tier: StaffTier) -> Unit = { _, _, _, _ -> },
    val onToggleLikePost: (ProfilePost) -> Unit = {},
    val onTogglePostReaction: (ProfilePost, String) -> Unit = { _, _ -> },
    val onDeletePost: (ProfilePost) -> Unit = {},
    val onUnlockPost: (ProfilePost, onInsufficientPoints: () -> Unit) -> Unit = { _, _ -> },
    val onBoostPost: (ProfilePost, onInsufficientPoints: () -> Unit) -> Unit = { _, _ -> },
    val onObservePostComments: (String) -> Flow<List<PostComment>> = { emptyFlow() },
    val onAddPostComment: (ProfilePost, String, () -> Unit) -> Unit = { _, _, _ -> },
    val onEditPostComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    val onDeletePostComment: (String, String) -> Unit = { _, _ -> },
    val onSharePostToFeed: (ProfilePost, String, () -> Unit) -> Unit = { _, _, _ -> },
    val onExternalSharePost: (ProfilePost) -> Unit = {},
    val onSubscribeCreator: (creatorId: String, creatorName: String) -> Unit = { _, _ -> },
    val onOpenBuyPoints: () -> Unit = {},
    val onEditPost: (ProfilePost, String, String?, () -> Unit) -> Unit = { _, _, _, _ -> },
    val onReplyPostComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)? = null,
    val onTogglePostCommentReaction: ((String, String, String) -> Unit)? = null,
    val onReportContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)? = null,
    val onLoadUserRecentPosts: (suspend (String) -> List<ProfilePost>)? = null,
    val onOpenPost: ((ProfilePost) -> Unit)? = null,
    val onOpenSafety: () -> Unit = {},
    val onNavigateBackTab: (() -> Unit)? = null,
    val onRefreshFriendships: () -> Unit = {},
    val media: DiscoverUsersMediaActions = DiscoverUsersMediaActions()
)

internal const val DISCOVER_PAGE_SIZE = 10
internal const val DISCOVER_PEOPLE_PAGE_SIZE = 10

@Stable
internal class DiscoverUsersUiState {
    var searchOpen by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    var selectedTab by mutableIntStateOf(2) // 2=Posts (default), 8=Top Reels, 7=Stories, 0=People, 3=Suggested, 4=Friends, 6=Top 10
    var selectedTop10Mode by mutableIntStateOf(0) // 0=Most Followed, 1=PTT Minutes Used, 2=Newest Users
    val subTabHistory = mutableStateListOf<Int>()

    // Infinite-scroll pagination state for People, Posts, and Stories (10/page)
    var visiblePeopleCount by mutableIntStateOf(DISCOVER_PEOPLE_PAGE_SIZE)
    var visiblePostsCount by mutableIntStateOf(DISCOVER_PAGE_SIZE)
    var visibleStoriesCount by mutableIntStateOf(DISCOVER_PAGE_SIZE)

    var viewingStoryGroupIndex by mutableStateOf<Int?>(null)
    var viewingStoryInitialSlideIndex by mutableIntStateOf(0)
    var showAddStorySheet by mutableStateOf(false)
    var supportSubFilter by mutableIntStateOf(0)
    var showBuyPointsDialog by mutableStateOf(false)
    var buyPointsNeededCount by mutableIntStateOf(2)
    var activeCommentsPost by mutableStateOf<ProfilePost?>(null)
    var activeSharePost by mutableStateOf<ProfilePost?>(null)
    var editingPost by mutableStateOf<ProfilePost?>(null)
    var reactionUsersTarget by mutableStateOf<Pair<String, List<String>>?>(null)
    var showCreateTicketDialog by mutableStateOf(false)
    var ticketTargetStaff by mutableStateOf<DirectoryEntry?>(null)
    var ticketBeingReplied by mutableStateOf<SupportTicket?>(null)
    var longPressedTicket by mutableStateOf<SupportTicket?>(null)
    var viewingTicket by mutableStateOf<SupportTicket?>(null)
    var editingTicket by mutableStateOf<SupportTicket?>(null)
    var deletingTicket by mutableStateOf<SupportTicket?>(null)
    var showPostDiscoveryPhotoDialog by mutableStateOf(false)
    var previewPhotoPostId by mutableStateOf<String?>(null)

    // People tab filters
    var peopleSexFilter by mutableStateOf<UserSex?>(null)
    var peopleAgeFilter by mutableStateOf(AgeFilterRange.ALL)
    var peoplePresenceFilter by mutableStateOf("ALL")
    var showPeopleFilters by mutableStateOf(false)

    // Top collapsible category drawer & Posts tab filters
    var showCategoriesMenu by mutableStateOf(false)
    var postsFriendsOnly by mutableStateOf(false)
    var postsSexFilter by mutableStateOf<UserSex?>(null)
    var postsSortMode by mutableStateOf("RECENT") // RECENT, POPULAR, MOST_VIEWED
    var showMorePostFilters by mutableStateOf(false)

    // Recent Photos tab filters
    var photosSexFilter by mutableStateOf<UserSex?>(null)
    var photosAgeFilter by mutableStateOf(AgeFilterRange.ALL)
    var showPhotosFilters by mutableStateOf(false)

    var reportTarget by mutableStateOf<ReportContentTarget?>(null)
    var profilePeekUserId by mutableStateOf<String?>(null)
    var confirmPromoteReel by mutableStateOf<Reel?>(null)
    var showPromoteReelPicker by mutableStateOf(false)

    fun selectDiscoverTab(nextTab: Int) {
        if (nextTab != selectedTab) {
            subTabHistory.add(selectedTab)
            if (subTabHistory.size > 20) subTabHistory.removeAt(0)
            selectedTab = nextTab
        }
    }

    fun hasAnyOpenOverlay(): Boolean =
        profilePeekUserId != null ||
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
            showCategoriesMenu ||
            showMorePostFilters ||
            searchOpen ||
            searchQuery.isNotEmpty()

    fun handleBack(canNavigateBackTab: Boolean, onNavigateBackTab: (() -> Unit)?) {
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
            showCategoriesMenu -> showCategoriesMenu = false
            showMorePostFilters -> showMorePostFilters = false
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
}

internal data class DiscoverUsersDerived(
    val directoryByUid: Map<String, DirectoryEntry>,
    val friendshipByOtherUid: Map<String, Friendship>,
    val incomingRequests: List<Friendship>,
    val acceptedFriends: List<Friendship>,
    val filteredAcceptedFriends: List<Friendship>,
    val outgoingRequests: List<Friendship>,
    val discoveryStoryGroups: List<UserStoryGroup>,
    val unviewedDiscoveryStoriesCount: Int,
    val top10DiscoverReels: List<Reel>,
    val myDiscoverReels: List<Reel>,
    val browseUsers: List<DirectoryEntry>,
    val suggestedFriends: List<SuggestedFriend>,
    val staffMembers: List<DirectoryEntry>,
    val filteredSupportTickets: List<SupportTicket>,
    val allRecentPosts: List<ProfilePost>,
    val filteredPosts: List<ProfilePost>,
    val filteredRecentPhotoPosts: List<ProfilePost>,
    val filteredRecentPhotoRows: List<List<ProfilePost>>,
    val top10FollowedUsers: List<DirectoryEntry>,
    val top10PttMinutesUsers: List<DirectoryEntry>,
    val top10NewestUsers: List<DirectoryEntry>
)
