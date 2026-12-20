package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.FriendshipStatus
import com.example.data.ProfilePost
import com.example.data.StaffCapabilities
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.screens.DiscoverUsersActions
import com.example.ui.screens.DiscoverUsersData
import com.example.ui.screens.DiscoverUsersScreen
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiscoverFriendsDisplayTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun friendshipModelHandlesLegacyStatusAndFallbackUserIds() {
        assertEquals(FriendshipStatus.ACCEPTED, FriendshipStatus.fromRaw(" accepted "))
        assertEquals(FriendshipStatus.ACCEPTED, FriendshipStatus.fromRaw("Accepted"))
        assertEquals(FriendshipStatus.PENDING, FriendshipStatus.fromRaw("unknown"))

        val legacyFromUserIds = Friendship(
            id = "me_u9",
            userIds = listOf("me", "u9"),
            requesterId = "",
            recipientId = "",
            status = "accepted"
        )
        assertTrue(legacyFromUserIds.isAccepted())
        assertEquals("u9", legacyFromUserIds.otherUserId("me"))

        val legacyFromDocId = Friendship(
            id = "u7_me",
            userIds = emptyList(),
            requesterId = "",
            recipientId = "",
            status = "ACCEPTED "
        )
        assertTrue(legacyFromDocId.isAccepted())
        assertEquals("u7", legacyFromDocId.otherUserId("me"))
    }

    @Test
    fun discoverCategoriesFriendsTabShowsAcceptedAndLegacyFriends() {
        val entries = listOf(
            DirectoryEntry(
                id = "me",
                userId = "me",
                displayName = "Owner",
                handle = "owner",
                acceptedFriendIds = listOf("u1", "u2")
            ),
            DirectoryEntry(
                id = "u1",
                userId = "u1",
                displayName = "Alice Friend",
                handle = "alice",
                online = true
            ),
            DirectoryEntry(
                id = "u2",
                userId = "u2",
                displayName = "Bob Legacy",
                handle = "bob"
            )
        )
        val friendships = listOf(
            Friendship(
                id = "me_u1",
                userIds = listOf("me", "u1"),
                requesterId = "me",
                recipientId = "u1",
                recipientName = "Alice Friend",
                status = "ACCEPTED"
            ),
            // Legacy doc with lowercase status and missing requesterId/recipientId
            Friendship(
                id = "me_u2",
                userIds = listOf("me", "u2"),
                requesterId = "",
                recipientId = "",
                status = "accepted"
            )
        )

        composeTestRule.setContent {
            VoxStageTheme(darkTheme = false) {
                DiscoverUsersScreen(
                    data = DiscoverUsersData(
                        currentUserId = "me",
                        staffCapabilities = StaffCapabilities(),
                        directoryEntries = entries,
                        friendships = friendships,
                        recentPostsState = UiState.Success(emptyList()),
                        myPointsBalance = 10L,
                        subscribedCreatorIds = emptySet(),
                        viewerIsAdultVerified = true,
                        isProcessingWallet = false,
                        myUserProfile = UserProfile(userId = "me", displayName = "Owner")
                    ),
                    actions = DiscoverUsersActions(onObservePostComments = { emptyFlow() })
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_categories_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_tab_4").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("discover_friend_row_u1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("discover_friend_row_u2").assertIsDisplayed()
    }

    @Test
    fun discoverFriendsTabFallsBackToDirectoryAcceptedFriendIdsWhenFriendshipsEmpty() {
        val entries = listOf(
            DirectoryEntry(
                id = "me",
                userId = "me",
                displayName = "Owner",
                acceptedFriendIds = listOf("u_cached")
            ),
            DirectoryEntry(
                id = "u_cached",
                userId = "u_cached",
                displayName = "Cached Friend",
                handle = "cached_friend"
            )
        )

        composeTestRule.setContent {
            VoxStageTheme(darkTheme = false) {
                DiscoverUsersScreen(
                    data = DiscoverUsersData(
                        currentUserId = "me",
                        staffCapabilities = StaffCapabilities(),
                        directoryEntries = entries,
                        friendships = emptyList(),
                        recentPostsState = UiState.Success(emptyList()),
                        myPointsBalance = 10L,
                        subscribedCreatorIds = emptySet(),
                        viewerIsAdultVerified = true,
                        isProcessingWallet = false,
                        myUserProfile = UserProfile(userId = "me", displayName = "Owner")
                    ),
                    actions = DiscoverUsersActions(onObservePostComments = { emptyFlow() })
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_categories_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_tab_4").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("discover_friend_row_u_cached").assertIsDisplayed()
    }

    @Test
    fun discoverPostsFriendsFilterShowsFriendsStripAndHiddenFriendsPosts() {
        val entries = listOf(
            DirectoryEntry(
                id = "me",
                userId = "me",
                displayName = "Owner",
                acceptedFriendIds = listOf("u_hidden")
            ),
            DirectoryEntry(
                id = "u_hidden",
                userId = "u_hidden",
                displayName = "Private Friend",
                handle = "private_friend",
                hiddenFromDiscovery = true
            )
        )
        val friendships = listOf(
            Friendship(
                id = "me_u_hidden",
                userIds = listOf("me", "u_hidden"),
                requesterId = "me",
                recipientId = "u_hidden",
                recipientName = "Private Friend",
                status = "ACCEPTED"
            )
        )
        val posts = listOf(
            ProfilePost(
                id = "post_hidden_friend",
                authorId = "u_hidden",
                authorName = "Private Friend",
                authorHandle = "private_friend",
                text = "Hello from a hidden-from-discovery friend!",
                createdAt = Timestamp.now()
            )
        )

        composeTestRule.setContent {
            VoxStageTheme(darkTheme = false) {
                DiscoverUsersScreen(
                    data = DiscoverUsersData(
                        currentUserId = "me",
                        staffCapabilities = StaffCapabilities(),
                        directoryEntries = entries,
                        friendships = friendships,
                        recentPostsState = UiState.Success(posts),
                        myPointsBalance = 10L,
                        subscribedCreatorIds = emptySet(),
                        viewerIsAdultVerified = true,
                        isProcessingWallet = false,
                        myUserProfile = UserProfile(userId = "me", displayName = "Owner")
                    ),
                    actions = DiscoverUsersActions(onObservePostComments = { emptyFlow() })
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_posts_filter_friends").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("discover_posts_friends_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("discover_posts_friend_chip_u_hidden").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hello from a hidden-from-discovery friend!").assertIsDisplayed()

        // Tapping "See All" navigates straight to the full Friends tab
        composeTestRule.onNodeWithTag("discover_posts_friends_see_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_friend_row_u_hidden").assertIsDisplayed()
    }
}
