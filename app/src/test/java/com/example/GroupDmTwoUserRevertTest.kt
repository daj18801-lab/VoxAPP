package com.example

import com.example.data.DirectThread
import com.example.data.StaffTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupDmTwoUserRevertTest {

    @Test
    fun regularGroupDmWithTwoUsers_isTreatedAsNormalDmAndFlaggedForRevert() {
        val thread = DirectThread(
            id = "dm_reverted",
            isGroup = true,
            groupName = "Weekend Squad",
            participantIds = listOf("uid_alice", "uid_carol"),
            participantNamesById = mapOf(
                "uid_alice" to "Alice",
                "uid_carol" to "Carol"
            ),
            // Stale userBId from before Bob left
            userAId = "uid_alice",
            userAName = "Alice",
            userBId = "uid_bob",
            userBName = "Bob"
        )

        assertTrue(thread.shouldRevertGroupToDirectDm())
        assertFalse(thread.isGroupConversation())
        assertEquals("uid_carol", thread.otherUserId("uid_alice"))
        assertEquals("Carol", thread.otherName("uid_alice"))
        assertEquals("Carol", thread.displayTitle("uid_alice"))
        assertEquals("Alice", thread.displayTitle("uid_carol"))
        assertFalse(thread.isGroupAdmin("uid_alice"))
        assertFalse(thread.isBroadcastOnlyEnabled())
    }

    @Test
    fun regularGroupDmWithThreeUsers_staysGroupDm() {
        val thread = DirectThread(
            id = "dm_three",
            isGroup = true,
            groupName = "Weekend Squad",
            participantIds = listOf("uid_alice", "uid_bob", "uid_carol"),
            participantNamesById = mapOf(
                "uid_alice" to "Alice",
                "uid_bob" to "Bob",
                "uid_carol" to "Carol"
            ),
            groupAdminId = "uid_alice"
        )

        assertFalse(thread.shouldRevertGroupToDirectDm())
        assertTrue(thread.isGroupConversation())
        assertEquals("Weekend Squad", thread.displayTitle("uid_alice"))
        assertTrue(thread.isGroupAdmin("uid_alice"))
    }

    @Test
    fun companyGroupDmWithTwoUsers_staysGroupDm() {
        val companyThread = DirectThread(
            id = "company_owner_1",
            isGroup = true,
            companyOwnerId = "owner_1",
            groupName = "Acme Team",
            participantIds = listOf("owner_1", "emp_1"),
            participantNamesById = mapOf(
                "owner_1" to "Boss",
                "emp_1" to "Alex"
            ),
            groupAdminId = "owner_1"
        )

        assertFalse(companyThread.shouldRevertGroupToDirectDm())
        assertTrue(companyThread.isGroupConversation())
        assertEquals("Acme Team", companyThread.displayTitle("owner_1"))
    }

    @Test
    fun normalTwoUserDm_doesNotNeedRevert() {
        val dm = DirectThread(
            id = "uid_a_uid_b",
            isGroup = false,
            participantIds = listOf("uid_a", "uid_b"),
            userAId = "uid_a",
            userAName = "Alice",
            userAColorHex = "#0088FF",
            userATier = StaffTier.USER.name,
            userBId = "uid_b",
            userBName = "Bob",
            userBColorHex = "#FF5500",
            userBTier = StaffTier.SUPPORT.name
        )

        assertFalse(dm.shouldRevertGroupToDirectDm())
        assertFalse(dm.isGroupConversation())
        assertEquals("uid_b", dm.otherUserId("uid_a"))
        assertEquals("#FF5500", dm.otherColorHex("uid_a"))
        assertEquals(StaffTier.SUPPORT, dm.otherTier("uid_a"))
    }
}
