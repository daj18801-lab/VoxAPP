package com.example

import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.components.StaffUserQuickController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoAndStaffBlockTest {

    @Test
    fun staffQuickController_resolvesBlockedStateAndTogglesBlockUnblock() {
        val blockedSet = mutableListOf<String>()
        val blockCalls = mutableListOf<Pair<String, String>>()
        val unblockCalls = mutableListOf<Pair<String, String>>()

        val controller = StaffUserQuickController(
            scope = CoroutineScope(Dispatchers.Unconfined),
            staffCapabilitiesProvider = { StaffCapabilities(tier = StaffTier.ADMIN) },
            currentUserIdProvider = { "admin_1" },
            isAppOwnerProvider = { true },
            allUsersProvider = {
                listOf(
                    UserProfile(userId = "user_42", displayName = "Jordan")
                )
            },
            directoryEntriesProvider = { emptyList() },
            staffRolesProvider = { emptyList() },
            moderationFilesProvider = { emptyList() },
            liveRoomsProvider = { emptyList() },
            businessUserIdsProvider = { emptySet() },
            onObserveUserFileNotes = { emptyFlow() },
            onDeleteUserFileNote = { _, _, _ -> },
            onResolveInvestigation = { _, _, _, _, _ -> },
            onLoadUserProfile = { null },
            onAdminEditUser = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
            onSetUserStaffTier = { _, _, _, _ -> },
            onSuspendUser = { _, _, _, _ -> },
            onAdminRemoveUserSuspension = { _, _ -> },
            onUpdateUserFeatureRestrictions = { _, _, _, _, _, _ -> },
            onToggleMessagingDisabled = { _, _, _ -> },
            onSendDirectAlert = { _, _, _, _, _ -> },
            onSendUserToRoom = { _, _, _, _, _ -> },
            onSendUserToSupportChat = { _, _, _, _ -> },
            onAdminRevokeBusinessAccount = { _, _, _ -> },
            onSubmitSupportSuspensionRequest = { _, _, _, _ -> },
            onSubmitBusinessApprovalRequest = { _, _, _, _, _ -> },
            onLiftPttSuspension = { _, _ -> },
            onSuspendUserPtt24h = { _, _, _ -> },
            onGrantAppPerk = { _, _, _, _, _, _, _ -> },
            onReportOwnerTamperAttempt = { _, _ -> },
            blockedUserIdsProvider = { blockedSet.toList() },
            onBlockUser = { uid, name ->
                blockCalls.add(uid to name)
                blockedSet.add(uid)
            },
            onUnblockUser = { uid, name ->
                unblockCalls.add(uid to name)
                blockedSet.remove(uid)
            }
        )

        val initialSnap = controller.resolveSnapshot("user_42", "Jordan", StaffTier.USER)
        assertFalse(initialSnap.isBlockedByViewer)

        controller.toggleBlockUser(initialSnap)
        assertEquals(listOf("user_42" to "Jordan"), blockCalls)

        val blockedSnap = controller.resolveSnapshot("user_42", "Jordan", StaffTier.USER)
        assertTrue(blockedSnap.isBlockedByViewer)

        controller.toggleBlockUser(blockedSnap)
        assertEquals(listOf("user_42" to "Jordan"), unblockCalls)

        val selfSnap = controller.resolveSnapshot("admin_1", "Admin", StaffTier.ADMIN)
        controller.toggleBlockUser(selfSnap)
        assertEquals(1, blockCalls.size)
        assertEquals(1, unblockCalls.size)
    }
}
