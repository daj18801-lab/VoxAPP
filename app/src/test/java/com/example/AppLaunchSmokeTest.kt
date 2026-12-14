package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthScreen
import com.example.data.AppConfig
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.Reel
import com.example.data.ReportStatus
import com.example.data.SafetyReport
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.media.AppConnectionShutdownManager
import com.example.media.LivePttSessionManager
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.PostActivityNotificationEvent
import com.example.ui.components.NewUserPermissionsSetupDialog
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppLayoutPreferences
import com.example.ui.theme.VoxStageTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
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
        AppLayoutPreferences.setLayout(appContext, AppLayoutOption.FLOATING_PILL)
        DirectMessageNotificationHelper.clearInMemoryBellState()
        com.example.security.CrashDiagnosticsStore.clear(appContext)
    }

    @Test
    fun mainActivity_launchesWithoutCrashing() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        appContext.getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE).edit().clear().commit()
        val controller = Robolectric.buildActivity(MainActivity::class.java)
            .setup()
        val activity = controller.get()
        assertNotNull(activity)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val savedTrace = appContext.getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
            .getString("last_trace", null)
        assertEquals("Unexpected vox_boot_diag trace: $savedTrace", null, savedTrace)
        val recordedCrash = com.example.security.CrashDiagnosticsStore.lastCrash.value
        assertEquals("Unexpected CrashDiagnosticsStore crash: ${recordedCrash?.formattedForClipboard()}", null, recordedCrash)
        controller.pause().stop().destroy()
    }

    @Test
    fun protobufAndFirestoreRuntime_initializeCleanly() {
        val uncaughtErrors = java.util.concurrent.CopyOnWriteArrayList<Throwable>()
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            uncaughtErrors.add(throwable)
        }
        try {
            listOf(
                "com.google.firestore.v1.Document",
                "com.google.firestore.v1.ListenRequest",
                "com.google.protobuf.Timestamp",
                "livekit.LivekitRtc\$SignalRequest"
            ).forEach { clsName ->
                val cls = Class.forName(clsName)
                val inst = cls.getMethod("getDefaultInstance").invoke(null)
                assertNotNull("Failed to instantiate $clsName", inst)
                val bytes = inst.javaClass.getMethod("toByteArray").invoke(inst) as ByteArray
                val parsed = cls.getMethod("parseFrom", ByteArray::class.java).invoke(null, bytes)
                assertNotNull("Failed to round-trip parse $clsName", parsed)
            }

            // Exercise gRPC ServiceLoader + OkHttp channel builder used by FirebaseFirestore
            val mcbCls = Class.forName("io.grpc.ManagedChannelBuilder")
            val builder = mcbCls.getMethod("forAddress", String::class.java, Int::class.javaPrimitiveType)
                .invoke(null, "firestore.googleapis.com", 443)
            val channel = mcbCls.getMethod("build").invoke(builder)
            assertNotNull("gRPC ManagedChannel build failed", channel)
            Class.forName("io.grpc.ManagedChannel").getMethod("shutdownNow").invoke(channel)

            val appContext = ApplicationProvider.getApplicationContext<Context>()
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = com.google.firebase.firestore.FirebaseFirestore.getInstance(dbId)
            assertNotNull(db)
            val reg = db.collection("appConfig").document("main").addSnapshotListener { _, _ -> }
            Thread.sleep(600L)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            reg.remove()

            // Verify WorkManager initialization and scheduling
            com.example.notifications.DirectMessageSyncWorker.schedule(appContext)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()

            assertTrue(
                "Uncaught background exceptions during runtime init: ${uncaughtErrors.joinToString { android.util.Log.getStackTraceString(it) }}",
                uncaughtErrors.isEmpty()
            )
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(prevHandler)
        }
    }

    @Test
    fun mandatoryPolicyAgreementDialog_composesCleanly() {
        composeTestRule.setContent {
            VoxStageTheme {
                com.example.ui.components.MandatoryPolicyAgreementDialog(
                    isSaving = false,
                    errorMessage = null,
                    onAccept = {}
                )
            }
        }
        composeTestRule.waitForIdle()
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
    fun authenticatedVoxStageApp_adminOwnerLogin_sideRailCompactPhone_composesCleanly() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        AppLayoutPreferences.setLayout(appContext, AppLayoutOption.SIDE_RAIL)
        composeTestRule.setContent {
            Box(modifier = Modifier.size(width = 360.dp, height = 740.dp)) {
                AuthenticatedVoxStageApp(
                    currentUserId = "admin_owner_smoke_uid",
                    initialDisplayName = "App Owner",
                    initialEmail = VoxStageRepository.BOOTSTRAPPED_ADMIN_EMAIL,
                    initialEmailVerified = true,
                    pendingDmThreadId = null,
                    onConsumePendingDmThread = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        // Switch through all remaining layouts while logged in as Admin Owner
        for (layout in AppLayoutOption.entries) {
            AppLayoutPreferences.setLayout(appContext, layout)
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun authScreen_composesCleanly() {
        composeTestRule.setContent {
            VoxStageTheme {
                AuthScreen(
                    appConfig = AppConfig(),
                    testerNoticeMessage = null,
                    pendingAdminRelogin = false,
                    onAdminReloginHandled = {},
                    onAuthSuccess = {},
                    onTesterLoginStarted = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun testerAccount_togglesTiersAndDeletesAllDataOnLogOff() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val started = com.example.auth.TesterSessionManager.startTesterSession(
            context = appContext,
            rawUsername = "AlexTester",
            initialTier = com.example.auth.TesterTier.FREE
        ).getOrThrow()

        assertEquals("AlexTester", started.username)
        assertEquals(com.example.auth.TesterTier.FREE, started.tier)
        assertNotNull(com.example.auth.TesterSessionManager.getActiveSession(appContext))

        // Populate sandbox state and verify Free vs VOX Pro vs VIP Pro enforcement
        com.example.ui.screens.tester.TesterSandboxStore.ensureInitialized(
            sessionId = started.sessionId,
            username = started.username,
            tier = started.tier
        )
        assertTrue(com.example.ui.screens.tester.TesterSandboxStore.addPost("Hello from Free").isSuccess)
        assertTrue(com.example.ui.screens.tester.TesterSandboxStore.selectTheme(com.example.ui.theme.AppThemeOption.ROYAL_VIOLET).isFailure)
        assertTrue(com.example.ui.screens.tester.TesterSandboxStore.selectLayout(AppLayoutOption.SIDE_RAIL).isFailure)

        // Toggle to VOX Pro -> custom themes unlock, VIP layouts still locked
        com.example.ui.screens.tester.TesterSandboxStore.setTier(com.example.auth.TesterTier.VOX_PRO)
        com.example.auth.TesterSessionManager.updateTier(appContext, com.example.auth.TesterTier.VOX_PRO)
        assertTrue(com.example.ui.screens.tester.TesterSandboxStore.selectTheme(com.example.ui.theme.AppThemeOption.ROYAL_VIOLET).isSuccess)
        assertTrue(com.example.ui.screens.tester.TesterSandboxStore.selectLayout(AppLayoutOption.SIDE_RAIL).isFailure)

        // Toggle to VIP Pro -> VIP layouts & name colors unlock
        com.example.ui.screens.tester.TesterSandboxStore.setTier(com.example.auth.TesterTier.VIP_PRO)
        com.example.auth.TesterSessionManager.updateTier(appContext, com.example.auth.TesterTier.VIP_PRO)
        assertTrue(com.example.ui.screens.tester.TesterSandboxStore.selectLayout(AppLayoutOption.SIDE_RAIL).isSuccess)
        assertTrue(com.example.ui.screens.tester.TesterSandboxStore.selectNameColor("#00D4FF").isSuccess)

        // Log off -> everything created in the tester session must be completely deleted
        com.example.auth.TesterSessionManager.logOffAndDeleteAll(appContext)
        assertEquals(null, com.example.auth.TesterSessionManager.getActiveSession(appContext))
        val wiped = com.example.ui.screens.tester.TesterSandboxStore.state.value
        assertEquals("", wiped.sessionId)
        assertEquals("", wiped.username)
        assertTrue(wiped.posts.isEmpty())
        assertTrue(wiped.threads.isEmpty())
        assertTrue(wiped.reels.isEmpty())
        assertTrue(wiped.rooms.isEmpty())
        assertEquals(0, wiped.totalActionsCreated)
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
    fun chatsHomeScreen_adminPopulatedWithBellHistoryAndDuplicates_composesCleanly() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val adminUid = "admin_chats_smoke_1"
        DirectMessageNotificationHelper.recordBellNotification(
            context = appContext,
            currentUserId = adminUid,
            event = PostActivityNotificationEvent(
                id = "bell_smoke_1",
                postId = "post_1",
                actorId = "peer_1",
                actorName = "Peer One",
                title = "Peer One liked your reel",
                body = "Nice clip!",
                badgeEmoji = "❤️",
                isPicture = false,
                timestampMillis = System.currentTimeMillis()
            )
        )
        val duplicateThreadA = DirectThread(
            id = "dm_1",
            participantIds = listOf(adminUid, "peer_1"),
            userAId = adminUid,
            userAName = "Admin",
            userBId = "peer_1",
            userBName = "Peer One",
            lastMessageText = "Hey there!"
        )
        val duplicateStaff = DirectoryEntry(
            id = "staff_1",
            userId = "staff_1",
            displayName = "Support Agent",
            staffTier = StaffTier.SUPPORT.name
        )
        val duplicateTicket = SupportTicket(
            id = "ticket_1",
            requesterId = "peer_1",
            requesterName = "Peer One",
            subject = "Login help",
            details = "Testing support desk"
        )
        val duplicateReport = SafetyReport(
            id = "report_1",
            reporterId = "peer_2",
            targetUserId = "peer_3",
            targetName = "Reported User",
            status = ReportStatus.OPEN.name
        )
        composeTestRule.setContent {
            VoxStageTheme {
                Box(modifier = Modifier.size(width = 304.dp, height = 740.dp)) {
                    ChatsHomeScreen(
                    currentUserId = adminUid,
                    userProfile = UserProfile(
                        userId = adminUid,
                        displayName = "Admin",
                        handle = "@admin"
                    ),
                    staffCapabilities = StaffCapabilities(StaffTier.ADMIN, true),
                    directThreadsState = UiState.Success(listOf(duplicateThreadA, duplicateThreadA)),
                    friendships = emptyList(),
                    directoryEntries = listOf(duplicateStaff, duplicateStaff),
                    liveRoomsCount = 1,
                    isPublishingPost = false,
                    viewerIsAdultVerified = true,
                    openSafetyReports = listOf(duplicateReport, duplicateReport),
                    supportTickets = listOf(duplicateTicket, duplicateTicket),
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
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun bellNotificationHistory_handlesCorruptedPrefsAndPreservesReadHistory() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val uid = "bell_corrupt_recovery_uid"
        appContext.getSharedPreferences("voxstage_dm_notifications", Context.MODE_PRIVATE)
            .edit()
            .putString("bell_notif_history_json_$uid", "{not valid json!!!")
            .apply()

        DirectMessageNotificationHelper.loadBellNotificationsForUser(appContext, uid)
        assertTrue(DirectMessageNotificationHelper.recentPostActivities.value.isEmpty())

        DirectMessageNotificationHelper.recordBellNotification(
            context = appContext,
            currentUserId = uid,
            event = PostActivityNotificationEvent(
                id = "evt_1",
                postId = "post_evt_1",
                actorId = "u2",
                actorName = "Alex",
                title = "Alex liked your post",
                body = "Awesome!",
                badgeEmoji = "❤️",
                isPicture = false,
                timestampMillis = 1000L
            )
        )
        assertEquals(1, DirectMessageNotificationHelper.unreadPostActivityCount.value)

        DirectMessageNotificationHelper.markBellNotificationsSeen(appContext, uid, listOf("evt_1"))
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)
        assertEquals(1, DirectMessageNotificationHelper.recentPostActivities.value.size)

        // Reload from SharedPreferences and verify read item remains in bell history with 0 unread badge
        DirectMessageNotificationHelper.clearInMemoryBellState()
        DirectMessageNotificationHelper.loadBellNotificationsForUser(appContext, uid)
        assertEquals(1, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)
    }

    @Test
    fun keepAliveAndNotificationMonitor_doNotRecurseInfinitely() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        VoxStageApplication.ensureNotificationMonitorAlive(appContext, forceRebind = false)
        com.example.notifications.KeepAliveNotificationService.syncWithPrefs(appContext)
        VoxStageApplication.ensureNotificationMonitorAlive(appContext, forceRebind = true)
        com.example.notifications.KeepAliveNotificationService.syncWithPrefs(appContext)
    }

    @Test
    fun crashDiagnosticsStore_recordsReloadsAndDismissesBannerCleanly() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        com.example.security.CrashDiagnosticsStore.clear(appContext)
        com.example.security.CrashDiagnosticsStore.recordCrash(
            context = appContext,
            threadName = "main",
            throwable = IllegalStateException("Simulated post-login failure")
        )
        val reloaded = com.example.security.CrashDiagnosticsStore.load(appContext)
        assertNotNull(reloaded)
        assertTrue(reloaded!!.formattedForClipboard().contains("Simulated post-login failure"))

        composeTestRule.setContent {
            VoxStageTheme {
                com.example.ui.components.CrashDiagnosticsBanner()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crash_diagnostics_dismiss_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, com.example.security.CrashDiagnosticsStore.lastCrash.value)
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
