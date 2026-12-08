package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminUserHistoryBundle
import com.example.data.AdminUserPerkEdits
import com.example.data.AlertSeverity
import com.example.data.AppPerkType
import com.example.data.BusinessApprovalAction
import com.example.data.ChatRoom
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.RestrictableFeature
import com.example.data.StaffCapabilities
import com.example.data.StaffRole
import com.example.data.StaffTier
import com.example.data.UserActivityLimitPeek
import com.example.data.UserCurrentSessionsSnapshot
import com.example.data.UserFileNote
import com.example.data.UserModerationFile
import com.example.data.UserProfile
import com.example.media.LivePttSessionManager
import com.example.ui.screens.EditUserAdminDialog
import com.example.ui.screens.SendOrEditAlertDialog
import com.example.ui.screens.SendUserToRoomDialog
import com.example.ui.screens.SuspendUserDialog
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Snapshot of a target user's moderation/staff state used to render the full Admin & Support
 * quick controls directly inside the Chat Room and DM user-list long-press popup.
 */
data class StaffUserQuickSnapshot(
    val userId: String,
    val displayName: String,
    val tier: StaffTier,
    val isPrimaryOwner: Boolean,
    val isBusinessAccount: Boolean,
    val isGloballyBanned: Boolean,
    val isCurrentlySuspended: Boolean,
    val isMessagingDisabled: Boolean,
    val fileReportCount: Int,
    val protectOwnerFromCaller: Boolean,
    val pttSuspendedUntilMillis: Long = 0L,
    val isPttSuspended: Boolean = false,
    val suspensionReason: String = "",
    val activeUnlimitedPasses: Map<String, Long> = emptyMap(),
    val isBlockedByViewer: Boolean = false
)

/**
 * Target metadata for opening the standalone Staff / Admin Quick Controls menu directly
 * from a user's mini profile sheet on any screen.
 */
data class StaffQuickMenuTarget(
    val userId: String,
    val displayName: String,
    val colorHex: String = "#0088FF",
    val photoBase64: String = "",
    val tier: StaffTier = StaffTier.USER,
    val roleSubtitle: String = "",
    val lastSeenLabel: String? = null
)

/**
 * Shared controller provided via [LocalStaffUserQuickActions] at the root of the app so
 * Admins and Support Staff get the full Admin Console -> Users control suite right from
 * any Chat Room user list or DM / Group DM user list long-press popup.
 */
