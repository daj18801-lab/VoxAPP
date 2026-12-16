package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
import com.example.data.ProfilePost
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.media.StoryViewTracker
import com.example.ui.components.LocalDisguisedAdminUserIds
import com.example.ui.components.LocalEffectiveStaffTiersByUserId
import com.example.ui.components.computeTop10Reels
import com.example.ui.components.discoverTopReelsTabItems
import com.example.ui.components.filterAndGroupStories
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.navigation.NavigationBreadcrumbManager

@Composable
fun DiscoverUsersScreen(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions
) {
    val context = LocalContext.current
    val uiState = remember { DiscoverUsersUiState() }

    LaunchedEffect(data.resetToPostsToken) {
        if (data.resetToPostsToken > 0) {
            uiState.subTabHistory.clear()
            uiState.selectedTab = 2
        }
    }
    LaunchedEffect(Unit) {
        StoryViewTracker.load(context)
    }
    val viewedStoryIds by StoryViewTracker.viewedIds.collectAsStateWithLifecycle()

    val pendingStoryResume by NavigationBreadcrumbManager.pendingStoryResume.collectAsStateWithLifecycle()
    LaunchedEffect(pendingStoryResume) {
        val resume = NavigationBreadcrumbManager.consumeStoryResumeIfMatches("discover")
        if (resume != null) {
            uiState.viewingStoryInitialSlideIndex = resume.storyIndex
            uiState.viewingStoryGroupIndex = resume.groupIndex
        }
    }

    BackHandler(
        enabled = uiState.hasAnyOpenOverlay() || uiState.subTabHistory.isNotEmpty() || data.canNavigateBackTab
    ) {
        uiState.handleBack(
            canNavigateBackTab = data.canNavigateBackTab,
            onNavigateBackTab = actions.onNavigateBackTab
        )
    }

    val nowMillis = rememberPresenceClockMillis()
    val derived = rememberDiscoverUsersDerived(
        data = data,
        uiState = uiState,
        viewedStoryIds = viewedStoryIds,
        nowMillis = nowMillis
    )

    LaunchedEffect(
        uiState.searchQuery,
        uiState.peopleSexFilter,
        uiState.peopleAgeFilter,
        uiState.peoplePresenceFilter
    ) {
        uiState.visiblePeopleCount = DISCOVER_PAGE_SIZE
    }
    LaunchedEffect(
        uiState.searchQuery,
        uiState.postsFriendsOnly,
        uiState.postsSexFilter
    ) {
        uiState.visiblePostsCount = DISCOVER_PAGE_SIZE
    }
    LaunchedEffect(uiState.searchQuery) {
        uiState.visibleStoriesCount = DISCOVER_PAGE_SIZE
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
            DiscoverUsersHeaderBar(
                data = data,
                actions = actions,
                uiState = uiState,
                derived = derived
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                key(uiState.selectedTab) {
                    val tabListState = rememberLazyListState()
                    LaunchedEffect(
                        tabListState,
                        uiState.selectedTab,
                        derived.browseUsers.size,
                        derived.filteredPosts.size,
                        derived.discoveryStoryGroups.size
                    ) {
                        snapshotFlow {
                            val layoutInfo = tabListState.layoutInfo
                            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                            val totalItems = layoutInfo.totalItemsCount
                            Triple(lastVisibleIndex, totalItems, tabListState.canScrollBackward)
                        }.collect { (lastVisibleIndex, totalItems, canScrollBackward) ->
                            if (totalItems <= 0 || lastVisibleIndex < 0) return@collect
                            val nearBottom = lastVisibleIndex >= totalItems - 2 && canScrollBackward
                            if (!nearBottom) return@collect
                            when (uiState.selectedTab) {
                                0 -> if (uiState.visiblePeopleCount < derived.browseUsers.size) {
                                    uiState.visiblePeopleCount = (uiState.visiblePeopleCount + DISCOVER_PAGE_SIZE)
                                        .coerceAtMost(derived.browseUsers.size)
                                }
                                2 -> if (uiState.visiblePostsCount < derived.filteredPosts.size) {
                                    uiState.visiblePostsCount = (uiState.visiblePostsCount + DISCOVER_PAGE_SIZE)
                                        .coerceAtMost(derived.filteredPosts.size)
                                }
                                7 -> if (uiState.visibleStoriesCount < derived.discoveryStoryGroups.size) {
                                    uiState.visibleStoriesCount = (uiState.visibleStoriesCount + DISCOVER_PAGE_SIZE)
                                        .coerceAtMost(derived.discoveryStoryGroups.size)
                                }
                            }
                        }
                    }
                    LazyColumn(
                        state = tabListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 0.dp,
                            end = 0.dp,
                            top = 0.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        when (uiState.selectedTab) {
                            0 -> discoverPeopleTabItems(data, actions, uiState, derived, nowMillis)
                            1 -> discoverRecentPhotosTabItems(data, actions, uiState, derived)
                            2 -> discoverPostsTabItems(data, actions, uiState, derived)
                            3 -> discoverSuggestedTabItems(data, actions, uiState, derived, nowMillis)
                            4 -> discoverFriendsTabItems(context, data, actions, uiState, derived, nowMillis)
                            5 -> discoverSupportTabItems(data, actions, uiState, derived, nowMillis)
                            6 -> discoverTop10TabItems(data, actions, uiState, derived, nowMillis)
                            7 -> discoverStoriesTabItems(data, actions, uiState, derived)
                            8 -> discoverTopReelsTabItems(
                                reelsState = data.reelsState,
                                top10Reels = derived.top10DiscoverReels,
                                myReels = derived.myDiscoverReels,
                                currentUserId = data.currentUserId,
                                nowMillis = nowMillis,
                                isStaff = data.staffCapabilities.isStaff,
                                onOpenReelInFeed = actions.media.onOpenReelInFeed,
                                onToggleLikeReel = actions.media.onToggleLikeReel,
                                onToggleSaveReel = actions.media.onToggleSaveReel,
                                onRequestPromoteReel = { reel -> uiState.confirmPromoteReel = reel },
                                onOpenPromotePicker = { uiState.showPromoteReelPicker = true },
                                onOpenCreateReel = actions.media.onOpenCreateReel,
                                onOpenUserProfile = { uid -> uiState.profilePeekUserId = uid }
                            )
                        }

                        item(key = "discover_bottom_spacer") {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }

    DiscoverUsersDialogsHost(
        data = data,
        actions = actions,
        uiState = uiState,
        derived = derived
    )
}

@Composable
private fun rememberDiscoverUsersDerived(
    data: DiscoverUsersData,
    uiState: DiscoverUsersUiState,
    viewedStoryIds: Set<String>,
    nowMillis: Long
): DiscoverUsersDerived {
    val searchQuery = uiState.searchQuery

    val normalizedDirectoryEntries = remember(data.directoryEntries) {
        data.directoryEntries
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
    val effectiveStaffTiers = LocalEffectiveStaffTiersByUserId.current
    val disguisedAdminIds = LocalDisguisedAdminUserIds.current

    fun isAdminOrSupportUid(uid: String, entry: DirectoryEntry? = directoryByUid[uid]): Boolean {
        if (uid.isBlank()) return false
        if (uid in disguisedAdminIds) return true
        // Only exclude via cached directory profile if the profile IS loaded AND explicitly marked Admin or Support.
        if (entry != null) {
            val rawTier = StaffTier.fromRaw(entry.staffTier)
            val resolvedTier = entry.tierEnum()
            if (rawTier == StaffTier.ADMIN || rawTier == StaffTier.SUPPORT ||
                resolvedTier == StaffTier.ADMIN || resolvedTier == StaffTier.SUPPORT
            ) {
                return true
            }
        }
        val cachedTier = effectiveStaffTiers[uid]
        if (cachedTier == StaffTier.ADMIN || cachedTier == StaffTier.SUPPORT) return true
        return false
    }

    fun isAdminOrSupportPost(post: ProfilePost): Boolean {
        // 1. Exclude if the post document itself has an explicit Admin or Support staff flag.
        val rawPostTier = StaffTier.fromRaw(post.authorTier)
        if (rawPostTier == StaffTier.ADMIN || rawPostTier == StaffTier.SUPPORT) return true
        val resolvedPostTier = post.authorTierEnum()
        if (resolvedPostTier == StaffTier.ADMIN || resolvedPostTier == StaffTier.SUPPORT) return true
        // 2. Only exclude via author cache when the author's profile is loaded AND explicitly Admin/Support
        //    (never hide a post when the author's profile is null or hasn't loaded yet).
        if (isAdminOrSupportUid(post.authorId, directoryByUid[post.authorId])) return true
        if (post.sharedFromAuthorId.isNotBlank() &&
            isAdminOrSupportUid(post.sharedFromAuthorId, directoryByUid[post.sharedFromAuthorId])
        ) {
            return true
        }
        return false
    }

    val friendshipByOtherUid = remember(data.friendships, data.currentUserId) {
        data.friendships.associateBy { it.otherUserId(data.currentUserId) }
    }
    val incomingRequests = remember(data.friendships, data.currentUserId) {
        data.friendships.filter { it.isIncomingFor(data.currentUserId) }
    }
    val acceptedFriends = remember(data.friendships) {
        data.friendships.filter { it.isAccepted() }
    }
    val acceptedFriendUidSet = remember(acceptedFriends, data.currentUserId) {
        acceptedFriends.map { it.otherUserId(data.currentUserId) }.toSet()
    }
    val outgoingRequests = remember(data.friendships, data.currentUserId) {
        data.friendships.filter { it.isOutgoingFor(data.currentUserId) }
    }

    val discoveryStoryGroups = remember(
        data.activeStories,
        data.currentUserId,
        acceptedFriendUidSet,
        directoryByUid,
        effectiveStaffTiers,
        disguisedAdminIds,
        viewedStoryIds,
        data.staffCapabilities.isStaff,
        nowMillis,
        data.blockedUserIds,
        searchQuery
    ) {
        val baseGroups = filterAndGroupStories(
            stories = data.activeStories,
            currentUserId = data.currentUserId,
            acceptedFriendIds = acceptedFriendUidSet,
            directoryByUid = directoryByUid,
            viewedStoryIds = viewedStoryIds,
            viewerIsStaff = data.staffCapabilities.isStaff,
            nowMs = nowMillis,
            forPublicDiscovery = true,
            blockedUserIds = data.blockedUserIds
        )
        val visibleGroups = baseGroups.filter { group ->
            !group.authorTier.isStaff() &&
                !isAdminOrSupportUid(group.authorId) &&
                (group.authorId == data.currentUserId || directoryByUid[group.authorId]?.hiddenFromDiscovery != true)
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) visibleGroups else visibleGroups.filter { g ->
            g.authorName.contains(q, ignoreCase = true) ||
                g.authorHandle.contains(q, ignoreCase = true) ||
                g.stories.any { it.storyDisplayText().contains(q, ignoreCase = true) }
        }
    }
    val unviewedDiscoveryStoriesCount = remember(discoveryStoryGroups) {
        discoveryStoryGroups.count { it.hasUnviewed }
    }

    val allDiscoverReels = remember(data.reelsState) {
        (data.reelsState as? UiState.Success)?.data.orEmpty()
    }
    val top10DiscoverReels = remember(
        allDiscoverReels,
        directoryByUid,
        effectiveStaffTiers,
        disguisedAdminIds,
        data.currentUserId,
        data.blockedUserIds,
        nowMillis,
        searchQuery
    ) {
        val visibleReels = allDiscoverReels.filter { reel ->
            !StaffTier.fromRaw(reel.authorTier).isStaff() &&
                !reel.authorTierEnum().isStaff() &&
                !isAdminOrSupportUid(reel.authorId) &&
                (reel.authorId == data.currentUserId || directoryByUid[reel.authorId]?.hiddenFromDiscovery != true)
        }
        computeTop10Reels(
            allReels = visibleReels,
            currentUserId = data.currentUserId,
            blockedUserIds = data.blockedUserIds,
            nowMs = nowMillis,
            searchQuery = searchQuery
        )
    }
    val myDiscoverReels = remember(allDiscoverReels, data.currentUserId) {
        allDiscoverReels.filter { it.authorId == data.currentUserId }
    }

    val browseUsers = remember(
        normalizedDirectoryEntries,
        effectiveStaffTiers,
        disguisedAdminIds,
        data.currentUserId,
        searchQuery,
        uiState.peopleSexFilter,
        uiState.peopleAgeFilter,
        uiState.peoplePresenceFilter,
        nowMillis
    ) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter {
                it.userId != data.currentUserId &&
                    !it.hiddenFromDiscovery &&
                    !isAdminOrSupportUid(it.userId, it)
            }
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    entry.handle.contains(q, ignoreCase = true) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .filter { entry -> uiState.peopleSexFilter == null || entry.sexEnum() == uiState.peopleSexFilter }
            .filter { entry -> uiState.peopleAgeFilter.matches(entry.effectiveAge()) }
            .filter { entry ->
                val shown = entry.displayedStatusFor(
                    viewerIsStaff = data.staffCapabilities.isStaff,
                    nowMillis = nowMillis
                )
                when (uiState.peoplePresenceFilter) {
                    "ONLINE" -> shown == PresenceStatus.ONLINE || shown == PresenceStatus.IDLE
                    "OFFLINE" -> shown == PresenceStatus.OFFLINE
                    else -> true
                }
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { it.isProfileBoosted(nowMillis) }
                    .thenByDescending { it.profileBoostedUntilMillis }
                    .thenByDescending {
                        it.displayedStatusFor(viewerIsStaff = data.staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.ONLINE
                    }
                    .thenByDescending {
                        it.displayedStatusFor(viewerIsStaff = data.staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.IDLE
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
        effectiveStaffTiers,
        disguisedAdminIds,
        data.blockedUserIds,
        data.currentUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        val candidateToMutuals = linkedMapOf<String, MutableList<String>>()
        acceptedFriends.forEach { friend ->
            val friendId = friend.otherUserId(data.currentUserId)
            val friendEntry = directoryByUid[friendId] ?: return@forEach
            val friendName = friendEntry.effectiveDisplayName().ifBlank { friend.otherName(data.currentUserId) }
            friendEntry.acceptedFriendIds.forEach { fofId ->
                if (fofId.isNotBlank() &&
                    fofId != data.currentUserId &&
                    fofId !in friendshipByOtherUid.keys &&
                    fofId !in data.blockedUserIds
                ) {
                    val list = candidateToMutuals.getOrPut(fofId) { mutableListOf() }
                    if (friendName.isNotBlank() && friendName !in list) list.add(friendName)
                }
            }
        }
        candidateToMutuals.entries
            .mapNotNull { (candidateUid, mutualNames) ->
                val entry = directoryByUid[candidateUid] ?: return@mapNotNull null
                if (entry.hiddenFromDiscovery || isAdminOrSupportUid(entry.userId, entry)) return@mapNotNull null
                SuggestedFriend(entry = entry, mutualNames = mutualNames.toList())
            }
            .filter { suggestion ->
                val entry = suggestion.entry
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    entry.handle.contains(q, ignoreCase = true) ||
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
            .filter { (it.tierEnum() == StaffTier.ADMIN || it.tierEnum() == StaffTier.SUPPORT) && !it.hiddenFromDiscovery }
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
                        it.displayedStatusFor(viewerIsStaff = data.staffCapabilities.isStaff, nowMillis = nowMillis) == PresenceStatus.ONLINE
                    }
                    .thenBy { it.effectiveDisplayName().lowercase() }
            )
    }

    val filteredSupportTickets = remember(data.supportTickets, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) data.supportTickets else data.supportTickets.filter { ticket ->
            ticket.subject.contains(q, ignoreCase = true) ||
                ticket.effectiveMessage().contains(q, ignoreCase = true) ||
                ticket.categoryEnum().label.contains(q, ignoreCase = true) ||
                ticket.requesterName.contains(q, ignoreCase = true) ||
                ticket.assignedStaffName.contains(q, ignoreCase = true)
        }
    }

    val rawRecentPosts = (data.recentPostsState as? UiState.Success)?.data.orEmpty()
    val allRecentPosts = remember(rawRecentPosts, directoryByUid, effectiveStaffTiers, disguisedAdminIds, nowMillis) {
        rawRecentPosts
            .filter { post -> !post.isStory() && !isAdminOrSupportPost(post) }
            .sortedWith(
                compareByDescending<ProfilePost> { it.isCurrentlyBoosted(nowMillis) }
                    .thenByDescending { if (it.isCurrentlyBoosted(nowMillis)) it.boostedAtMillis else 0L }
                    .thenByDescending { it.createdAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
            )
    }
    val filteredPosts = remember(
        allRecentPosts,
        searchQuery,
        uiState.postsFriendsOnly,
        uiState.postsSexFilter,
        acceptedFriendUidSet,
        directoryByUid,
        data.currentUserId
    ) {
        val q = searchQuery.trim()
        allRecentPosts
            .filter { post ->
                // Never hide a post when the author's profile hasn't loaded yet (null).
                val authorEntry = directoryByUid[post.authorId]
                post.authorId == data.currentUserId || authorEntry == null || !authorEntry.hiddenFromDiscovery
            }
            .filter { post ->
                q.isEmpty() ||
                    post.authorName.contains(q, ignoreCase = true) ||
                    post.authorHandle.contains(q, ignoreCase = true) ||
                    post.text.contains(q, ignoreCase = true)
            }
            .filter { post -> !uiState.postsFriendsOnly || post.authorId in acceptedFriendUidSet }
            .filter { post -> uiState.postsSexFilter == null || directoryByUid[post.authorId]?.sexEnum() == uiState.postsSexFilter }
    }

    val allRecentPhotoPosts = remember(allRecentPosts) {
        allRecentPosts
            .filter { it.imageBase64.isNotBlank() }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
    }
    val filteredRecentPhotoPosts = remember(
        allRecentPhotoPosts,
        searchQuery,
        uiState.photosSexFilter,
        uiState.photosAgeFilter,
        directoryByUid,
        data.currentUserId
    ) {
        val q = searchQuery.trim()
        allRecentPhotoPosts
            .filter { post ->
                post.authorId == data.currentUserId || directoryByUid[post.authorId]?.hiddenFromDiscovery != true
            }
            .filter { post ->
                q.isEmpty() ||
                    post.authorName.contains(q, ignoreCase = true) ||
                    post.authorHandle.contains(q, ignoreCase = true) ||
                    post.text.contains(q, ignoreCase = true)
            }
            .filter { post -> uiState.photosSexFilter == null || directoryByUid[post.authorId]?.sexEnum() == uiState.photosSexFilter }
            .filter { post -> uiState.photosAgeFilter.matches(directoryByUid[post.authorId]?.effectiveAge() ?: 0) }
    }
    val filteredRecentPhotoRows = remember(filteredRecentPhotoPosts) {
        filteredRecentPhotoPosts.chunked(2)
    }

    val top10FollowedUsers = remember(
        normalizedDirectoryEntries,
        effectiveStaffTiers,
        disguisedAdminIds,
        data.followerCountsByUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { !it.hiddenFromDiscovery && !isAdminOrSupportUid(it.userId, it) }
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    entry.handle.contains(q, ignoreCase = true) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { data.followerCountsByUserId[it.userId] ?: 0 }
                    .thenByDescending { it.postCount }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(10)
    }

    val top10PttMinutesUsers = remember(
        normalizedDirectoryEntries,
        effectiveStaffTiers,
        disguisedAdminIds,
        data.pttUsedSecondsByUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { !it.hiddenFromDiscovery && !isAdminOrSupportUid(it.userId, it) }
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    entry.handle.contains(q, ignoreCase = true) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    data.pttUsedSecondsByUserId[entry.userId] ?: entry.totalTimeSpentSec
                }
                    .thenByDescending { it.totalTimeSpentSec }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(10)
    }

    val top10NewestUsers = remember(
        normalizedDirectoryEntries,
        effectiveStaffTiers,
        disguisedAdminIds,
        data.joinedAtMillisByUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        normalizedDirectoryEntries
            .filter { !it.hiddenFromDiscovery && !isAdminOrSupportUid(it.userId, it) }
            .filter { entry ->
                q.isEmpty() ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    entry.handle.contains(q, ignoreCase = true) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    if ((data.joinedAtMillisByUserId[entry.userId] ?: 0L) > 0L) 1 else 0
                }
                    .thenByDescending { entry ->
                        data.joinedAtMillisByUserId[entry.userId] ?: (entry.updatedAt?.toDate()?.time ?: 0L)
                    }
                    .thenBy { it.totalTimeSpentSec }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(10)
    }

    return DiscoverUsersDerived(
        directoryByUid = directoryByUid,
        friendshipByOtherUid = friendshipByOtherUid,
        incomingRequests = incomingRequests,
        acceptedFriends = acceptedFriends,
        outgoingRequests = outgoingRequests,
        discoveryStoryGroups = discoveryStoryGroups,
        unviewedDiscoveryStoriesCount = unviewedDiscoveryStoriesCount,
        top10DiscoverReels = top10DiscoverReels,
        myDiscoverReels = myDiscoverReels,
        browseUsers = browseUsers,
        suggestedFriends = suggestedFriends,
        staffMembers = staffMembers,
        filteredSupportTickets = filteredSupportTickets,
        allRecentPosts = allRecentPosts,
        filteredPosts = filteredPosts,
        filteredRecentPhotoPosts = filteredRecentPhotoPosts,
        filteredRecentPhotoRows = filteredRecentPhotoRows,
        top10FollowedUsers = top10FollowedUsers,
        top10PttMinutesUsers = top10PttMinutesUsers,
        top10NewestUsers = top10NewestUsers
    )
}
