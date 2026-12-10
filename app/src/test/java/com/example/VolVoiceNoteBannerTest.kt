package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DirectThread
import com.example.media.LivePttSessionManager
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.VolVttIncomingDmBannerEvent
import com.example.notifications.VoxStageNotificationState
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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
import java.util.Date

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VolVoiceNoteBannerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
        LivePttSessionManager.clearVolumeDownVttTarget()
        VoxStageNotificationState.isAppInForeground = true
        VoxStageNotificationState.isLockScreenOpen = false
        VoxStageNotificationState.activeDmThreadId = null
        DirectMessageNotificationPrefs.setLockScreenDndEnabled(context, false)
    }

    @After
    fun tearDown() {
        LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
        LivePttSessionManager.clearVolumeDownVttTarget()
        VoxStageNotificationState.activeDmThreadId = null
        VoxStageNotificationState.isLockScreenOpen = false
    }

    @Test
    fun voiceNotePreviewHelpers_detectAndParseDuration() {
        assertTrue(VolVttIncomingDmBannerEvent.looksLikeVoiceNotePreview("🎤 Voice Note (12s)"))
        assertTrue(VolVttIncomingDmBannerEvent.looksLikeVoiceNotePreview("Voice note (1:05)"))
        assertTrue(VolVttIncomingDmBannerEvent.looksLikeVoiceNotePreview("Hidden Member: 🎤 Quick caption"))
        assertTrue(VolVttIncomingDmBannerEvent.looksLikeVoiceNotePreview("Audio message"))
        assertFalse(VolVttIncomingDmBannerEvent.looksLikeVoiceNotePreview("Hey, are you free?"))

        assertEquals(12L, VolVttIncomingDmBannerEvent.extractDurationSecFromPreview("🎤 Voice Note (12s)"))
        assertEquals(65L, VolVttIncomingDmBannerEvent.extractDurationSecFromPreview("🎤 Voice Note (1:05)"))
        assertEquals(0L, VolVttIncomingDmBannerEvent.extractDurationSecFromPreview("Hey there"))

        assertEquals("0:12", VolVttIncomingDmBannerEvent.formatDuration(12L))
        assertEquals("1:05", VolVttIncomingDmBannerEvent.formatDuration(65L))
        assertEquals("0:00", VolVttIncomingDmBannerEvent.formatDuration(0L))
    }

    @Test
    fun pinnedVoiceNoteDm_incomingVoiceNoteWhileViewingElsewhere_emitsPlayableBannerEvent() = runTest {
        val myUid = "user_me"
        val peerUid = "user_alex"
        val threadId = "dm_voice_note_banner_1"

        val selected = LivePttSessionManager.selectVolumeDownVoiceNoteTarget(
            context = context,
            threadId = threadId,
            peerName = "Alex",
            myUserId = myUid,
            myDisplayName = "Me"
        )
        assertTrue(selected)
        VoxStageNotificationState.isAppInForeground = true
        VoxStageNotificationState.activeDmThreadId = "some_other_dm"

        val emitted = MutableStateFlow<VolVttIncomingDmBannerEvent?>(null)
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            DirectMessageNotificationHelper.volVttIncomingDmBannerEvents.collect { ev ->
                emitted.value = ev
            }
        }

        val thread = DirectThread(
            id = threadId,
            participantIds = listOf(myUid, peerUid),
            participantNamesById = mapOf(myUid to "Me", peerUid to "Alex"),
            lastMessageSenderId = peerUid,
            lastMessageText = "🎤 Voice Note (18s)",
            updatedAt = Timestamp(Date(System.currentTimeMillis() + 5_000L)),
            unreadByUserIds = listOf(myUid)
        )

        DirectMessageNotificationHelper.notifyPrivateMessageIfNew(context, thread, myUid)

        val bannerEvent = emitted.value
        assertNotNull("Expected incoming banner event for pinned Voice Notes DM", bannerEvent)
        assertEquals(threadId, bannerEvent!!.threadId)
        assertEquals(peerUid, bannerEvent.senderUserId)
        assertTrue("Expected isVoiceNoteTarget = true", bannerEvent.isVoiceNoteTarget)
        assertTrue("Expected isVoiceNoteMessage = true", bannerEvent.isVoiceNoteMessage)
        assertEquals(18L, bannerEvent.voiceNoteDurationSec)

        collectorJob.cancel()
    }

    @Test
    fun pinnedVoiceNoteDm_whileAlreadyViewingThatDm_doesNotEmitBanner() = runTest {
        val myUid = "user_me"
        val peerUid = "user_sam"
        val threadId = "dm_voice_note_banner_2"

        LivePttSessionManager.selectVolumeDownVoiceNoteTarget(
            context = context,
            threadId = threadId,
            peerName = "Sam",
            myUserId = myUid,
            myDisplayName = "Me"
        )
        VoxStageNotificationState.isAppInForeground = true
        VoxStageNotificationState.activeDmThreadId = threadId

        val emitted = MutableStateFlow<VolVttIncomingDmBannerEvent?>(null)
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            DirectMessageNotificationHelper.volVttIncomingDmBannerEvents.collect { ev ->
                emitted.value = ev
            }
        }

        val thread = DirectThread(
            id = threadId,
            participantIds = listOf(myUid, peerUid),
            participantNamesById = mapOf(myUid to "Me", peerUid to "Sam"),
            lastMessageSenderId = peerUid,
            lastMessageText = "🎤 Voice Note (9s)",
            updatedAt = Timestamp(Date(System.currentTimeMillis() + 6_000L)),
            unreadByUserIds = listOf(myUid)
        )

        DirectMessageNotificationHelper.notifyPrivateMessageIfNew(context, thread, myUid)

        assertNull("Should not show floating banner while user is already viewing that DM", emitted.value)
        collectorJob.cancel()
    }

    @Test
    fun pinnedVoiceNoteDm_plainTextMessage_emitsNonVoiceNoteBanner() = runTest {
        val myUid = "user_me"
        val peerUid = "user_jordan"
        val threadId = "dm_voice_note_banner_3"

        LivePttSessionManager.selectVolumeDownVoiceNoteTarget(
            context = context,
            threadId = threadId,
            peerName = "Jordan",
            myUserId = myUid,
            myDisplayName = "Me"
        )
        VoxStageNotificationState.isAppInForeground = true
        VoxStageNotificationState.activeDmThreadId = null

        val emitted = MutableStateFlow<VolVttIncomingDmBannerEvent?>(null)
        val collectorJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            DirectMessageNotificationHelper.volVttIncomingDmBannerEvents.collect { ev ->
                emitted.value = ev
            }
        }

        val thread = DirectThread(
            id = threadId,
            participantIds = listOf(myUid, peerUid),
            participantNamesById = mapOf(myUid to "Me", peerUid to "Jordan"),
            lastMessageSenderId = peerUid,
            lastMessageText = "See you in 5 mins!",
            updatedAt = Timestamp(Date(System.currentTimeMillis() + 7_000L)),
            unreadByUserIds = listOf(myUid)
        )

        DirectMessageNotificationHelper.notifyPrivateMessageIfNew(context, thread, myUid)

        val bannerEvent = emitted.value
        assertNotNull("Expected banner for text message on pinned Voice Notes DM", bannerEvent)
        assertTrue(bannerEvent!!.isVoiceNoteTarget)
        assertFalse(bannerEvent.isVoiceNoteMessage)
        assertFalse(bannerEvent.hasPlayableVoiceNote())

        collectorJob.cancel()
    }
}
