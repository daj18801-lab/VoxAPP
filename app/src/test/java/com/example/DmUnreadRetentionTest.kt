package com.example

import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.google.firebase.Timestamp
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DmUnreadRetentionTest {

    private val nowMs = 1_750_000_000_000L
    private val fifteenHoursAgoMs = nowMs - (15L * 60L * 60L * 1000L)

    private fun makeMsg(
        id: String,
        senderId: String,
        createdMs: Long,
        participants: List<String> = listOf("alice", "bob"),
        messageType: String = DirectMessage.TYPE_TEXT
    ): DirectMessage = DirectMessage(
        id = id,
        threadId = "thread_1",
        participantIds = participants,
        senderId = senderId,
        text = "Message $id",
        messageType = messageType,
        createdAt = Timestamp(Date(createdMs))
    )

    @Test
    fun protectsOnlyLastFiveUnreadMessagesWhenMoreThanFiveExist() {
        val thread = DirectThread(
            id = "thread_1",
            participantIds = listOf("alice", "bob"),
            unreadByUserIds = listOf("bob")
        )
        val messages = (1..8).map { idx ->
            makeMsg("m$idx", senderId = "alice", createdMs = fifteenHoursAgoMs + idx * 1_000L)
        }

        val protectedIds = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = thread,
            currentUserId = "alice",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )

        assertEquals(setOf("m4", "m5", "m6", "m7", "m8"), protectedIds)
        // Oldest 3 are expired and NOT protected
        assertTrue(messages[0].isExpired(nowMs))
        assertFalse(protectedIds.contains("m1"))
        assertFalse(protectedIds.contains("m2"))
        assertFalse(protectedIds.contains("m3"))
    }

    @Test
    fun allowsAutoDeleteOnceRecipientReadsChatWithReadReceiptsDisabled() {
        val threadUnread = DirectThread(
            id = "thread_1",
            participantIds = listOf("alice", "bob"),
            unreadByUserIds = listOf("bob"),
            readReceiptsDisabledByUserIds = listOf("bob")
        )
        val threadRead = threadUnread.copy(unreadByUserIds = emptyList())
        val messages = (1..5).map { idx ->
            makeMsg("m$idx", senderId = "alice", createdMs = fifteenHoursAgoMs + idx * 1_000L)
        }

        val protectedBeforeRead = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = threadUnread,
            currentUserId = "alice",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )
        val protectedAfterRead = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = threadRead,
            currentUserId = "alice",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )

        assertEquals(setOf("m1", "m2", "m3", "m4", "m5"), protectedBeforeRead)
        assertTrue(protectedAfterRead.isEmpty())
    }

    @Test
    fun mixedReadAndUnreadInLastFiveProtectsOnlyUnreadOnes() {
        val m1Time = fifteenHoursAgoMs
        val m2Time = fifteenHoursAgoMs + 1_000L
        val bobReadAfterM2 = fifteenHoursAgoMs + 5_000L
        val m3Time = fifteenHoursAgoMs + 10_000L
        val m4Time = fifteenHoursAgoMs + 11_000L
        val m5Time = fifteenHoursAgoMs + 12_000L

        val thread = DirectThread(
            id = "thread_1",
            participantIds = listOf("alice", "bob"),
            unreadByUserIds = listOf("bob"),
            readTimestampsByUserId = mapOf("bob" to bobReadAfterM2)
        )
        val messages = listOf(
            makeMsg("m1", "alice", m1Time),
            makeMsg("m2", "alice", m2Time),
            makeMsg("m3", "alice", m3Time),
            makeMsg("m4", "alice", m4Time),
            makeMsg("m5", "alice", m5Time)
        )

        val protectedIds = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = thread,
            currentUserId = "alice",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )

        assertEquals(setOf("m3", "m4", "m5"), protectedIds)
    }

    @Test
    fun groupDmProtectsLastFiveUntilAllRecipientsHaveRead() {
        val participants = listOf("alice", "bob", "carol")
        val threadCarolStillUnread = DirectThread(
            id = "group_1",
            isGroup = true,
            participantIds = participants,
            unreadByUserIds = listOf("carol"),
            readTimestampsByUserId = mapOf("bob" to (nowMs - 120_000L))
        )
        val threadAllRead = threadCarolStillUnread.copy(
            unreadByUserIds = emptyList(),
            readTimestampsByUserId = mapOf(
                "bob" to (nowMs - 120_000L),
                "carol" to (nowMs - 120_000L)
            )
        )
        val messages = (1..3).map { idx ->
            makeMsg("g$idx", "alice", fifteenHoursAgoMs + idx * 1_000L, participants = participants)
        }

        val protectedWhileCarolUnread = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = threadCarolStillUnread,
            currentUserId = "bob",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )
        val protectedAfterAllRead = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = threadAllRead,
            currentUserId = "bob",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )

        assertEquals(setOf("g1", "g2", "g3"), protectedWhileCarolUnread)
        assertTrue(protectedAfterAllRead.isEmpty())
    }

    @Test
    fun remoteReadGraceSparesMessagesBrieflyWhileOtherUserIsReading() {
        val justReadMs = nowMs - 5_000L
        val threadJustReadByBob = DirectThread(
            id = "thread_1",
            participantIds = listOf("alice", "bob"),
            unreadByUserIds = emptyList(),
            readTimestampsByUserId = mapOf("bob" to justReadMs)
        )
        val messages = listOf(makeMsg("m1", "alice", fifteenHoursAgoMs))

        val protectedForAliceDuringGrace = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = threadJustReadByBob,
            currentUserId = "alice",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )
        val protectedForAliceAfterGrace = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = threadJustReadByBob,
            currentUserId = "alice",
            nowMs = justReadMs + DirectMessage.POST_READ_REMOTE_PURGE_GRACE_MILLIS + 1_000L,
            includeRemoteReadGrace = true
        )

        assertEquals(setOf("m1"), protectedForAliceDuringGrace)
        assertTrue(protectedForAliceAfterGrace.isEmpty())
    }

    @Test
    fun systemNoticesDoNotConsumeProtectedTailSlots() {
        val thread = DirectThread(
            id = "thread_1",
            participantIds = listOf("alice", "bob"),
            unreadByUserIds = listOf("bob")
        )
        val messages = listOf(
            makeMsg("m1", "alice", fifteenHoursAgoMs + 1_000L),
            makeMsg("m2", "alice", fifteenHoursAgoMs + 2_000L),
            makeMsg("m3", "alice", fifteenHoursAgoMs + 3_000L),
            makeMsg("m4", "alice", fifteenHoursAgoMs + 4_000L),
            makeMsg("m5", "alice", fifteenHoursAgoMs + 5_000L),
            makeMsg("sys1", "alice", fifteenHoursAgoMs + 6_000L, messageType = DirectMessage.TYPE_SCREENSHOT)
        )

        val protectedIds = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = thread,
            currentUserId = "alice",
            nowMs = nowMs,
            includeRemoteReadGrace = true
        )

        assertEquals(setOf("m1", "m2", "m3", "m4", "m5"), protectedIds)
    }
}
