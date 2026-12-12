package com.example

import android.content.Context
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.test.core.app.ApplicationProvider
import com.example.data.DirectChatFastCache
import com.example.data.DirectThread
import com.example.media.FastSpeechCaptureHelper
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
    fun bellNotification_seenStaysInHistory_onlyAlertsOnNew() {
        val uid = "user_bell_test_1"
        DirectMessageNotificationHelper.clearPostActivities(context, uid)
        val firstEvent = PostActivityNotificationEvent(
            id = "post_like_post42_actor9",
            postId = "post42",
            actorId = "actor9",
            actorName = "Alex",
            title = "Alex liked your post",
            body = "Nice photo",
            badgeEmoji = "❤️",
            isPicture = true,
            timestampMillis = 1_000L
        )

        // All users always get in-app bell notifications even if setPostActivityNotifyEnabled(false) is called
        DirectMessageNotificationPrefs.setPostActivityNotifyEnabled(context, false)
        assertTrue(DirectMessageNotificationPrefs.isPostActivityNotifyEnabled(context))

        DirectMessageNotificationHelper.notifyPostActivity(context, uid, firstEvent)
        assertEquals(1, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(1, DirectMessageNotificationHelper.unreadPostActivityCount.value)

        // Opening the bell marks the notification seen: alert badge drops to 0, but item stays in history
        DirectMessageNotificationHelper.markBellNotificationsSeen(context, uid, listOf(firstEvent.id))
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)
        assertTrue(DirectMessageNotificationPrefs.hasSeenBellNotification(context, uid, firstEvent.id))
        assertEquals(1, DirectMessageNotificationHelper.recentPostActivities.value.size)

        // Re-delivering the same notification must NOT re-alert or duplicate it
        DirectMessageNotificationHelper.notifyPostActivity(context, uid, firstEvent)
        assertEquals(1, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)

        // Reloading from disk keeps the seen notification visible with 0 unread alerts
        DirectMessageNotificationHelper.clearInMemoryBellState()
        DirectMessageNotificationHelper.loadBellNotificationsForUser(context, uid)
        assertEquals(1, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(0, DirectMessageNotificationHelper.unreadPostActivityCount.value)

        // A brand-new notification alerts ONLY for the new item (unread = 1, total history = 2)
        val secondEvent = firstEvent.copy(
            id = "post_comment_post42_c2",
            title = "Jordan commented on your post",
            badgeEmoji = "💬",
            timestampMillis = 2_000L
        )
        DirectMessageNotificationHelper.notifyPostActivity(context, uid, secondEvent)
        assertEquals(2, DirectMessageNotificationHelper.recentPostActivities.value.size)
        assertEquals(1, DirectMessageNotificationHelper.unreadPostActivityCount.value)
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

    @Test
    fun fastSpeechCaptureHelper_buildsLowLatencyIntentAndHandlesFallbacks() {
        FastSpeechCaptureHelper.resetCachedCapabilitiesForTest()

        val intent = FastSpeechCaptureHelper.buildFastSpeechIntent(
            context = context,
            useOnDevice = true
        )
        assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, intent.action)
        assertTrue(intent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
        assertEquals(1, intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, -1))
        assertTrue(intent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false))
        assertEquals(350L, intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, -1L))
        assertEquals(950L, intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, -1L))
        assertEquals(700L, intent.getLongExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, -1L))

        assertTrue(FastSpeechCaptureHelper.matchesLocaleList("en-US", listOf("en-US", "es-ES")))
        assertTrue(FastSpeechCaptureHelper.matchesLocaleList("en_US", listOf("en-gb")))
        assertFalse(FastSpeechCaptureHelper.matchesLocaleList("en-US", listOf("fr-FR", "de-DE")))

        assertTrue(FastSpeechCaptureHelper.isPipeFailureError(SpeechRecognizer.ERROR_AUDIO, pipeHadVoiceEnergy = false))
        assertTrue(FastSpeechCaptureHelper.isPipeFailureError(SpeechRecognizer.ERROR_NO_MATCH, pipeHadVoiceEnergy = true))
        assertFalse(FastSpeechCaptureHelper.isPipeFailureError(SpeechRecognizer.ERROR_NO_MATCH, pipeHadVoiceEnergy = false))

        FastSpeechCaptureHelper.markAudioSourcePipeUnsupported()
        assertFalse(FastSpeechCaptureHelper.canUseInstantAudioPipe(isVttOnly = true, useBluetoothMic = false))

        FastSpeechCaptureHelper.markOnDeviceUnsupported()
        assertFalse(FastSpeechCaptureHelper.shouldPreferOnDevice(context))

        FastSpeechCaptureHelper.resetCachedCapabilitiesForTest()
    }
}