@Stable
class StaffUserQuickController(
    private val scope: CoroutineScope,
    val staffCapabilitiesProvider: () -> StaffCapabilities,
    val currentUserIdProvider: () -> String,
    val isAppOwnerProvider: () -> Boolean,
    val allUsersProvider: () -> List<UserProfile>,
    val directoryEntriesProvider: () -> List<DirectoryEntry>,
    val staffRolesProvider: () -> List<StaffRole>,
    val moderationFilesProvider: () -> List<UserModerationFile>,
    val liveRoomsProvider: () -> List<ChatRoom>,
    val businessUserIdsProvider: () -> Set<String>,
    val onObserveUserFileNotes: (targetUserId: String) -> Flow<List<UserFileNote>>,
    val onAddStaffNoteToUserFile: (targetUserId: String, targetName: String, noteText: String, onSaved: () -> Unit) -> Unit = { _, _, _, _ -> },
    val onUpdateUserFileNote: (targetUserId: String, targetName: String, noteId: String, updatedText: String, onSaved: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    val onDeleteUserFileNote: (targetUserId: String, targetName: String, noteId: String) -> Unit,
    val onResolveInvestigation: (
        targetUserId: String,
        targetName: String,
        resolutionNote: String,
        resetReportCount: Boolean,
        onResolved: () -> Unit
    ) -> Unit,
    val onLoadUserProfile: suspend (targetUserId: String) -> UserProfile?,
    val onAdminEditUser: (
        targetUserId: String,
        displayName: String,
        handle: String,
        bio: String,
        globallyBanned: Boolean,
        disableCreateRoom: Boolean,
        disableEnterRoom: Boolean,
        disableMic: Boolean,
        disableVideo: Boolean,
        suspendedUntilMillis: Long,
        suspensionReason: String,
        pointsBalance: Long?,
        proLifetime: Boolean?,
        disableMessaging: Boolean,
        perkEdits: AdminUserPerkEdits
    ) -> Unit,
    val onSetUserStaffTier: (
        targetUserId: String,
        targetName: String,
        tier: StaffTier,
        canEnterInvisible: Boolean
    ) -> Unit,
    val onSuspendUser: (targetUserId: String, targetName: String, durationMinutes: Long, reason: String) -> Unit,
    val onAdminRemoveUserSuspension: (targetUserId: String, targetName: String) -> Unit,
    val onUpdateUserFeatureRestrictions: (
        targetUserId: String,
        targetName: String,
        disabledFeatures: List<String>?,
        featureSuspensions: Map<String, Long>,
        reason: String,
        onSaved: () -> Unit
    ) -> Unit,
    val onToggleMessagingDisabled: (targetUserId: String, targetName: String, disabled: Boolean) -> Unit,
    val onSendDirectAlert: (
        targetUserId: String,
        targetName: String,
        title: String,
        message: String,
        severity: AlertSeverity
    ) -> Unit,
    val onSendUserToRoom: (targetUserId: String, targetName: String, targetRoom: ChatRoom, fromRoomId: String, reason: String) -> Unit,
    val onSendUserToSupportChat: (
        targetUser: DirectoryEntry,
        supportMember: DirectoryEntry,
        reason: String,
        onSent: () -> Unit
    ) -> Unit,
    val onAdminRevokeBusinessAccount: (targetUserId: String, targetName: String, reason: String) -> Unit,
    val onSubmitSupportSuspensionRequest: (
        targetUserId: String,
        targetName: String,
        reason: String,
        onSubmitted: () -> Unit
    ) -> Unit,
    val onSubmitBusinessApprovalRequest: (
        targetUserId: String,
        targetName: String,
        action: BusinessApprovalAction,
        reason: String,
        onSubmitted: () -> Unit
    ) -> Unit,
    val onLiftPttSuspension: (targetUserId: String, targetName: String) -> Unit,
    val onSuspendUserPtt24h: (targetUserId: String, targetName: String, reason: String) -> Unit,
    val onGrantAppPerk: (
        targetUserId: String,
        targetName: String,
        perkType: AppPerkType,
        detailValue: String,
        pointsAmount: Long,
        reason: String,
        onGranted: () -> Unit
    ) -> Unit,
    val onReportOwnerTamperAttempt: (ownerUserId: String, attemptedAction: String) -> Unit,
    val onForceDisconnectUserSessions: (targetUserId: String, targetName: String, reason: String, onDone: () -> Unit) -> Unit = { _, _, _, onDone -> onDone() },
    val onLoadAdminUserHistory: suspend (targetUserId: String) -> Result<AdminUserHistoryBundle> = { Result.failure(IllegalStateException("Not configured")) },
    val onLoadActivityLimitPeek: suspend (targetUserId: String) -> Result<UserActivityLimitPeek> = { Result.failure(IllegalStateException("Not configured")) },
    val onLoadUserCurrentSessions: suspend (targetUserId: String) -> Result<UserCurrentSessionsSnapshot> = { Result.failure(IllegalStateException("Not configured")) },
    val onStartInvisiblePttListenIn: (threadId: String, title: String) -> Unit = { _, _ -> },
    val onLoadUserDirectThreadsInvisible: suspend (targetUserId: String) -> Result<List<DirectThread>> = { Result.failure(IllegalStateException("Not configured")) },
    val onLoadDirectThreadMessagesInvisible: suspend (threadId: String) -> Result<List<DirectMessage>> = { Result.failure(IllegalStateException("Not configured")) },
    val blockedUserIdsProvider: () -> List<String> = { emptyList() },
    val onBlockUser: (targetUserId: String, targetName: String) -> Unit = { _, _ -> },
    val onUnblockUser: (targetUserId: String, targetName: String) -> Unit = { _, _ -> }
) {
    val isAdmin: Boolean
        get() = staffCapabilitiesProvider().isAdmin

    val isSupport: Boolean
        get() = staffCapabilitiesProvider().isSupport

    val isStaff: Boolean
        get() = staffCapabilitiesProvider().isStaff

    internal var activeNotesFile by mutableStateOf<UserModerationFile?>(null)
    internal var resolvingInvestigationFile by mutableStateOf<UserModerationFile?>(null)
    internal var quickMenuTarget by mutableStateOf<StaffQuickMenuTarget?>(null)
    internal var quickMenuReportsTarget by mutableStateOf<Pair<String, String>?>(null)

    internal var editingTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var editingLoadedProfile by mutableStateOf<UserProfile?>(null)
    internal var isLoadingEditProfile by mutableStateOf(false)

    internal var featureRestrictionsTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var featureRestrictionsLoadedProfile by mutableStateOf<UserProfile?>(null)
    internal var isLoadingRestrictionsProfile by mutableStateOf(false)

    internal var suspendingTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var alertingTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var sendingToRoomTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var sendingToSupportTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var revokingBusinessTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var requestingSuspensionTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var requestingBusinessApprovalTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var grantingPassTarget by mutableStateOf<Pair<String, String>?>(null)
    internal var forceDisconnectTarget by mutableStateOf<StaffUserQuickSnapshot?>(null)
    internal var adminHistoryTarget by mutableStateOf<StaffUserQuickSnapshot?>(null)
    internal var adminHistoryBundle by mutableStateOf<AdminUserHistoryBundle?>(null)
    internal var isLoadingAdminHistory by mutableStateOf(false)
    internal var activityPeekTarget by mutableStateOf<StaffUserQuickSnapshot?>(null)
    internal var activityPeekData by mutableStateOf<UserActivityLimitPeek?>(null)
    internal var isLoadingActivityPeek by mutableStateOf(false)
    internal var sessionsInspectTarget by mutableStateOf<UserProfile?>(null)
    internal var invisibleDmListTarget by mutableStateOf<UserProfile?>(null)
    internal var invisibleDmHistorySelection by mutableStateOf<Pair<UserProfile, DirectThread>?>(null)

    internal val lastSelectedTabByUserId = mutableStateMapOf<String, String>()

    val hasActiveSubWindow: Boolean
        get() = activeNotesFile != null ||
            resolvingInvestigationFile != null ||
            editingTarget != null ||
            featureRestrictionsTarget != null ||
            suspendingTarget != null ||
            alertingTarget != null ||
            sendingToRoomTarget != null ||
            sendingToSupportTarget != null ||
            revokingBusinessTarget != null ||
            requestingSuspensionTarget != null ||
            requestingBusinessApprovalTarget != null ||
            grantingPassTarget != null ||
            forceDisconnectTarget != null ||
            adminHistoryTarget != null ||
            activityPeekTarget != null ||
            sessionsInspectTarget != null ||
            invisibleDmListTarget != null ||
            invisibleDmHistorySelection != null ||
            quickMenuReportsTarget != null

    fun resolveSnapshot(
        targetUserId: String,
        fallbackName: String,
        fallbackTier: StaffTier,
        liveProfileOverride: UserProfile? = null
    ): StaffUserQuickSnapshot {
        val allUsers = allUsersProvider()
        val directoryEntries = directoryEntriesProvider()
        val staffRoles = staffRolesProvider()
        val moderationFiles = moderationFilesProvider()
        val businessIds = businessUserIdsProvider()

        val profile = liveProfileOverride ?: allUsers.firstOrNull { it.userId == targetUserId }
        val directory = directoryEntries.firstOrNull { it.userId == targetUserId }
        val role = staffRoles.firstOrNull { it.userId == targetUserId }
        val modFile = moderationFiles.firstOrNull { it.userId == targetUserId }

        val resolvedName = profile?.displayName?.ifBlank { null }
            ?: directory?.displayName?.ifBlank { null }
            ?: fallbackName.ifBlank { "User" }
        val resolvedTier = role?.tierEnum() ?: fallbackTier
        val isPrimaryOwner = role?.email?.equals(PRIMARY_OWNER_EMAIL, ignoreCase = true) == true
        val protectOwner = isPrimaryOwner && !isAppOwnerProvider() && targetUserId != currentUserIdProvider()
        val isBusiness = businessIds.contains(targetUserId) ||
            profile?.isBusinessAccount() == true ||
            directory?.isBusinessAccount() == true
        val nowMs = System.currentTimeMillis()
        val isSuspended = (profile?.suspendedUntilMillis ?: 0L) > nowMs ||
            modFile?.isCurrentlySuspended() == true
        val pttSuspUntil = profile?.featureSuspendedUntilMillis(RestrictableFeature.PTT) ?: 0L
        val isPttSusp = pttSuspUntil > nowMs
        val activePasses = profile?.unlimitedMediaPasses?.filterValues { it > nowMs }.orEmpty()

        return StaffUserQuickSnapshot(
            userId = targetUserId,
            displayName = resolvedName,
            tier = resolvedTier,
            isPrimaryOwner = isPrimaryOwner,
            isBusinessAccount = isBusiness,
            isGloballyBanned = profile?.globallyBanned == true,
            isCurrentlySuspended = isSuspended,
            isMessagingDisabled = profile?.disableMessaging == true || directory?.disableMessaging == true,
            fileReportCount = modFile?.reportCount ?: 0,
            protectOwnerFromCaller = protectOwner,
            pttSuspendedUntilMillis = pttSuspUntil,
            isPttSuspended = isPttSusp,
            suspensionReason = profile?.suspensionReason.orEmpty(),
            activeUnlimitedPasses = activePasses,
            isBlockedByViewer = blockedUserIdsProvider().contains(targetUserId)
        )
    }

    private fun checkOwnerProtection(snapshot: StaffUserQuickSnapshot, attemptedAction: String): Boolean {
        if (snapshot.protectOwnerFromCaller) {
            onReportOwnerTamperAttempt(snapshot.userId, attemptedAction)
            return true
        }
        return false
    }

    fun openUserFileNotes(snapshot: StaffUserQuickSnapshot) {
        val existing = moderationFilesProvider().firstOrNull { it.userId == snapshot.userId }
        activeNotesFile = existing ?: UserModerationFile(
            id = snapshot.userId,
            userId = snapshot.userId,
            targetName = snapshot.displayName
        )
    }

    /**
     * Staff & Admin: opens confirmation to drop any stuck audio, voice call, video call,
     * room media, or PTT session for [snapshot] so they reconnect cleanly.
     */
    fun openForceDisconnectSession(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        if (checkOwnerProtection(snapshot, "Attempted to force-disconnect App Owner's sessions")) return
        if (!isAdmin && snapshot.tier == StaffTier.ADMIN) return
        forceDisconnectTarget = snapshot
    }

    /**
     * Admin-only (never Support Staff): opens live PTT, Voice, and Video sessions snapshot
     * with invisible PTT listen-in capability.
     */
    fun openUserCurrentSessions(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        val existing = allUsersProvider().firstOrNull { it.userId == snapshot.userId }
        sessionsInspectTarget = existing ?: UserProfile(
            userId = snapshot.userId,
            displayName = snapshot.displayName
        )
    }

    /**
     * Admin-only (never Support Staff): opens read-only invisible DM thread list for [snapshot].
     */
    fun openInvisibleUserDms(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        val existing = allUsersProvider().firstOrNull { it.userId == snapshot.userId }
        invisibleDmHistorySelection = null
        invisibleDmListTarget = existing ?: UserProfile(
            userId = snapshot.userId,
            displayName = snapshot.displayName
        )
    }

    /**
     * Admin-only: opens the single-screen Admin Note & History Lookup dossier showing
     * recent bans, mutes, safety reports, perk grants, and live internal notes.
     */
    fun openAdminHistoryLookup(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        adminHistoryTarget = snapshot
        adminHistoryBundle = null
        refreshAdminHistoryLookup(snapshot.userId)
    }

    internal fun refreshAdminHistoryLookup(targetUserId: String) {
        if (!isAdmin) return
        isLoadingAdminHistory = true
        scope.launch {
            val loaded = runCatching { onLoadAdminUserHistory(targetUserId).getOrNull() }.getOrNull()
            if (adminHistoryTarget?.userId == targetUserId) {
                adminHistoryBundle = loaded ?: AdminUserHistoryBundle(
                    userId = targetUserId,
                    profile = allUsersProvider().firstOrNull { it.userId == targetUserId },
                    moderationFile = moderationFilesProvider().firstOrNull { it.userId == targetUserId }
                )
                isLoadingAdminHistory = false
            }
        }
    }

    /**
     * Staff & Admin quiet read-only Activity & Limit Peek: loads 24h message/PTT counts,
     * remaining tier minutes & weekly stories, active cooldowns, and report history without notifying the user.
     */
    fun openActivityLimitPeek(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        activityPeekTarget = snapshot
        activityPeekData = null
        refreshActivityLimitPeek(snapshot.userId)
    }

    internal fun refreshActivityLimitPeek(targetUserId: String) {
        if (!isStaff) return
        isLoadingActivityPeek = true
        scope.launch {
            val loaded = runCatching { onLoadActivityLimitPeek(targetUserId).getOrNull() }.getOrNull()
            if (activityPeekTarget?.userId == targetUserId) {
                activityPeekData = loaded ?: UserActivityLimitPeek(
                    userId = targetUserId,
                    displayName = activityPeekTarget?.displayName.orEmpty(),
                    profile = allUsersProvider().firstOrNull { it.userId == targetUserId },
                    moderationFile = moderationFilesProvider().firstOrNull { it.userId == targetUserId }
                )
                isLoadingActivityPeek = false
            }
        }
    }

    fun openEditUser(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to edit or modify App Owner's account from user list")) return
        val cached = allUsersProvider().firstOrNull { it.userId == snapshot.userId }
        editingTarget = snapshot.userId to snapshot.displayName
        editingLoadedProfile = cached
        if (cached == null) {
            isLoadingEditProfile = true
            scope.launch {
                val fetched = runCatching { onLoadUserProfile(snapshot.userId) }.getOrNull()
                if (editingTarget?.first == snapshot.userId) {
                    editingLoadedProfile = fetched ?: UserProfile(
                        userId = snapshot.userId,
                        displayName = snapshot.displayName,
                        handle = snapshot.displayName.lowercase().replace(" ", "_").take(24)
                    )
                    isLoadingEditProfile = false
                }
            }
        } else {
            isLoadingEditProfile = false
        }
    }

    fun toggleAdminTier(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to change App Owner's admin role from user list")) return
        val nextTier = if (snapshot.tier == StaffTier.ADMIN) StaffTier.USER else StaffTier.ADMIN
        onSetUserStaffTier(snapshot.userId, snapshot.displayName, nextTier, nextTier == StaffTier.ADMIN)
    }

    fun toggleSupportTier(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to change App Owner's support role from user list")) return
        val nextTier = if (snapshot.tier == StaffTier.SUPPORT) StaffTier.USER else StaffTier.SUPPORT
        onSetUserStaffTier(snapshot.userId, snapshot.displayName, nextTier, nextTier == StaffTier.SUPPORT)
    }

    fun openSuspendUser(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to suspend App Owner from user list")) return
        suspendingTarget = snapshot.userId to snapshot.displayName
    }

    fun liftSuspension(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to modify App Owner's suspension state")) return
        onAdminRemoveUserSuspension(snapshot.userId, snapshot.displayName)
    }

    fun openFeatureRestrictions(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        if (checkOwnerProtection(snapshot, "Attempted to restrict App Owner's features from user list")) return
        val cached = allUsersProvider().firstOrNull { it.userId == snapshot.userId }
        featureRestrictionsTarget = snapshot.userId to snapshot.displayName
        featureRestrictionsLoadedProfile = cached
        isLoadingRestrictionsProfile = true
        scope.launch {
            val fetched = runCatching { onLoadUserProfile(snapshot.userId) }.getOrNull()
            if (featureRestrictionsTarget?.first == snapshot.userId) {
                featureRestrictionsLoadedProfile = fetched ?: cached
                isLoadingRestrictionsProfile = false
            }
        }
    }

    fun toggleMessagingDisabled(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        if (checkOwnerProtection(snapshot, "Attempted to disable App Owner's messaging from user list")) return
        onToggleMessagingDisabled(snapshot.userId, snapshot.displayName, !snapshot.isMessagingDisabled)
    }

    fun toggleBlockUser(snapshot: StaffUserQuickSnapshot) {
        if (snapshot.userId.isBlank() || snapshot.userId == currentUserIdProvider()) return
        if (snapshot.isBlockedByViewer) {
            onUnblockUser(snapshot.userId, snapshot.displayName)
        } else {
            onBlockUser(snapshot.userId, snapshot.displayName)
        }
    }

    fun openSendAlert(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to send a moderation alert to App Owner")) return
        alertingTarget = snapshot.userId to snapshot.displayName
    }

    fun openSendToRoom(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        if (checkOwnerProtection(snapshot, "Attempted to force-move App Owner to another room")) return
        sendingToRoomTarget = snapshot.userId to snapshot.displayName
    }

    fun openSendToSupport(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to move App Owner to Support chat")) return
        sendingToSupportTarget = snapshot.userId to snapshot.displayName
    }

    fun openRevokeBusiness(snapshot: StaffUserQuickSnapshot) {
        if (!isAdmin || !snapshot.isBusinessAccount) return
        if (checkOwnerProtection(snapshot, "Attempted to revoke App Owner's business account")) return
        revokingBusinessTarget = snapshot.userId to snapshot.displayName
    }

    fun openSupportRequestSuspension(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff || isAdmin) return
        if (checkOwnerProtection(snapshot, "Attempted to request suspension for App Owner")) return
        requestingSuspensionTarget = snapshot.userId to snapshot.displayName
    }

    fun openSupportBusinessApproval(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff || isAdmin || !snapshot.isBusinessAccount) return
        requestingBusinessApprovalTarget = snapshot.userId to snapshot.displayName
    }

    fun liftPttSuspension(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        if (checkOwnerProtection(snapshot, "Attempted to modify App Owner's PTT suspension")) return
        onLiftPttSuspension(snapshot.userId, snapshot.displayName)
    }

    fun suspendPtt24h(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        if (checkOwnerProtection(snapshot, "Attempted to suspend App Owner's PTT Live access")) return
        onSuspendUserPtt24h(
            snapshot.userId,
            snapshot.displayName,
            "Suspended from PTT Live for 24 hours by staff."
        )
    }

    fun openGrantUnlimitedPass(snapshot: StaffUserQuickSnapshot) {
        if (!isStaff) return
        grantingPassTarget = snapshot.userId to snapshot.displayName
    }

    fun openQuickMenu(target: StaffQuickMenuTarget) {
        if (!isStaff || target.userId.isBlank() || target.userId == currentUserIdProvider()) return
        quickMenuTarget = target
    }

    companion object {
        private const val PRIMARY_OWNER_EMAIL = "daj18801@gmail.com"
    }
}

