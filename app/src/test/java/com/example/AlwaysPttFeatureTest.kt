package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DirectThread
import com.example.data.ProTier
import com.example.data.UserProfile
import com.example.media.ActiveRoomSessionManager
import com.example.media.LivePttSessionManager
import com.example.notifications.DirectMessageNotificationPrefs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlwaysPttFeatureTest {

    private lateinit var context: Context
    private val testUserId = "user_always_ptt_test"

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        context = app
        ActiveRoomSessionManager.setForegroundRoomCamActive(false)
        ActiveRoomSessionManager.setForegroundRoomViewingLiveVideo(false)
        LivePttSessionManager.clearAllUserOptedInPttThreads()
        DirectMessageNotificationPrefs.setAlwaysPttThreadIds(context, testUserId, emptySet())
        LivePttSessionManager.loadAlwaysPttThreadsForUser(context, testUserId)
    }

    @After
    fun tearDown() {
        ActiveRoomSessionManager.setForegroundRoomCamActive(false)
        ActiveRoomSessionManager.setForegroundRoomViewingLiveVideo(false)
        LivePttSessionManager.clearAllUserOptedInPttThreads()
        DirectMessageNotificationPrefs.setAlwaysPttThreadIds(context, testUserId, emptySet())
        LivePttSessionManager.loadAlwaysPttThreadsForUser(context, testUserId)
    }

    @Test
    fun proTierAlwaysPttLimitsMatchFree1VoxPro3VipPro5() {
        val futureMs = System.currentTimeMillis() + 86_400_000L

        val freeUser = UserProfile(userId = testUserId, proMember = false, proTier = "FREE")
        val voxProUser = UserProfile(userId = testUserId, proMember = true, proExpiresAtMillis = futureMs, proTier = "PRO")
        val vipProUser = UserProfile(userId = testUserId, proMember = true, proExpiresAtMillis = futureMs, proTier = "VIP_PRO")

        assertEquals(1, ProTier.FREE.maxAlwaysPttDms)
        assertEquals(3, ProTier.PRO.maxAlwaysPttDms)
        assertEquals(5, ProTier.VIP_PRO.maxAlwaysPttDms)

        assertEquals(1, freeUser.maxAlwaysPttDms())
        assertEquals(3, voxProUser.maxAlwaysPttDms())
        assertEquals(5, vipProUser.maxAlwaysPttDms())
    }

    @Test
    fun freeTierBlocksSecondAlwaysPttDmUntilFirstIsDisabled() {
        val first = LivePttSessionManager.setThreadAlwaysPtt(
            context = context,
            threadId = "dm_1",
            enabled = true,
            userId = testUserId,
            maxAllowed = ProTier.FREE.maxAlwaysPttDms,
            tierLabel = ProTier.FREE.label
        )
        assertTrue(first.success)
        assertEquals(1, first.activeCount)
        assertTrue(LivePttSessionManager.isThreadAlwaysPtt("dm_1"))

        val second = LivePttSessionManager.setThreadAlwaysPtt(
            context = context,
            threadId = "dm_2",
            enabled = true,
            userId = testUserId,
            maxAllowed = ProTier.FREE.maxAlwaysPttDms,
            tierLabel = ProTier.FREE.label
        )
        assertFalse(second.success)
        assertNotNull(second.errorMessage)
        assertFalse(LivePttSessionManager.isThreadAlwaysPtt("dm_2"))

        val disableFirst = LivePttSessionManager.setThreadAlwaysPtt(
            context = context,
            threadId = "dm_1",
            enabled = false,
            userId = testUserId,
            maxAllowed = ProTier.FREE.maxAlwaysPttDms,
            tierLabel = ProTier.FREE.label
        )
        assertTrue(disableFirst.success)
        assertEquals(0, disableFirst.activeCount)

        val retrySecond = LivePttSessionManager.setThreadAlwaysPtt(
            context = context,
            threadId = "dm_2",
            enabled = true,
            userId = testUserId,
            maxAllowed = ProTier.FREE.maxAlwaysPttDms,
            tierLabel = ProTier.FREE.label
        )
        assertTrue(retrySecond.success)
        assertTrue(LivePttSessionManager.isThreadAlwaysPtt("dm_2"))
    }

    @Test
    fun voxProAllows3AndVipProAllows5AlwaysPttDms() {
        // VOX Pro: up to 3
        for (i in 1..3) {
            val res = LivePttSessionManager.setThreadAlwaysPtt(
                context = context,
                threadId = "pro_dm_$i",
                enabled = true,
                userId = testUserId,
                maxAllowed = ProTier.PRO.maxAlwaysPttDms,
                tierLabel = ProTier.PRO.label
            )
            assertTrue("Expected slot $i to succeed for VOX Pro", res.success)
        }
        val fourthPro = LivePttSessionManager.setThreadAlwaysPtt(
            context = context,
            threadId = "pro_dm_4",
            enabled = true,
            userId = testUserId,
            maxAllowed = ProTier.PRO.maxAlwaysPttDms,
            tierLabel = ProTier.PRO.label
        )
        assertFalse(fourthPro.success)
        assertEquals(3, fourthPro.activeCount)

        // VIP Pro: up to 5 (adds slots 4 & 5, blocks slot 6)
        for (i in 4..5) {
            val res = LivePttSessionManager.setThreadAlwaysPtt(
                context = context,
                threadId = "pro_dm_$i",
                enabled = true,
                userId = testUserId,
                maxAllowed = ProTier.VIP_PRO.maxAlwaysPttDms,
                tierLabel = ProTier.VIP_PRO.label
            )
            assertTrue("Expected slot $i to succeed for VIP Pro", res.success)
        }
        val sixthVip = LivePttSessionManager.setThreadAlwaysPtt(
            context = context,
            threadId = "pro_dm_6",
            enabled = true,
            userId = testUserId,
            maxAllowed = ProTier.VIP_PRO.maxAlwaysPttDms,
            tierLabel = ProTier.VIP_PRO.label
        )
        assertFalse(sixthVip.success)
        assertEquals(5, sixthVip.activeCount)
    }

    @Test
    fun detectsActiveVideoAndOtherPttSessionConflictsBeforeAutoConnect() {
        val otherThread = DirectThread(
            id = "dm_other",
            participantIds = listOf(testUserId, "peer_a"),
            participantNamesById = mapOf(testUserId to "Me", "peer_a" to "Alex"),
            pttEnabledUserIds = listOf(testUserId, "peer_a")
        )
        // Clear when nothing is active
        assertNull(
            LivePttSessionManager.detectActiveSessionConflictForAlwaysPtt(
                targetThreadId = "dm_target",
                currentUserId = testUserId,
                allThreads = listOf(otherThread)
            )
        )

        // Detects another opted-in PTT session
        LivePttSessionManager.markUserOptedInPttForThread("dm_other")
        val pttConflict = LivePttSessionManager.detectActiveSessionConflictForAlwaysPtt(
            targetThreadId = "dm_target",
            currentUserId = testUserId,
            allThreads = listOf(otherThread)
        )
        assertNotNull(pttConflict)
        assertTrue(pttConflict!!.contains("PTT session"))

        LivePttSessionManager.clearAllUserOptedInPttThreads()

        // Detects active foreground room video session
        ActiveRoomSessionManager.setForegroundRoomCamActive(true)
        val videoConflict = LivePttSessionManager.detectActiveSessionConflictForAlwaysPtt(
            targetThreadId = "dm_target",
            currentUserId = testUserId,
            allThreads = emptyList()
        )
        assertNotNull(videoConflict)
        assertTrue(videoConflict!!.contains("video"))
    }
}
