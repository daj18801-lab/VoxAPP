package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DirectThread
import com.example.media.LivePttSessionManager
import com.example.notifications.DirectMessageNotificationPrefs
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IncomingPttMuteToVttTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        DirectMessageNotificationPrefs.setIncomingPttMutedToVttEnabled(context, false)
        DirectMessageNotificationPrefs.setLockScreenDndEnabled(context, false)
        DirectMessageNotificationPrefs.setPttSilentModeEnabled(context, false)
        LivePttSessionManager.syncAudioPrefs(context)
    }

    @After
    fun tearDown() {
        LivePttSessionManager.setIncomingPttMutedToVtt(context, false)
    }

    @Test
    fun toggleIncomingPttMutedToVtt_persistsAndRestoresState() {
        assertFalse(LivePttSessionManager.isIncomingPttMutedToVtt.value)

        LivePttSessionManager.toggleIncomingPttMutedToVtt(context)
        assertTrue(LivePttSessionManager.isIncomingPttMutedToVtt.value)
        assertTrue(DirectMessageNotificationPrefs.isIncomingPttMutedToVttEnabled(context))
        assertTrue(LivePttSessionManager.threadDndActiveForMe.value)

        // Simulate app restart preference reload
        LivePttSessionManager.syncAudioPrefs(context)
        assertTrue(LivePttSessionManager.isIncomingPttMutedToVtt.value)

        LivePttSessionManager.toggleIncomingPttMutedToVtt(context)
        assertFalse(LivePttSessionManager.isIncomingPttMutedToVtt.value)
        assertFalse(DirectMessageNotificationPrefs.isIncomingPttMutedToVttEnabled(context))
    }

    @Test
    fun mutedRecipientInPttDndUserIds_forcesSenderPttToVoiceToTextInDmAndAutoTranscribesInGroup() {
        val senderUid = "user_sender"
        val mutedReceiverUid = "user_muted_me"
        val liveListenerUid = "user_live_other"

        // 1-on-1 DM: receiver muted incoming PTT -> sender has no live audio listener & must send VTT
        val oneOnOne = DirectThread(
            id = "dm_mute_vtt_1",
            participantIds = listOf(senderUid, mutedReceiverUid),
            pttEnabledUserIds = listOf(senderUid, mutedReceiverUid),
            pttDndUserIds = listOf(mutedReceiverUid)
        )
        assertFalse(oneOnOne.hasAnyLiveAudioListenerOtherThan(senderUid))
        assertTrue(oneOnOne.shouldForceVoiceToTextOnlyFrom(senderUid))
        assertTrue(oneOnOne.shouldAutoTranscribePttFrom(senderUid))
        assertTrue(oneOnOne.areAllOtherParticipantsInDnd(senderUid))

        // Group DM: one member muted incoming PTT, another listening live -> sender still auto-transcribes to VTT
        val groupDm = DirectThread(
            id = "dm_mute_vtt_group",
            isGroup = true,
            participantIds = listOf(senderUid, mutedReceiverUid, liveListenerUid),
            pttEnabledUserIds = listOf(senderUid, mutedReceiverUid, liveListenerUid),
            pttDndUserIds = listOf(mutedReceiverUid)
        )
        assertTrue(groupDm.hasAnyLiveAudioListenerOtherThan(senderUid))
        assertTrue(groupDm.shouldAutoTranscribePttFrom(senderUid))
        assertFalse(groupDm.areAllOtherParticipantsInDnd(senderUid))
    }
}
