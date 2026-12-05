package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DirectChatFastCache
import com.example.data.DirectThread
import com.example.media.LivePttSessionManager
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.PostActivityNotificationEvent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BellAdminAndVolumeVttTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        DirectMessageNotificationHelper.clearPostActivities()
        DirectMessageNotificationPrefs.setPostActivityNotifyEnabled(context, true)
    }

    @After
    fun tearDown() {
        DirectMessageNotificationHelper.clearPostActivities()
        LivePttSessionManager.clearForegroundPttTarget("dm_volume_vtt_test_thread")
        DirectMessageNotificationPrefs.setVolumeDownPttEnabled(context, false)
    }

    @Test
    fun bellNotification_markedReadAndDismissed_isNeverShownAgain() {
        val uid = "user_bell_test_1"
        val event = PostActivityNotificationEvent(
            id = "post_like_post42_actor9",
            postId = "post42",
            actorId = "actor9",
            actorName = "Alex",
            title = "Alex liked your post",
            body = "Nice photo",
            badgeEmoji = "❤️",
            isPicture = true
        )

        DirectMessageNotificationHelper.notifyPostActivity(context, uid, event)
        assertEquals(1, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(1, DirectMessageNotificationHelper.unreadPostActivityCount.value)

        // Seeing and closing the bell sheet marks the notification read and removes it
        DirectMessageNotificationHelper.markBellNotificationsSeen(context, uid, listOf(event.id))
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)
        assertTrue(DirectMessageNotificationPrefs.hasSeenBellNotification(context, uid, event.id))

        DirectMessageNotificationHelper.dismissSeenBellNotifications(context, uid, listOf(event.id))
        assertTrue(DirectMessageNotificationHelper.recentPostActivities.value.isEmpty())
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)

        // Re-delivering the same bell notification must be ignored permanently
        DirectMessageNotificationHelper.notifyPostActivity(context, uid, event)
        assertTrue(DirectMessageNotificationHelper.recentPostActivities.value.isEmpty())
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)
    }

    @Test
    fun directChatFastCache_staleClosedThreadEviction_allowsFreshStaffHelpOpen() {
        val adminUid = "admin_1"
        val threadId = "dm_help_thread_77"
        val staleResolved = DirectThread(
            id = threadId,
            staffHelpRequested = false,
            reportStaffAccessOpen = false
        )
        DirectChatFastCache.putThread(adminUid, staleResolved)
        assertFalse(DirectChatFastCache.getThread(adminUid, threadId)!!.hasStaffAccessOpen())

        DirectChatFastCache.removeThread(adminUid, threadId)
        assertNull(DirectChatFastCache.getThread(adminUid, threadId))

        val freshHelpOpen = DirectThread(
            id = threadId,
            staffHelpRequested = true,
            staffHelpReason = "Need admin help"
        )
        DirectChatFastCache.putThread(adminUid, freshHelpOpen)
        assertTrue(DirectChatFastCache.getThread(adminUid, threadId)!!.hasStaffAccessOpen())
    }

    @Test
    fun volumeDownKey_triggersForegroundDmVoiceToTextWhenEnabledAndNotInPtt() {
        val events = mutableListOf<Boolean>()
        val targetId = "dm_volume_vtt_test_thread"
        LivePttSessionManager.registerForegroundPttTarget(
            LivePttSessionManager.ForegroundPttTarget(
                id = targetId,
                canTransmit = { true },
                onSetTransmitting = { pressed -> events.add(pressed) }
            )
        )

        // Disabled -> Volume Down is not consumed
        DirectMessageNotificationPrefs.setVolumeDownPttEnabled(context, false)
        assertFalse(LivePttSessionManager.handleHardwarePttKey(context, true))
        assertTrue(events.isEmpty())

        // Enabled -> Volume Down press & release route to the DM Voice-to-Text target
        DirectMessageNotificationPrefs.setVolumeDownPttEnabled(context, true)
        assertTrue(LivePttSessionManager.handleHardwarePttKey(context, true))
        assertTrue(LivePttSessionManager.handleHardwarePttKey(context, false))
        assertEquals(listOf(true, false), events)
    }
}
