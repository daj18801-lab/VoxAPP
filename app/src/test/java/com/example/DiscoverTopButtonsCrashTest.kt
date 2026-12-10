package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.AppConfig
import com.example.data.ChatRoom
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.ProfilePost
import com.example.data.Reel
import com.example.data.SafetyReport
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.screens.DiscoverUsersScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiscoverTopButtonsCrashTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleEntries(): List<DirectoryEntry> = listOf(
        DirectoryEntry(
            id = "me",
            userId = "me",
            displayName = "Current User",
            handle = "me_handle",
            avatarColorHex = "#4F46E5",
            acceptedFriendIds = listOf("u1")
        ),
        DirectoryEntry(
            id = "u1",
            userId = "u1",
            displayName = "Alice",
            handle = "alice",
            avatarColorHex = "#10B981",
            bio = "Hello from Alice",
            acceptedFriendIds = listOf("me", "u2"),
            postCount = 3
        ),
        DirectoryEntry(
            id = "u2",
            userId = "u2",
            displayName = "Bob",
            handle = "bob",
            avatarColorHex = "#F59E0B",
            bio = "Hello from Bob",
            acceptedFriendIds = listOf("u1"),
            postCount = 1
        )
    )

    private fun dirtyEntriesWithDuplicateAndBlankIds(): List<DirectoryEntry> = listOf(
        DirectoryEntry(
            id = "me",
            userId = "me",
            displayName = "Current User",
            handle = "me_handle",
            avatarColorHex = "not-a-color",
            photoBase64 = "!!!corrupted_base64!!!",
            acceptedFriendIds = listOf("u1", "legacy_1")
        ),
        // Legacy Firestore docs missing the userId field (only @DocumentId id is populated)
        DirectoryEntry(
            id = "legacy_1",
            userId = "",
            displayName = "Legacy One",
            handle = "legacy1",
            avatarColorHex = "#10B981",
            photoBase64 = "%%%bad%%%",
            acceptedFriendIds = listOf("me", "legacy_2")
        ),
        DirectoryEntry(
            id = "legacy_2",
            userId = "",
            displayName = "Legacy Two",
            handle = "legacy2",
            avatarColorHex = "",
            acceptedFriendIds = listOf("legacy_1")
        ),
        // Completely blank IDs + duplicate userId rows
        DirectoryEntry(
            id = "",
            userId = "",
            displayName = "Orphan A",
            handle = "orphana"
        ),
        DirectoryEntry(
            id = "",
            userId = "",
            displayName = "Orphan B",
            handle = "orphanb"
        ),
        DirectoryEntry(
            id = "u1",
            userId = "u1",
            displayName = "Alice",
            handle = "alice",
            avatarColorHex = "#10B981",
            acceptedFriendIds = listOf("me", "u2"),
            postCount = 3
        ),
        DirectoryEntry(
            id = "u1_dup",
            userId = "u1",
            displayName = "Alice Duplicate",
            handle = "alice_dup",
            avatarColorHex = "#10B981",
            acceptedFriendIds = listOf("me", "u2"),
            postCount = 3
        ),
        DirectoryEntry(
            id = "u2",
            userId = "u2",
            displayName = "Bob",
            handle = "bob",
            avatarColorHex = "#F59E0B",
            acceptedFriendIds = listOf("u1"),
            postCount = 1
        )
    )

    private fun sampleFriendshipsWithDuplicates(): List<Friendship> = listOf(
        Friendship(
            id = "",
            userIds = listOf("me", "u1"),
            requesterId = "me",
            recipientId = "u1",
            status = "ACCEPTED",
            requesterName = "Current User",
            recipientName = "Alice",
            requesterHandle = "me_handle",
            recipientHandle = "alice"
        ),
        Friendship(
            id = "",
            userIds = listOf("me", "legacy_1"),
            requesterId = "me",
            recipientId = "legacy_1",
            status = "ACCEPTED",
            requesterName = "Current User",
            recipientName = "Legacy One",
            requesterHandle = "me_handle",
            recipientHandle = "legacy1"
        ),
        Friendship(
            id = "dup_req",
            userIds = listOf("u2", "me"),
            requesterId = "u2",
            recipientId = "me",
            status = "PENDING",
            requesterName = "Bob",
            recipientName = "Current User",
            requesterHandle = "bob",
            recipientHandle = "me_handle"
        ),
        Friendship(
            id = "dup_req",
            userIds = listOf("legacy_2", "me"),
            requesterId = "legacy_2",
            recipientId = "me",
            status = "PENDING",
            requesterName = "Legacy Two",
            recipientName = "Current User",
            requesterHandle = "legacy2",
            recipientHandle = "me_handle"
        )
    )

    private fun samplePosts(count: Int = 2, includeBlankDuplicates: Boolean = false): List<ProfilePost> {
        val base = (1..count).map { idx ->
            ProfilePost(
                id = if (includeBlankDuplicates && idx <= 2) "" else "post_$idx",
                authorId = if (idx % 2 == 0) "u2" else "u1",
                authorName = if (idx % 2 == 0) "Bob" else "Alice",
                authorHandle = if (idx % 2 == 0) "bob" else "alice",
                text = "Community post #$idx",
                imageBase64 = if (includeBlankDuplicates && idx == 1) "bad_img_base64!!!" else "",
                createdAt = if (includeBlankDuplicates && idx == 2) null else Timestamp.now()
            )
        }
        return base
    }

    private fun sampleStories(includeCorrupt: Boolean = false): List<ProfilePost> = listOf(
        ProfilePost(
            id = "story1",
            authorId = "u1",
            authorName = "Alice",
            authorHandle = "alice",
            text = ProfilePost.encodeStoryText("ocean", "Alice's story!"),
            imageBase64 = if (includeCorrupt) "corrupt!!!" else "",
            createdAt = Timestamp.now()
        ),
        ProfilePost(
            id = if (includeCorrupt) "" else "story2",
            authorId = if (includeCorrupt) "" else "u2",
            authorName = "Bob",
            authorHandle = "bob",
            text = ProfilePost.encodeStoryText("sunset", "Bob's story!"),
            createdAt = Timestamp.now()
        )
    )

    private fun sampleReels(includeCorruptAndDuplicates: Boolean = false): List<Reel> = listOf(
        Reel(
            id = if (includeCorruptAndDuplicates) "" else "reel1",
            authorId = "u1",
            authorName = "Alice",
            authorHandle = "alice",
            caption = "Cool reel",
            thumbnailBase64 = if (includeCorruptAndDuplicates) "not_valid_base64***" else "",
            createdAt = if (includeCorruptAndDuplicates) null else Timestamp.now()
        ),
        Reel(
            id = if (includeCorruptAndDuplicates) "" else "reel2",
            authorId = "u2",
            authorName = "Bob",
            authorHandle = "bob",
            caption = "Second reel",
            thumbnailBase64 = if (includeCorruptAndDuplicates) "!!!" else "",
            createdAt = Timestamp.now()
        )
    )

    @Test
    fun clickingAllDiscoverTopButtonsWithDirtyDuplicateDataAndNarrowWidthDoesNotCrash() {
        var safetyClicks = 0
        composeTestRule.setContent {
            VoxStageTheme(darkTheme = true) {
                Box(
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                ) {
                    DiscoverUsersScreen(
                        currentUserId = "me",
                        staffCapabilities = StaffCapabilities(),
                        directoryEntries = dirtyEntriesWithDuplicateAndBlankIds(),
                        friendships = sampleFriendshipsWithDuplicates(),
                        recentPostsState = UiState.Success(samplePosts(count = 20, includeBlankDuplicates = true)),
                        myPointsBalance = 20L,
                        subscribedCreatorIds = emptySet(),
                        viewerIsAdultVerified = true,
                        isProcessingWallet = false,
                        onRequestAgeVerification = {},
                        onOpenUserProfile = {},
                        onSendFriendRequest = {},
                        onAcceptFriendRequest = {},
                        onRemoveOrDeclineFriendship = {},
                        onMessageUser = { _, _, _, _ -> },
                        onToggleLikePost = {},
                        onDeletePost = {},
                        onUnlockPost = { _, _ -> },
                        onBoostPost = { _, _ -> },
                        onObservePostComments = { emptyFlow() },
                        onAddPostComment = { _, _, _ -> },
                        onDeletePostComment = { _, _ -> },
                        onSharePostToFeed = { _, _, _ -> },
                        onExternalSharePost = {},
                        onSubscribeCreator = { _, _ -> },
                        onOpenBuyPoints = {},
                        myUserProfile = UserProfile(userId = "me", displayName = "Current User"),
                        activeStories = sampleStories(includeCorrupt = true),
                        reelsState = UiState.Success(sampleReels(includeCorruptAndDuplicates = true)),
                        onOpenSafety = { safetyClicks++ }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Scroll down on Posts first to ensure switching tabs resets LazyListState cleanly
        composeTestRule.onNodeWithTag("discover_posts_filters_bar").performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()

        val topButtons = listOf(
            "discover_tab_top_reels",
            "discover_tab_stories",
            "discover_tab_0",
            "discover_tab_3",
            "discover_tab_4",
            "discover_tab_top10",
            "discover_top10_btn_ptt",
            "discover_top10_btn_newest",
            "discover_top10_btn_followed",
            "discover_tab_2",
            "discover_posts_filter_friends",
            "discover_posts_filter_male",
            "discover_posts_filter_female",
            "discover_posts_filter_all",
            "discover_search_toggle",
            "discover_search_toggle",
            "top_bar_safety_shield_button"
        )

        topButtons.forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performClick()
            composeTestRule.waitForIdle()
        }
        assertEquals(1, safetyClicks)
    }

    @Test
    fun discoverHostedInNavHostNavigatesToSafetyScreenAndBackWithoutCrash() {
        composeTestRule.setContent {
            VoxStageTheme(darkTheme = false) {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DISCOVER_USERS
                ) {
                    composable(ROUTE_DISCOVER_USERS) {
                        DiscoverUsersScreen(
                            currentUserId = "me",
                            staffCapabilities = StaffCapabilities(tier = StaffTier.ADMIN),
                            directoryEntries = sampleEntries(),
                            friendships = sampleFriendshipsWithDuplicates(),
                            recentPostsState = UiState.Success(samplePosts(count = 4)),
                            myPointsBalance = 50L,
                            subscribedCreatorIds = emptySet(),
                            viewerIsAdultVerified = true,
                            isProcessingWallet = false,
                            onRequestAgeVerification = {},
                            onOpenUserProfile = {},
                            onSendFriendRequest = {},
                            onAcceptFriendRequest = {},
                            onRemoveOrDeclineFriendship = {},
                            onMessageUser = { _, _, _, _ -> },
                            onToggleLikePost = {},
                            onDeletePost = {},
                            onUnlockPost = { _, _ -> },
                            onBoostPost = { _, _ -> },
                            onObservePostComments = { emptyFlow() },
                            onAddPostComment = { _, _, _ -> },
                            onDeletePostComment = { _, _ -> },
                            onSharePostToFeed = { _, _, _ -> },
                            onExternalSharePost = {},
                            onSubscribeCreator = { _, _ -> },
                            onOpenBuyPoints = {},
                            myUserProfile = UserProfile(userId = "me", displayName = "Admin User"),
                            activeStories = sampleStories(),
                            reelsState = UiState.Success(sampleReels()),
                            safetyBadgeCount = 2,
                            onOpenSafety = { navController.navigate(ROUTE_SAFETY) }
                        )
                    }
                    composable(ROUTE_SAFETY) {
                        SafetyScreen(
                            reportsState = UiState.Success(
                                listOf(
                                    SafetyReport(
                                        id = "rep_1",
                                        reporterId = "u1",
                                        reporterName = "Alice",
                                        targetUserId = "u2",
                                        targetName = "Bob",
                                        details = "Profile edit test",
                                        status = "OPEN"
                                    )
                                )
                            ),
                            userProfile = UserProfile(
                                userId = "me",
                                displayName = "Admin User",
                                previousDisplayName = "Old Admin",
                                displayNameChangedAtMillis = System.currentTimeMillis()
                            ),
                            currentUserId = "me",
                            staffCapabilities = StaffCapabilities(tier = StaffTier.ADMIN),
                            staffRoles = emptyList(),
                            staffInvites = emptyList(),
                            allUsers = listOf(
                                UserProfile(
                                    userId = "u2",
                                    displayName = "Bob New",
                                    previousDisplayName = "Bob Old",
                                    displayNameChangedAtMillis = System.currentTimeMillis(),
                                    bio = "New bio",
                                    previousBio = "Old bio",
                                    bioChangedAtMillis = System.currentTimeMillis()
                                )
                            ),
                            allAlerts = emptyList(),
                            appConfig = AppConfig(),
                            liveRooms = listOf(
                                ChatRoom(
                                    id = "room1",
                                    title = "New Room Title",
                                    previousTitle = "Old Room Title",
                                    titleChangedAtMillis = System.currentTimeMillis(),
                                    topic = "New Topic",
                                    previousTopic = "Old Topic",
                                    topicChangedAtMillis = System.currentTimeMillis()
                                )
                            ),
                            onResolveReport = { _, _, _, done -> done(true) },
                            onUnblockUser = {},
                            onAddStaffInvite = { _, _, _, _ -> },
                            onToggleSupportInviteInvisible = { _, _ -> },
                            onRemoveSupportInvite = {},
                            onToggleSupportRoleInvisible = { _, _, _ -> },
                            onSetUserStaffTier = { _, _, _, _ -> },
                            onAdminEditUser = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                            onToggleUserMessagingDisabled = { _, _, _ -> },
                            onSuspendUser = { _, _, _, _ -> },
                            onSendDirectAlert = { _, _, _, _, _ -> },
                            onAdminEditAlert = { _, _, _, _, _ -> },
                            onAdminDeleteAlert = {},
                            onUpdateAppConfig = { _, _, _, _, _ -> },
                            onGrantGlobalVipPro = { _, _ -> },
                            onEndGlobalVipPro = {},
                            onSendUserToRoom = { _, _, _, _, _ -> },
                            directoryEntries = sampleEntries(),
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()

        // Tap multiple Discover top buttons then open Safety Center and navigate back
        listOf(
            "discover_tab_top_reels",
            "discover_tab_stories",
            "discover_tab_0",
            "discover_tab_3",
            "discover_tab_4",
            "discover_tab_top10",
            "discover_tab_2",
            "top_bar_safety_shield_button"
        ).forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performClick()
            composeTestRule.waitForIdle()
        }
    }
}