val LocalStaffUserQuickActions = compositionLocalOf<StaffUserQuickController?> { null }

@Composable
fun rememberStaffUserQuickController(
    staffCapabilities: StaffCapabilities,
    currentUserId: String,
    isAppOwner: Boolean,
    allUsers: List<UserProfile>,
    directoryEntries: List<DirectoryEntry>,
    staffRoles: List<StaffRole>,
    moderationFiles: List<UserModerationFile>,
    liveRooms: List<ChatRoom>,
    businessUserIds: Set<String>,
    onObserveUserFileNotes: (targetUserId: String) -> Flow<List<UserFileNote>>,
    onAddStaffNoteToUserFile: (targetUserId: String, targetName: String, noteText: String, onSaved: () -> Unit) -> Unit = { _, _, _, _ -> },
    onUpdateUserFileNote: (targetUserId: String, targetName: String, noteId: String, updatedText: String, onSaved: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeleteUserFileNote: (targetUserId: String, targetName: String, noteId: String) -> Unit,
    onResolveInvestigation: (
        targetUserId: String,
        targetName: String,
        resolutionNote: String,
        resetReportCount: Boolean,
        onResolved: () -> Unit
    ) -> Unit,
    onLoadUserProfile: suspend (targetUserId: String) -> UserProfile?,
    onAdminEditUser: (
        targetUserId: String,
        displayName: String,
        handle: String,
        bio: String,
        globallyBanned: Boolean,
        disableCreateRoom: Boolean,
        disableEnterRoom: Boolean,
        disableMic: Boolean,
        disableVideo: Boolean,
        suspendedUntilMillis: Long,
        suspensionReason: String,
        pointsBalance: Long?,
        proLifetime: Boolean?,
        disableMessaging: Boolean,
        perkEdits: AdminUserPerkEdits
    ) -> Unit,
    onSetUserStaffTier: (
        targetUserId: String,
        targetName: String,
        tier: StaffTier,
        canEnterInvisible: Boolean
    ) -> Unit,
    onSuspendUser: (targetUserId: String, targetName: String, durationMinutes: Long, reason: String) -> Unit,
    onAdminRemoveUserSuspension: (targetUserId: String, targetName: String) -> Unit,
    onUpdateUserFeatureRestrictions: (
        targetUserId: String,
        targetName: String,
        disabledFeatures: List<String>?,
        featureSuspensions: Map<String, Long>,
        reason: String,
        onSaved: () -> Unit
    ) -> Unit,
    onToggleMessagingDisabled: (targetUserId: String, targetName: String, disabled: Boolean) -> Unit,
    onSendDirectAlert: (
        targetUserId: String,
        targetName: String,
        title: String,
        message: String,
        severity: AlertSeverity
    ) -> Unit,
    onSendUserToRoom: (targetUserId: String, targetName: String, targetRoom: ChatRoom, fromRoomId: String, reason: String) -> Unit,
    onSendUserToSupportChat: (
        targetUser: DirectoryEntry,
        supportMember: DirectoryEntry,
        reason: String,
        onSent: () -> Unit
    ) -> Unit,
    onAdminRevokeBusinessAccount: (targetUserId: String, targetName: String, reason: String) -> Unit,
    onSubmitSupportSuspensionRequest: (
        targetUserId: String,
        targetName: String,
        reason: String,
        onSubmitted: () -> Unit
    ) -> Unit,
    onSubmitBusinessApprovalRequest: (
        targetUserId: String,
        targetName: String,
        action: BusinessApprovalAction,
        reason: String,
        onSubmitted: () -> Unit
    ) -> Unit,
    onLiftPttSuspension: (targetUserId: String, targetName: String) -> Unit,
    onSuspendUserPtt24h: (targetUserId: String, targetName: String, reason: String) -> Unit,
    onGrantAppPerk: (
        targetUserId: String,
        targetName: String,
        perkType: AppPerkType,
        detailValue: String,
        pointsAmount: Long,
        reason: String,
        onGranted: () -> Unit
    ) -> Unit,
    onReportOwnerTamperAttempt: (ownerUserId: String, attemptedAction: String) -> Unit,
    onForceDisconnectUserSessions: (targetUserId: String, targetName: String, reason: String, onDone: () -> Unit) -> Unit = { _, _, _, onDone -> onDone() },
    onLoadAdminUserHistory: suspend (targetUserId: String) -> Result<AdminUserHistoryBundle> = { Result.failure(IllegalStateException("Not configured")) },
    onLoadActivityLimitPeek: suspend (targetUserId: String) -> Result<UserActivityLimitPeek> = { Result.failure(IllegalStateException("Not configured")) },
    onLoadUserCurrentSessions: suspend (targetUserId: String) -> Result<UserCurrentSessionsSnapshot> = { Result.failure(IllegalStateException("Not configured")) },
    onStartInvisiblePttListenIn: (threadId: String, title: String) -> Unit = { _, _ -> },
    onLoadUserDirectThreadsInvisible: suspend (targetUserId: String) -> Result<List<DirectThread>> = { Result.failure(IllegalStateException("Not configured")) },
    onLoadDirectThreadMessagesInvisible: suspend (threadId: String) -> Result<List<DirectMessage>> = { Result.failure(IllegalStateException("Not configured")) },
    blockedUserIds: List<String> = emptyList(),
    onBlockUser: (targetUserId: String, targetName: String) -> Unit = { _, _ -> },
    onUnblockUser: (targetUserId: String, targetName: String) -> Unit = { _, _ -> }
): StaffUserQuickController {
    val scope = rememberCoroutineScope()
    val latestCaps = remember { mutableStateOf(staffCapabilities) }.also { it.value = staffCapabilities }
    val latestUid = remember { mutableStateOf(currentUserId) }.also { it.value = currentUserId }
    val latestIsOwner = remember { mutableStateOf(isAppOwner) }.also { it.value = isAppOwner }
    val latestUsers = remember { mutableStateOf(allUsers) }.also { it.value = allUsers }
    val latestDirectory = remember { mutableStateOf(directoryEntries) }.also { it.value = directoryEntries }
    val latestRoles = remember { mutableStateOf(staffRoles) }.also { it.value = staffRoles }
    val latestModFiles = remember { mutableStateOf(moderationFiles) }.also { it.value = moderationFiles }
    val latestRooms = remember { mutableStateOf(liveRooms) }.also { it.value = liveRooms }
    val latestBusinessIds = remember { mutableStateOf(businessUserIds) }.also { it.value = businessUserIds }
    val latestBlockedUserIds = remember { mutableStateOf(blockedUserIds) }.also { it.value = blockedUserIds }

    return remember(scope) {
        StaffUserQuickController(
            scope = scope,
            staffCapabilitiesProvider = { latestCaps.value },
            currentUserIdProvider = { latestUid.value },
            isAppOwnerProvider = { latestIsOwner.value },
            allUsersProvider = { latestUsers.value },
            directoryEntriesProvider = { latestDirectory.value },
            staffRolesProvider = { latestRoles.value },
            moderationFilesProvider = { latestModFiles.value },
            liveRoomsProvider = { latestRooms.value },
            businessUserIdsProvider = { latestBusinessIds.value },
            onObserveUserFileNotes = onObserveUserFileNotes,
            onAddStaffNoteToUserFile = onAddStaffNoteToUserFile,
            onUpdateUserFileNote = onUpdateUserFileNote,
            onDeleteUserFileNote = onDeleteUserFileNote,
            onResolveInvestigation = onResolveInvestigation,
            onLoadUserProfile = onLoadUserProfile,
            onAdminEditUser = onAdminEditUser,
            onSetUserStaffTier = onSetUserStaffTier,
            onSuspendUser = onSuspendUser,
            onAdminRemoveUserSuspension = onAdminRemoveUserSuspension,
            onUpdateUserFeatureRestrictions = onUpdateUserFeatureRestrictions,
            onToggleMessagingDisabled = onToggleMessagingDisabled,
            onSendDirectAlert = onSendDirectAlert,
            onSendUserToRoom = onSendUserToRoom,
            onSendUserToSupportChat = onSendUserToSupportChat,
            onAdminRevokeBusinessAccount = onAdminRevokeBusinessAccount,
            onSubmitSupportSuspensionRequest = onSubmitSupportSuspensionRequest,
            onSubmitBusinessApprovalRequest = onSubmitBusinessApprovalRequest,
            onLiftPttSuspension = onLiftPttSuspension,
            onSuspendUserPtt24h = onSuspendUserPtt24h,
            onGrantAppPerk = onGrantAppPerk,
            onReportOwnerTamperAttempt = onReportOwnerTamperAttempt,
            onForceDisconnectUserSessions = onForceDisconnectUserSessions,
            onLoadAdminUserHistory = onLoadAdminUserHistory,
            onLoadActivityLimitPeek = onLoadActivityLimitPeek,
            onLoadUserCurrentSessions = onLoadUserCurrentSessions,
            onStartInvisiblePttListenIn = onStartInvisiblePttListenIn,
            onLoadUserDirectThreadsInvisible = onLoadUserDirectThreadsInvisible,
            onLoadDirectThreadMessagesInvisible = onLoadDirectThreadMessagesInvisible,
            blockedUserIdsProvider = { latestBlockedUserIds.value },
            onBlockUser = onBlockUser,
            onUnblockUser = onUnblockUser
        )
    }
}

/**
 * Root dialog host that renders any Admin / Staff dialog opened from a Chat Room or DM
 * user-list long-press popup.
 */
@Composable
fun StaffUserQuickControlsDialogHost(controller: StaffUserQuickController) {
    // 1. User File Notes + Resolve Investigation
    controller.activeNotesFile?.let { file ->
        val notesFlow = remember(file.userId) { controller.onObserveUserFileNotes(file.userId) }
        UserFileNotesDialog(
            file = file,
            notesFlow = notesFlow,
            isAdmin = controller.isAdmin,
            onAddNote = { noteText, onSaved ->
                controller.onAddStaffNoteToUserFile(
                    file.userId,
                    file.targetName.ifBlank { "User" },
                    noteText,
                    onSaved
                )
            },
            onEditNote = { note, updatedText, onSaved ->
                controller.onUpdateUserFileNote(
                    file.userId,
                    file.targetName.ifBlank { "User" },
                    note.id,
                    updatedText,
                    onSaved
                )
            },
            onDeleteNote = if (controller.isAdmin) {
                { note ->
                    controller.onDeleteUserFileNote(
                        file.userId,
                        file.targetName.ifBlank { "User" },
                        note.id
                    )
                }
            } else null,
            onDismiss = { controller.activeNotesFile = null },
            onResolveClick = {
                controller.resolvingInvestigationFile = file
                controller.activeNotesFile = null
            }
        )
    }

    controller.resolvingInvestigationFile?.let { file ->
        ResolveInvestigationDialog(
            file = file,
            onConfirmResolve = { note, resetCount ->
                controller.onResolveInvestigation(
                    file.userId,
                    file.targetName.ifBlank { "User" },
                    note,
                    resetCount
                ) {
                    controller.resolvingInvestigationFile = null
                }
            },
            onDismiss = {
                controller.resolvingInvestigationFile = null
                controller.activeNotesFile = file
            }
        )
    }

    // 2. Admin Rename / Edit User & Perks
    controller.editingTarget?.let { (_, targetName) ->
        val profile = controller.editingLoadedProfile
        if (controller.isLoadingEditProfile || profile == null) {
            AlertDialog(
                onDismissRequest = {
                    controller.editingTarget = null
                    controller.editingLoadedProfile = null
                    controller.isLoadingEditProfile = false
                },
                title = { Text("Loading $targetName…") },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator()
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        controller.editingTarget = null
                        controller.editingLoadedProfile = null
                        controller.isLoadingEditProfile = false
                    }) {
                        Text("Cancel")
                    }
                }
            )
        } else {
            EditUserAdminDialog(
                profile = profile,
                onSave = { name, handle, bio, banned, noCreate, noEnter, noMic, noVideo, suspUntil, suspReason, pts, lifetimePro, noMsg, perkEdits ->
                    controller.onAdminEditUser(
                        profile.userId,
                        name,
                        handle,
                        bio,
                        banned,
                        noCreate,
                        noEnter,
                        noMic,
                        noVideo,
                        suspUntil,
                        suspReason,
                        pts,
                        lifetimePro,
                        noMsg,
                        perkEdits
                    )
                    controller.editingTarget = null
                    controller.editingLoadedProfile = null
                },
                onDismiss = {
                    controller.editingTarget = null
                    controller.editingLoadedProfile = null
                }
            )
        }
    }

    // 3. Features / Timers (9-Feature Restrictions)
    controller.featureRestrictionsTarget?.let { (targetUid, targetName) ->
        FeatureRestrictionsDialog(
            targetName = targetName,
            targetProfile = controller.featureRestrictionsLoadedProfile,
            isLoadingProfile = controller.isLoadingRestrictionsProfile,
            isAdmin = controller.isAdmin,
            onSave = { disabledList, suspensionsMap, reason ->
                controller.onUpdateUserFeatureRestrictions(
                    targetUid,
                    targetName,
                    disabledList,
                    suspensionsMap,
                    reason
                ) {
                    controller.featureRestrictionsTarget = null
                    controller.featureRestrictionsLoadedProfile = null
                }
            },
            onDismiss = {
                controller.featureRestrictionsTarget = null
                controller.featureRestrictionsLoadedProfile = null
            }
        )
    }

    // 4. Admin Suspend User
    controller.suspendingTarget?.let { (targetUid, targetName) ->
        SuspendUserDialog(
            targetName = targetName,
            onSuspend = { mins, reason ->
                controller.onSuspendUser(targetUid, targetName, mins, reason)
                controller.suspendingTarget = null
            },
            onDismiss = { controller.suspendingTarget = null }
        )
    }

    // 5. Send Alert (Admin only)
    if (controller.isAdmin) {
        controller.alertingTarget?.let { (targetUid, targetName) ->
            SendOrEditAlertDialog(
                existingAlert = null,
                targetName = targetName,
                onSave = { title, message, severity, _ ->
                    controller.onSendDirectAlert(targetUid, targetName, title, message, severity)
                    controller.alertingTarget = null
                },
                onDismiss = { controller.alertingTarget = null }
            )
        }
    }

    // 6. Send User to Room (Admin)
    controller.sendingToRoomTarget?.let { (targetUid, targetName) ->
        SendUserToRoomDialog(
            targetName = targetName,
            availableRooms = controller.liveRoomsProvider(),
            currentRoomId = "",
            onSendToRoom = { destRoom, reason ->
                controller.onSendUserToRoom(targetUid, targetName, destRoom, "", reason)
                controller.sendingToRoomTarget = null
            },
            onDismiss = { controller.sendingToRoomTarget = null }
        )
    }

    // 7. Send User to Support Private Chat (Admin)
    controller.sendingToSupportTarget?.let { (targetUid, targetName) ->
        val directoryEntries = controller.directoryEntriesProvider()
        val staffRoles = controller.staffRolesProvider()
        val supportStaffIds = remember(staffRoles) {
            staffRoles.filter { it.tierEnum() == StaffTier.SUPPORT }.map { it.userId }.toSet()
        }
        val supportMembers = remember(directoryEntries, supportStaffIds) {
            directoryEntries.filter { it.userId in supportStaffIds }
        }
        var selectedSupport by remember(supportMembers) { mutableStateOf(supportMembers.firstOrNull()) }
        var reasonDraft by remember(targetUid) { mutableStateOf("") }
        LaunchedEffect(supportMembers) {
            if (selectedSupport == null || supportMembers.none { it.userId == selectedSupport?.userId }) {
                selectedSupport = supportMembers.firstOrNull()
            }
        }
        val targetEntry = directoryEntries.firstOrNull { it.userId == targetUid }
            ?: DirectoryEntry(userId = targetUid, displayName = targetName)

        AlertDialog(
            onDismissRequest = { controller.sendingToSupportTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = "Send to Support Chat",
                    tint = SafetyEmerald
                )
            },
            title = { Text("Send $targetName to Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (supportMembers.isEmpty()) {
                        Text(
                            text = "No Support Staff members are currently assigned in the directory.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Select a Support Staff member to open a private support chat with $targetName:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            supportMembers.forEach { member ->
                                val isSelected = selectedSupport?.userId == member.userId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = if (isSelected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { selectedSupport = member }
                                        .testTag("quick_pick_support_${member.userId}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(
                                            text = member.displayName.ifBlank { member.handle.ifBlank { "Support" } },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = usernameColor(StaffTier.SUPPORT)
                                        )
                                        if (member.handle.isNotBlank()) {
                                            Text(
                                                text = "@${member.handle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reasonDraft,
                            onValueChange = { reasonDraft = it.take(180) },
                            label = { Text("Reason / Topic (optional)") },
                            placeholder = { Text("e.g., Account help or billing review") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_send_support_reason_input")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = selectedSupport ?: return@Button
                        controller.onSendUserToSupportChat(targetEntry, chosen, reasonDraft.trim()) {
                            controller.sendingToSupportTarget = null
                        }
                    },
                    enabled = selectedSupport != null,
                    modifier = Modifier.testTag("quick_confirm_send_support_button")
                ) {
                    Text("Send to Support")
                }
            },
            dismissButton = {
                TextButton(onClick = { controller.sendingToSupportTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 8. Admin Revoke Business Account
    controller.revokingBusinessTarget?.let { (targetUid, targetName) ->
        var reasonDraft by remember(targetUid) { mutableStateOf("") }
        val cleanReason = reasonDraft.trim()
        AlertDialog(
            onDismissRequest = { controller.revokingBusinessTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Business,
                    contentDescription = "Remove Business Account",
                    tint = LiveCoral
                )
            },
            title = { Text("Remove Business Account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Revoke Business Account status for $targetName? This will disable business tools and convert the account back to a standard user.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reasonDraft,
                        onValueChange = { reasonDraft = it.take(240) },
                        label = { Text("Reason (required)") },
                        placeholder = { Text("Explain why business status is being removed…") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_revoke_business_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cleanReason.length >= 3) {
                            controller.onAdminRevokeBusinessAccount(targetUid, targetName, cleanReason)
                            controller.revokingBusinessTarget = null
                        }
                    },
                    enabled = cleanReason.length >= 3,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("quick_confirm_revoke_business_button")
                ) {
                    Text("Remove Business")
                }
            },
            dismissButton = {
                TextButton(onClick = { controller.revokingBusinessTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 9. Support Request Suspension
    controller.requestingSuspensionTarget?.let { (targetUid, targetName) ->
        RequestSuspensionDialog(
            targetName = targetName,
            onSubmit = { reason ->
                controller.onSubmitSupportSuspensionRequest(targetUid, targetName, reason) {
                    controller.requestingSuspensionTarget = null
                }
            },
            onDismiss = { controller.requestingSuspensionTarget = null }
        )
    }

    // 10. Support Request Admin Approval for Business Account
    controller.requestingBusinessApprovalTarget?.let { (targetUid, targetName) ->
        RequestBusinessActionApprovalDialog(
            targetName = targetName,
            initialAction = BusinessApprovalAction.EDIT,
            onSubmit = { action, reason ->
                controller.onSubmitBusinessApprovalRequest(targetUid, targetName, action, reason) {
                    controller.requestingBusinessApprovalTarget = null
                }
            },
            onDismiss = { controller.requestingBusinessApprovalTarget = null }
        )
    }

    // 11. Grant Unlimited Pass / VOX Pro Trial (Staff & Admin)
    controller.grantingPassTarget?.let { (targetUid, targetName) ->
        GrantUnlimitedPassDialog(
            directoryEntries = controller.directoryEntriesProvider(),
            preselectedUserId = targetUid,
            preselectedUserName = targetName,
            onDismiss = { controller.grantingPassTarget = null },
            onConfirmGrant = { uid, name, perkType, detailValue, reason ->
                controller.onGrantAppPerk(uid, name, perkType, detailValue, 0L, reason) {
                    controller.grantingPassTarget = null
                }
            }
        )
    }

    // 12. Staff & Admin: Force-Disconnect / Session Reset
    controller.forceDisconnectTarget?.let { target ->
        ForceDisconnectSessionDialog(
            targetName = target.displayName,
            onConfirm = { reason ->
                controller.onForceDisconnectUserSessions(
                    target.userId,
                    target.displayName,
                    reason
                ) {
                    controller.forceDisconnectTarget = null
                }
            },
            onDismiss = { controller.forceDisconnectTarget = null }
        )
    }

    // 13. Admin-Only: Single-Screen Note & History Lookup (Bans, Mutes, Perks & Notes)
    controller.adminHistoryTarget?.let { target ->
        val notesFlow = remember(target.userId) { controller.onObserveUserFileNotes(target.userId) }
        AdminUserHistoryLookupDialog(
            snapshot = target,
            bundle = controller.adminHistoryBundle,
            isLoading = controller.isLoadingAdminHistory,
            notesFlow = notesFlow,
            onRefresh = { controller.refreshAdminHistoryLookup(target.userId) },
            onAddNote = { noteText, onSaved ->
                controller.onAddStaffNoteToUserFile(
                    target.userId,
                    target.displayName,
                    noteText,
                    onSaved
                )
            },
            onDeleteNote = { note ->
                controller.onDeleteUserFileNote(
                    target.userId,
                    target.displayName,
                    note.id
                )
            },
            onForceDisconnectSession = if (!target.isPrimaryOwner) {
                {
                    controller.adminHistoryTarget = null
                    controller.openForceDisconnectSession(target)
                }
            } else null,
            onDismiss = {
                controller.adminHistoryTarget = null
                controller.adminHistoryBundle = null
            }
        )
    }

    // 14. Staff & Admin: Quiet Activity & Limit Peek
    controller.activityPeekTarget?.let { target ->
        ActivityLimitPeekDialog(
            snapshot = target,
            peek = controller.activityPeekData,
            isLoading = controller.isLoadingActivityPeek,
            isAdminViewer = controller.isAdmin,
            onRefresh = { controller.refreshActivityLimitPeek(target.userId) },
            onOpenAdminHistory = if (controller.isAdmin) {
                {
                    controller.activityPeekTarget = null
                    controller.openAdminHistoryLookup(target)
                }
            } else null,
            onOpenForceDisconnect = if (!target.isPrimaryOwner && (controller.isAdmin || target.tier != StaffTier.ADMIN)) {
                {
                    controller.activityPeekTarget = null
                    controller.openForceDisconnectSession(target)
                }
            } else null,
            onDismiss = {
                controller.activityPeekTarget = null
                controller.activityPeekData = null
            }
        )
    }

    // 15. Admin-Only (not Support Staff): Live Sessions & Invisible PTT Listen-In
    controller.sessionsInspectTarget?.let { targetUser ->
        if (controller.isAdmin) {
            val freshTarget = controller.allUsersProvider().firstOrNull { it.userId == targetUser.userId } ?: targetUser
            val ownerMonitorState by LivePttSessionManager.ownerInvisibleMonitorState.collectAsStateWithLifecycle()
            UserCurrentSessionsDialog(
                targetUser = freshTarget,
                canListenInPtt = controller.isAdmin,
                activeOwnerMonitorThreadId = ownerMonitorState?.threadId,
                onLoadSessions = controller.onLoadUserCurrentSessions,
                onListenInPtt = { threadId, title ->
                    controller.onStartInvisiblePttListenIn(threadId, title)
                },
                onStopListenIn = { LivePttSessionManager.stopOwnerInvisiblePttListenIn() },
                onDismiss = { controller.sessionsInspectTarget = null }
            )
        }
    }

    // 16. Admin-Only (not Support Staff): Invisible Read-Only User DM List & History
    controller.invisibleDmListTarget?.let { targetUser ->
        if (controller.isAdmin && controller.invisibleDmHistorySelection == null) {
            val freshTarget = controller.allUsersProvider().firstOrNull { it.userId == targetUser.userId } ?: targetUser
            OwnerInvisibleDmListDialog(
                targetUser = freshTarget,
                onLoadThreads = controller.onLoadUserDirectThreadsInvisible,
                onSelectThread = { thread ->
                    controller.invisibleDmHistorySelection = freshTarget to thread
                },
                onDismiss = { controller.invisibleDmListTarget = null }
            )
        }
    }

    controller.invisibleDmHistorySelection?.let { (targetUser, thread) ->
        if (controller.isAdmin) {
            OwnerInvisibleDmHistoryDialog(
                targetUser = targetUser,
                thread = thread,
                onLoadMessages = controller.onLoadDirectThreadMessagesInvisible,
                onBackToThreads = { controller.invisibleDmHistorySelection = null },
                onDismiss = {
                    controller.invisibleDmHistorySelection = null
                    controller.invisibleDmListTarget = null
                }
            )
        }
    }

    // 17. Standalone Staff / Admin Quick Controls Menu (opened from Mini Profile on any screen)
    controller.quickMenuTarget?.let { target ->
        if (controller.isStaff) {
            val staffSnapshot = controller.resolveSnapshot(
                targetUserId = target.userId,
                fallbackName = target.displayName,
                fallbackTier = target.tier
            )
            val openSafetyReportsByUserId = LocalOpenSafetyReportsByUserId.current
            val openReports = openSafetyReportsByUserId[target.userId].orEmpty()
            val openReportCount = openReports.size
            val panelAccent = if (controller.isAdmin) {
                usernameColor(StaffTier.ADMIN)
            } else {
                usernameColor(StaffTier.SUPPORT)
            }
            val menuTitle = if (controller.isAdmin) "Admin Menu" else "Staff Menu"
            val statusPills = remember(staffSnapshot, openReportCount) {
                buildList {
                    if (staffSnapshot.isPrimaryOwner) add("APP OWNER" to LiveCoral)
                    if (staffSnapshot.isBusinessAccount) add("BUSINESS" to ModAmber)
                    if (staffSnapshot.isGloballyBanned) add("BANNED" to LiveCoral)
                    if (staffSnapshot.isCurrentlySuspended) add("SUSPENDED" to ModAmber)
                    if (staffSnapshot.isMessagingDisabled) add("NO MSG" to LiveCoral)
                    if (staffSnapshot.isBlockedByViewer) add("BLOCKED" to LiveCoral)
                    if (openReportCount > 0) {
                        add("$openReportCount OPEN ${if (openReportCount == 1) "REPORT" else "REPORTS"}" to LiveCoral)
                    }
                }
            }
            val safetyActions = buildList {
                add(
                    AdminControlActionItem(
                        label = if (openReportCount > 0) "Open Safety Reports" else "View Reports",
                        subtitle = if (openReportCount > 0) {
                            "$openReportCount open report${if (openReportCount == 1) "" else "s"} pending review"
                        } else {
                            "Inspect reports filed against this user"
                        },
                        icon = Icons.Rounded.Flag,
                        tint = if (openReportCount > 0) LiveCoral else ModAmber,
                        badgeText = if (openReportCount > 0) "$openReportCount" else null,
                        testTag = "staff_quick_menu_view_reports",
                        onClick = {
                            controller.quickMenuReportsTarget = target.userId to staffSnapshot.displayName
                        }
                    )
                )
                val isBlocked = staffSnapshot.isBlockedByViewer
                add(
                    AdminControlActionItem(
                        label = if (isBlocked) "Unblock User" else "Block User",
                        subtitle = if (isBlocked) {
                            "Restore messaging & lift personal block"
                        } else {
                            "Instantly block user & hide messages"
                        },
                        icon = Icons.Rounded.Block,
                        tint = if (isBlocked) SafetyEmerald else LiveCoral,
                        isDestructive = !isBlocked,
                        testTag = "staff_quick_menu_block_toggle",
                        onClick = {
                            controller.toggleBlockUser(staffSnapshot)
                            controller.quickMenuTarget = null
                        }
                    )
                )
            }

            val quickMenuScrollState = rememberScrollState()
            if (!controller.hasActiveSubWindow) {
                Dialog(
                    onDismissRequest = { controller.quickMenuTarget = null },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    EnableVolumeDownPttInDialog()
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 18.dp,
                    border = BorderStroke(1.dp, panelAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 420.dp)
                        .padding(vertical = 10.dp)
                        .testTag("staff_admin_quick_menu_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpeakingAvatarCircle(
                                displayName = staffSnapshot.displayName,
                                colorHex = target.colorHex,
                                speakingLevel = 0f,
                                micActive = false,
                                size = 38.dp,
                                photoBase64 = target.photoBase64,
                                userId = target.userId
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = staffSnapshot.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = usernameColor(
                                            staffSnapshot.tier,
                                            userId = target.userId
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .openReportUsernameBorder(target.userId)
                                    )
                                    StaffTierBadge(tier = staffSnapshot.tier, userId = target.userId)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (controller.isAdmin) {
                                            Icons.Rounded.AdminPanelSettings
                                        } else {
                                            Icons.Rounded.SupportAgent
                                        },
                                        contentDescription = null,
                                        tint = panelAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    val subtitleText = listOfNotNull(
                                        menuTitle,
                                        target.roleSubtitle.takeIf { it.isNotBlank() },
                                        target.lastSeenLabel?.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    Text(
                                        text = subtitleText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { controller.quickMenuTarget = null },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("staff_quick_menu_close_button")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close $menuTitle",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (statusPills.isNotEmpty()) {
                            AdminUserStatusPillsRow(pills = statusPills)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        StaffUserQuickControlsSection(
                            staffQuickActions = controller,
                            staffSnapshot = staffSnapshot,
                            onDismissParent = { controller.quickMenuTarget = null },
                            compact = true,
                            scrollState = quickMenuScrollState,
                            leadingTabTitle = "Safety",
                            leadingTabBadgeCount = openReportCount,
                            leadingTabActions = safetyActions
                        )
                    }
                }
            }
            }
        }
    }

    controller.quickMenuReportsTarget?.let { (targetUid, targetName) ->
        val openSafetyReportsByUserId = LocalOpenSafetyReportsByUserId.current
        StaffUserReportsDialog(
            targetName = targetName,
            reports = openSafetyReportsByUserId[targetUid].orEmpty(),
            onDismiss = { controller.quickMenuReportsTarget = null }
        )
    }
}
