package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthScreen
import com.example.data.AppConfig
import com.example.data.Reel
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.media.AppConnectionShutdownManager
import com.example.media.LivePttSessionManager
import com.example.ui.components.NewUserPermissionsSetupDialog
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.theme.VoxStageTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppLaunchSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        LivePttSessionManager.onAppForegrounded(appContext)
        AppConnectionShutdownManager.resetLoginSessionState()
    }

    @Test
    fun mainActivity_launchesWithoutCrashing() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
            .create()
            .start()
            .resume()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun authenticatedVoxStageApp_composesAndStartsCleanly() {
        composeTestRule.setContent {
            AuthenticatedVoxStageApp(
                currentUserId = "smoke_signed_in_user_1",
                initialDisplayName = "Smoke Tester",
                initialEmail = "smoke@example.com",
                initialEmailVerified = true,
                pendingDmThreadId = null,
                onConsumePendingDmThread = {}
            )
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun authScreen_composesCleanly() {
        composeTestRule.setContent {
            VoxStageTheme {
                AuthScreen(
                    appConfig = AppConfig(),
                    trialNoticeMessage = null,
                    pendingAdminRelogin = false,
                    onAdminReloginHandled = {},
                    onAuthSuccess = {},
                    onTrialLoginStarted = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun newUserPermissionsSetupDialog_composesAndDismissesCleanly() {
        var dismissed = false
        composeTestRule.setContent {
            VoxStageTheme {
                NewUserPermissionsSetupDialog(
                    onOpenOverlaySettings = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("new_user_setup_skip_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun chatsHomeScreen_composesAndOpensNotificationBellCleanly() {
        composeTestRule.setContent {
            VoxStageTheme {
                ChatsHomeScreen(
                    currentUserId = "user_smoke_1",
                    userProfile = UserProfile(
                        userId = "user_smoke_1",
                        displayName = "Smoke Tester",
                        handle = "@smoke"
                    ),
                    staffCapabilities = StaffCapabilities(StaffTier.USER, false),
                    directThreadsState = UiState.Success(emptyList()),
                    friendships = emptyList(),
                    directoryEntries = emptyList(),
                    liveRoomsCount = 0,
                    isPublishingPost = false,
                    viewerIsAdultVerified = true,
                    onOpenThread = {},
                    onStartChatWithUser = { _, _, _, _ -> },
                    onCreateQuickPost = { _, _, _, _, _, _ -> },
                    onRequestAgeVerification = {},
                    onOpenBuyPoints = {},
                    onOpenUserProfile = {},
                    onOpenFriendsTab = {},
                    onOpenRoomsTab = {},
                    onOpenProfileTab = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun reelsScreen_composesPopulatedCleanly() {
        val sampleReel = Reel(
            id = "reel_smoke_1",
            authorId = "user_smoke_1",
            authorName = "Smoke Tester",
            caption = "Hello VOX Reels",
            mediaType = Reel.MEDIA_TYPE_PHOTO
        )
        composeTestRule.setContent {
            VoxStageTheme {
                ReelsScreen(
                    reelsState = UiState.Success(listOf(sampleReel)),
                    currentUserId = "user_smoke_1",
                    myProfile = UserProfile(
                        userId = "user_smoke_1",
                        displayName = "Smoke Tester"
                    ),
                    staffCapabilities = StaffCapabilities(StaffTier.USER, false),
                    isUploadingReel = false,
                    onOpenCreateReel = {},
                    onLoadReelChunks = { Result.success(emptyList()) },
                    onToggleLikeReel = {},
                    onToggleSaveReel = {},
                    onUpdateReel = { _, _, _ -> },
                    onBoostReel = { _, _ -> },
                    onDeleteReel = {},
                    onObserveReelComments = { flowOf(emptyList()) },
                    onAddReelComment = { _, _, _ -> },
                    onDeleteReelComment = { _, _ -> },
                    onIncrementReelShareCount = {},
                    onOpenUserProfile = {},
                    onOpenBuyPoints = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }
}
