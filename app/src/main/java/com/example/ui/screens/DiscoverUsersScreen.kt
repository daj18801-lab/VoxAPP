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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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

    var lastHandledBrowseToken by remember { mutableIntStateOf(data.resetToPostsToken) }
    LaunchedEffect(data.resetToPostsToken) {
        if (data.resetToPostsToken != lastHandledBrowseToken) {
            lastHandledBrowseToken = data.resetToPostsToken
            uiState.showCategoriesMenu = !uiState.showCategoriesMenu
        }
    }
    LaunchedEffect(Unit) {
        StoryViewTracker.load(context)
        com.example.notifications.FriendCustomizationPrefs.ensureLoaded(context)
    }
    val viewedStoryIds by StoryViewTracker.viewedIds.collectAsStateWithLifecycle()
    val friendNicknames by com.example.notifications.FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()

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
        friendNicknames = friendNicknames,
        nowMillis = nowMillis
    )

    LaunchedEffect(
        uiState.selectedTab,
        uiState.searchQuery,
        uiState.peopleSexFilter,
        uiState.peopleAgeFilter,
        uiState.peoplePresenceFilter
    ) {
        if (uiState.selectedTab == 0) {
            uiState.visiblePeopleCount = DISCOVER_PEOPLE_PAGE_SIZE
        }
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
    LaunchedEffect(uiState.selectedTab, uiState.postsFriendsOnly) {
        if (uiState.selectedTab == 4 || (uiState.selectedTab == 2 && uiState.postsFriendsOnly)) {
            actions.onRefreshFriendships()
        }
    }

    val discoverCanvasColor = if (com.example.ui.theme.VoxTheme.colors.isDark) {
        MaterialTheme.colorScheme.background
    } else {
        com.example.ui.theme.VoxTheme.colors.subtleCardSurface
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(discoverCanvasColor),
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
                    val currentBrowseUsersSize by rememberUpdatedState(derived.browseUsers.size)
                    val currentFilteredPostsSize by rememberUpdatedState(derived.filteredPosts.size)
                    val currentStoryGroupsSize by rememberUpdatedState(derived.discoveryStoryGroups.size)
                    LaunchedEffect(
                        tabListState,
                        uiState.selectedTab,
                        uiState.searchQuery,
                        uiState.peopleSexFilter,
                        uiState.peopleAgeFilter,
                        uiState.peoplePresenceFilter,
                        uiState.postsFriendsOnly,
                        uiState.postsSexFilter
                    ) {
                        var lastLoadedAtTotalItems = -1
                        snapshotFlow {
                            val layoutInfo = tabListState.layoutInfo
                            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                            val totalItems = layoutInfo.totalItemsCount
                            DiscoverScrollProgress(
                                lastVisibleIndex = lastVisibleIndex,
                                totalItems = totalItems,
                                isScrollInProgress = tabListState.isScrollInProgress,
                                hasScrolledDown = tabListState.canScrollBackward
                            )
                        }.collect { progress ->
                            if (progress.totalItems <= 0 || progress.lastVisibleIndex < 0) return@collect
                            when (uiState.selectedTab) {
                                0 -> {
                                    // Show 10 users initially; only load 10 more once the user scrolls down
                                    // near the bottom, and prevent double-firing before layout updates.
                                    val userScrolledDown = progress.hasScrolledDown || progress.isScrollInProgress
                                    val nearBottom = progress.lastVisibleIndex >= progress.totalItems - 2
                                    if (userScrolledDown &&
                                        nearBottom &&
                                        progress.totalItems != lastLoadedAtTotalItems &&
                                        uiState.visiblePeopleCount < currentBrowseUsersSize
                                    ) {
                                        lastLoadedAtTotalItems = progress.totalItems
                                        uiState.visiblePeopleCount = (uiState.visiblePeopleCount + DISCOVER_PEOPLE_PAGE_SIZE)
                                            .coerceAtMost(currentBrowseUsersSize)
                                    }
                                }
                                2 -> {
                                    val nearBottom = progress.lastVisibleIndex >= progress.totalItems - 3
                                    if (nearBottom &&
                                        progress.totalItems != lastLoadedAtTotalItems &&
                                        uiState.visiblePostsCount < currentFilteredPostsSize
                                    ) {
                                        lastLoadedAtTotalItems = progress.totalItems
                                        uiState.visiblePostsCount = (uiState.visiblePostsCount + DISCOVER_PAGE_SIZE)
                                            .coerceAtMost(currentFilteredPostsSize)
                                    }
                                }
                                7 -> {
                                    val nearBottom = progress.lastVisibleIndex >= progress.totalItems - 3
                                    if (nearBottom &&
                                        progress.totalItems != lastLoadedAtTotalItems &&
                                        uiState.visibleStoriesCount < currentStoryGroupsSize
                                    ) {
                                        lastLoadedAtTotalItems = progress.totalItems
                                        uiState.visibleStoriesCount = (uiState.visibleStoriesCount + DISCOVER_PAGE_SIZE)
                                            .coerceAtMost(currentStoryGroupsSize)
                                    }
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
                            2 -> discoverPostsTabItems(data, actions, uiState, derived, nowMillis)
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

    if (uiState.showCategoriesMenu) {
        DiscoverBrowseCategoriesSheet(
            uiState = uiState,
            derived = derived
        )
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
    friendNicknames: Map<String, String>,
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
        // Exclude only when explicitly marked Admin or Support via staffTier, role, or cached staff role.
        // Null, blank, or "user" roles safely resolve to StaffTier.USER and stay included.
        if (entry != null) {
            val rawTier = StaffTier.fromRaw(entry.staffTier)
            val rawRole = StaffTier.fromRaw(entry.role)
            val resolvedTier = entry.tierEnum()
            if (rawTier.isStaff() || rawRole.isStaff() || resolvedTier.isStaff() || entry.isAdminIdentityDisguised()) {
                return true
            }
        }
        val cachedTier = effectiveStaffTiers[uid]
        if (cachedTier == StaffTier.ADMIN || cachedTier == StaffTier.SUPPORT) return true
        return false
    }

    val effectiveFriendships = remember(
        data.friendships,
        data.friendshipsLoadedFromServer,
        normalizedDirectoryEntries,
        directoryByUid,
        data.currentUserId
    ) {
        val byOtherUid = LinkedHashMap<String, com.example.data.Friendship>()
        data.friendships.forEach { f ->
            val otherUid = f.otherUserId(data.currentUserId).trim()
            if (otherUid.isNotEmpty() && otherUid != data.currentUserId) {
                val existing = byOtherUid[otherUid]
                if (existing == null || (!existing.isAccepted() && f.isAccepted())) {
                    byOtherUid[otherUid] = f
                }
            }
        }
        // Fallback while waiting for the first confirmed server friendships snapshot:
        // hydrate accepted friends from both our own and reciprocal userDirectory mirrors
        // so Discovery -> Friends never flashes empty (even if pending requests are present).
        if (!data.friendshipsLoadedFromServer && data.currentUserId.isNotBlank()) {
            val reverseFriendUids = normalizedDirectoryEntries
                .asSequence()
                .filter { entry ->
                    entry.userId.isNotBlank() &&
                        entry.userId != data.currentUserId &&
                        entry.acceptedFriendIds.any { it.trim() == data.currentUserId }
                }
                .map { it.userId }
                .toList()
            (directoryByUid[data.currentUserId]?.acceptedFriendIds.orEmpty() + reverseFriendUids)
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != data.currentUserId }
                .distinct()
                .forEach { friendUid ->
                    if (byOtherUid[friendUid]?.isAccepted() == true) return@forEach
                    val entry = directoryByUid[friendUid]
                    byOtherUid[friendUid] = com.example.data.Friendship(
                        id = com.example.data.canonicalPairId(data.currentUserId, friendUid),
                        userIds = listOf(data.currentUserId, friendUid),
                        requesterId = data.currentUserId,
                        recipientId = friendUid,
                        recipientName = entry?.effectiveDisplayName().orEmpty(),
                        recipientHandle = entry?.handle.orEmpty(),
                        recipientColorHex = entry?.avatarColorHex?.ifBlank { "#0088FF" } ?: "#0088FF",
                        recipientTier = entry?.tierEnum()?.name ?: StaffTier.USER.name,
                        status = com.example.data.FriendshipStatus.ACCEPTED.name
                    )
                }
        }
        byOtherUid.values.toList()
    }
    val friendshipByOtherUid = remember(effectiveFriendships, data.currentUserId) {
        effectiveFriendships.associateBy { it.otherUserId(data.currentUserId) }
    }
    val incomingRequests = remember(effectiveFriendships, data.currentUserId) {
        effectiveFriendships.filter { it.isIncomingFor(data.currentUserId) }
    }
    val acceptedFriends = remember(
        effectiveFriendships,
        directoryByUid,
        friendNicknames,
        data.currentUserId,
        data.staffCapabilities.isStaff,
        nowMillis
    ) {
        effectiveFriendships
            .filter { f ->
                val otherUid = f.otherUserId(data.currentUserId).trim()
                f.isAccepted() && otherUid.isNotEmpty() && otherUid != data.currentUserId
            }
            .distinctBy { it.otherUserId(data.currentUserId) }
            .sortedWith(
                compareBy<com.example.data.Friendship> { f ->
                    val otherUid = f.otherUserId(data.currentUserId)
                    when (
                        directoryByUid[otherUid]?.displayedStatusFor(
                            viewerIsStaff = data.staffCapabilities.isStaff,
                            nowMillis = nowMillis
                        )
                    ) {
                        PresenceStatus.ONLINE -> 0
                        PresenceStatus.IDLE -> 1
                        else -> 2
                    }
                }.thenBy { f ->
                    val otherUid = f.otherUserId(data.currentUserId)
                    val dirName = directoryByUid[otherUid]?.effectiveDisplayName().orEmpty()
                    friendNicknames[otherUid].orEmpty()
                        .ifBlank { dirName.ifBlank { f.otherName(data.currentUserId) } }
                        .lowercase()
                }
            )
    }
    val filteredAcceptedFriends = remember(
        acceptedFriends,
        directoryByUid,
        friendNicknames,
        data.currentUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        val qNoAt = q.removePrefix("@").trim()
        if (q.isEmpty()) {
            acceptedFriends
        } else {
            acceptedFriends.filter { f ->
                val otherUid = f.otherUserId(data.currentUserId)
                val entry = directoryByUid[otherUid]
                val liveName = entry?.effectiveDisplayName()?.ifBlank { null }
                    ?: f.otherName(data.currentUserId)
                val nick = friendNicknames[otherUid].orEmpty()
                val handle = entry?.handle?.ifBlank { null } ?: f.otherHandle(data.currentUserId)
                val bio = entry?.bio.orEmpty()
                liveName.contains(q, ignoreCase = true) ||
                    nick.contains(q, ignoreCase = true) ||
                    (qNoAt.isNotEmpty() && handle.contains(qNoAt, ignoreCase = true)) ||
                    bio.contains(q, ignoreCase = true)
            }
        }
    }
    val acceptedFriendUidSet = remember(acceptedFriends, data.currentUserId) {
        acceptedFriends.map { it.otherUserId(data.currentUserId) }.toSet()
    }
    val outgoingRequests = remember(effectiveFriendships, data.currentUserId) {
        effectiveFriendships.filter { it.isOutgoingFor(data.currentUserId) }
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
        data.currentUserId,
        data.blockedUserIds,
        nowMillis,
        searchQuery
    ) {
        computeTop10Reels(
            allReels = allDiscoverReels,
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
        data.staffCapabilities.isStaff,
        data.joinedAtMillisByUserId,
        searchQuery,
        uiState.peopleSexFilter,
        uiState.peopleAgeFilter,
        uiState.peoplePresenceFilter,
        nowMillis
    ) {
        val q = searchQuery.trim()
        val qNoAt = q.removePrefix("@").trim()
        val filtered = normalizedDirectoryEntries
            .filter { entry ->
                entry.userId.isNotBlank() &&
                    !entry.isBannedOrDeleted() &&
                    !entry.isHiddenFromPeopleDiscovery()
            }
            .filter { entry ->
                val effectiveTier = entry.effectiveStaffRole().takeIf { it.isStaff() }
                    ?: entry.tierEnum().takeIf { it.isStaff() }
                    ?: effectiveStaffTiers[entry.userId]
                    ?: StaffTier.USER
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (qNoAt.isNotEmpty() && (
                        entry.effectiveDisplayName().contains(qNoAt, ignoreCase = true) ||
                            entry.displayName.contains(qNoAt, ignoreCase = true) ||
                            entry.handle.contains(qNoAt, ignoreCase = true)
                        )) ||
                    (effectiveTier == StaffTier.SUPPORT && "support".contains(qNoAt.ifEmpty { q }, ignoreCase = true)) ||
                    (effectiveTier == StaffTier.ADMIN && "admin".contains(qNoAt.ifEmpty { q }, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .filter { entry ->
                uiState.peopleSexFilter == null || entry.sexEnum() == uiState.peopleSexFilter
            }
            .filter { entry ->
                uiState.peopleAgeFilter == com.example.data.AgeFilterRange.ALL ||
                    (entry.effectiveAge() > 0 && uiState.peopleAgeFilter.matches(entry.effectiveAge()))
            }
            .filter { entry ->
                val shown = entry.displayedStatusFor(
                    viewerIsStaff = data.staffCapabilities.isStaff,
                    nowMillis = nowMillis
                )
                when (uiState.peoplePresenceFilter) {
                    "ONLINE" -> shown == PresenceStatus.ONLINE || shown == PresenceStatus.IDLE
                    "OFFLINE" -> shown == PresenceStatus.OFFLINE
                    "NEW" -> true // Include all eligible users even if createdAt/joinedAt is unset; sort newest first
                    else -> true
                }
            }

        if (uiState.peoplePresenceFilter == "NEW") {
            filtered.sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    val joinedMs = data.joinedAtMillisByUserId[entry.userId]
                        ?: entry.createdAt?.toDate()?.time
                        ?: entry.updatedAt?.toDate()?.time
                        ?: 0L
                    if (joinedMs > 0L) 1 else 0
                }
                    .thenByDescending { entry ->
                        data.joinedAtMillisByUserId[entry.userId]
                            ?: entry.createdAt?.toDate()?.time
                            ?: entry.updatedAt?.toDate()?.time
                            ?: 0L
                    }
                    .thenBy { it.totalTimeSpentSec }
                    .thenBy { it.effectiveDisplayName().lowercase() }
            )
        } else {
            filtered.sortedWith(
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
                    .thenBy { it.effectiveDisplayName().lowercase() }
            )
        }
    }

    val suggestedFriends = remember(
        normalizedDirectoryEntries,
        acceptedFriends,
        acceptedFriendUidSet,
        friendshipByOtherUid,
        directoryByUid,
        effectiveStaffTiers,
        disguisedAdminIds,
        data.blockedUserIds,
        data.followerCountsByUserId,
        data.joinedAtMillisByUserId,
        data.staffCapabilities.isStaff,
        data.currentUserId,
        searchQuery,
        nowMillis
    ) {
        val q = searchQuery.trim()
        val qNoAt = q.removePrefix("@").trim()

        fun isEligibleCandidate(entry: DirectoryEntry): Boolean {
            val uid = entry.userId
            return uid.isNotBlank() &&
                uid != data.currentUserId &&
                uid !in friendshipByOtherUid.keys &&
                uid !in data.blockedUserIds &&
                !entry.hiddenFromDiscovery &&
                !entry.isBannedOrDeleted() &&
                !entry.isHiddenFromPeopleDiscovery()
        }

        val acceptedFriendNameByUid = buildMap<String, String> {
            acceptedFriends.forEach { friend ->
                val fid = friend.otherUserId(data.currentUserId)
                if (fid.isNotBlank()) {
                    val dirName = directoryByUid[fid]?.effectiveDisplayName().orEmpty()
                    put(fid, dirName.ifBlank { friend.otherName(data.currentUserId) })
                }
            }
        }

        // 1. Bidirectional mutual-friend detection:
        //    - Forward: friendEntry.acceptedFriendIds -> candidate
        //    - Reverse: candidate.acceptedFriendIds intersecting my acceptedFriendUidSet
        val candidateToMutuals = linkedMapOf<String, MutableList<String>>()
        acceptedFriends.forEach { friend ->
            val friendId = friend.otherUserId(data.currentUserId)
            val friendEntry = directoryByUid[friendId] ?: return@forEach
            val friendName = acceptedFriendNameByUid[friendId].orEmpty()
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
        if (acceptedFriendUidSet.isNotEmpty()) {
            normalizedDirectoryEntries.forEach { candidate ->
                if (!isEligibleCandidate(candidate)) return@forEach
                candidate.acceptedFriendIds.forEach { theirFriendId ->
                    if (theirFriendId in acceptedFriendUidSet) {
                        val list = candidateToMutuals.getOrPut(candidate.userId) { mutableListOf() }
                        val friendName = acceptedFriendNameByUid[theirFriendId].orEmpty()
                        if (friendName.isNotBlank() && friendName !in list) list.add(friendName)
                    }
                }
            }
        }

        val mutualSuggestions = candidateToMutuals.entries
            .mapNotNull { (candidateUid, mutualNames) ->
                val entry = directoryByUid[candidateUid] ?: return@mapNotNull null
                if (!isEligibleCandidate(entry)) return@mapNotNull null
                SuggestedFriend(entry = entry, mutualNames = mutualNames.toList())
            }
            .sortedWith(
                compareByDescending<SuggestedFriend> { it.mutualNames.size }
                    .thenByDescending {
                        it.entry.displayedStatusFor(
                            viewerIsStaff = data.staffCapabilities.isStaff,
                            nowMillis = nowMillis
                        ) == PresenceStatus.ONLINE
                    }
                    .thenBy { it.entry.effectiveDisplayName().lowercase() }
            )

        val mutualUids = mutualSuggestions.map { it.entry.userId }.toSet()

        // 2. Smart community recommendations for members you haven't added yet so Suggested Friends
        //    is populated even before mutual friend graphs build up.
        val recommendedPoolSize = (25 - mutualSuggestions.size).coerceAtLeast(0)
        val recommendedSuggestions = if (recommendedPoolSize > 0) {
            normalizedDirectoryEntries
                .asSequence()
                .filter { entry ->
                    entry.userId !in mutualUids && isEligibleCandidate(entry)
                }
                .sortedWith(
                    compareByDescending<DirectoryEntry> { it.isProfileBoosted(nowMillis) }
                        .thenByDescending {
                            it.displayedStatusFor(
                                viewerIsStaff = data.staffCapabilities.isStaff,
                                nowMillis = nowMillis
                            ) == PresenceStatus.ONLINE
                        }
                        .thenByDescending {
                            it.displayedStatusFor(
                                viewerIsStaff = data.staffCapabilities.isStaff,
                                nowMillis = nowMillis
                            ) == PresenceStatus.IDLE
                        }
                        .thenByDescending { data.followerCountsByUserId[it.userId] ?: 0 }
                        .thenByDescending { it.photoBase64.isNotBlank() }
                        .thenByDescending { it.postCount }
                        .thenByDescending {
                            data.joinedAtMillisByUserId[it.userId]
                                ?: it.createdAt?.toDate()?.time
                                ?: 0L
                        }
                        .thenBy { it.effectiveDisplayName().lowercase() }
                )
                .map { entry ->
                    val status = entry.displayedStatusFor(
                        viewerIsStaff = data.staffCapabilities.isStaff,
                        nowMillis = nowMillis
                    )
                    val followers = data.followerCountsByUserId[entry.userId] ?: 0
                    val joinedMs = data.joinedAtMillisByUserId[entry.userId]
                        ?: entry.createdAt?.toDate()?.time
                        ?: 0L
                    val isRecentJoin = joinedMs > 0L && (nowMillis - joinedMs) <= 7L * 24L * 60L * 60L * 1000L
                    val reason = when {
                        status == PresenceStatus.ONLINE -> "Active now · Suggested for you"
                        status == PresenceStatus.IDLE -> "Recently active · Suggested for you"
                        followers >= 2 -> "Popular on VOX · $followers followers"
                        followers == 1 -> "Popular on VOX · 1 follower"
                        entry.postCount >= 2 -> "Active creator · ${entry.postCount} posts"
                        isRecentJoin -> "New to VOX"
                        else -> "Suggested for you"
                    }
                    SuggestedFriend(
                        entry = entry,
                        mutualNames = emptyList(),
                        reasonLabel = reason
                    )
                }
                .toList()
        } else {
            emptyList()
        }

        val combined = if (q.isEmpty()) {
            mutualSuggestions + recommendedSuggestions.take(recommendedPoolSize)
        } else {
            (mutualSuggestions + recommendedSuggestions).filter { suggestion ->
                val entry = suggestion.entry
                entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (qNoAt.isNotEmpty() && entry.handle.contains(qNoAt, ignoreCase = true)) ||
                    suggestion.mutualNames.any { it.contains(q, ignoreCase = true) } ||
                    suggestion.reasonLabel.contains(q, ignoreCase = true)
            }
        }
        combined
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
    val allRecentPosts = remember(rawRecentPosts, nowMillis) {
        rawRecentPosts
            .filterNot { post -> post.isStory() }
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
        uiState.postsSortMode,
        acceptedFriendUidSet,
        directoryByUid,
        data.currentUserId
    ) {
        val q = searchQuery.trim()
        val base = allRecentPosts
            .filter { post ->
                // Never hide a post when the author's profile hasn't loaded yet (null), or when
                // explicitly viewing the Friends filter for an accepted friend.
                val authorEntry = directoryByUid[post.authorId]
                post.authorId == data.currentUserId ||
                    (uiState.postsFriendsOnly && post.authorId in acceptedFriendUidSet) ||
                    authorEntry == null ||
                    !authorEntry.hiddenFromDiscovery
            }
            .filter { post ->
                q.isEmpty() ||
                    post.authorName.contains(q, ignoreCase = true) ||
                    post.authorHandle.contains(q, ignoreCase = true) ||
                    post.text.contains(q, ignoreCase = true)
            }
            .filter { post -> !uiState.postsFriendsOnly || post.authorId in acceptedFriendUidSet }
            .filter { post -> uiState.postsSexFilter == null || directoryByUid[post.authorId]?.sexEnum() == uiState.postsSexFilter }
        when (uiState.postsSortMode) {
            "POPULAR" -> base.sortedWith(
                compareByDescending<ProfilePost> {
                    it.nonEmptyReactions().sumOf { r -> r.second.size } + it.commentCount.toInt()
                }.thenByDescending { it.viewCount }
            )
            "MOST_VIEWED" -> base.sortedWith(
                compareByDescending<ProfilePost> { it.viewCount }
                    .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
            )
            else -> base
        }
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
        data.followerCountsByUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        val qNoAt = q.removePrefix("@").trim()
        normalizedDirectoryEntries
            .filter { !it.isBannedOrDeleted() && !it.hiddenFromDiscovery }
            .filter { entry ->
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (qNoAt.isNotEmpty() && entry.handle.contains(qNoAt, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { data.followerCountsByUserId[it.userId] ?: 0 }
                    .thenByDescending { it.postCount }
                    .thenBy { it.effectiveDisplayName().lowercase() }
            )
            .take(10)
    }

    val top10PttMinutesUsers = remember(
        normalizedDirectoryEntries,
        data.pttUsedSecondsByUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        val qNoAt = q.removePrefix("@").trim()
        normalizedDirectoryEntries
            .filter { !it.isBannedOrDeleted() && !it.hiddenFromDiscovery }
            .filter { entry ->
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (qNoAt.isNotEmpty() && entry.handle.contains(qNoAt, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    data.pttUsedSecondsByUserId[entry.userId] ?: entry.totalTimeSpentSec
                }
                    .thenByDescending { it.totalTimeSpentSec }
                    .thenBy { it.effectiveDisplayName().lowercase() }
            )
            .take(10)
    }

    val top10NewestUsers = remember(
        normalizedDirectoryEntries,
        data.joinedAtMillisByUserId,
        searchQuery
    ) {
        val q = searchQuery.trim()
        val qNoAt = q.removePrefix("@").trim()
        normalizedDirectoryEntries
            .filter { !it.isBannedOrDeleted() && !it.hiddenFromDiscovery }
            .filter { entry ->
                q.isEmpty() ||
                    entry.effectiveDisplayName().contains(q, ignoreCase = true) ||
                    entry.displayName.contains(q, ignoreCase = true) ||
                    (qNoAt.isNotEmpty() && entry.handle.contains(qNoAt, ignoreCase = true)) ||
                    entry.bio.contains(q, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<DirectoryEntry> { entry ->
                    val joinedMs = data.joinedAtMillisByUserId[entry.userId]
                        ?: entry.createdAt?.toDate()?.time
                        ?: 0L
                    if (joinedMs > 0L) 1 else 0
                }
                    .thenByDescending { entry ->
                        data.joinedAtMillisByUserId[entry.userId]
                            ?: entry.createdAt?.toDate()?.time
                            ?: entry.updatedAt?.toDate()?.time
                            ?: 0L
                    }
                    .thenBy { it.totalTimeSpentSec }
                    .thenBy { it.effectiveDisplayName().lowercase() }
            )
            .take(10)
    }

    return DiscoverUsersDerived(
        directoryByUid = directoryByUid,
        friendshipByOtherUid = friendshipByOtherUid,
        incomingRequests = incomingRequests,
        acceptedFriends = acceptedFriends,
        filteredAcceptedFriends = filteredAcceptedFriends,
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

private data class DiscoverScrollProgress(
    val lastVisibleIndex: Int,
    val totalItems: Int,
    val isScrollInProgress: Boolean,
    val hasScrolledDown: Boolean
)
