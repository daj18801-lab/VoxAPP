package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.openReportUsernameBorder
import com.example.ui.components.formatStaffPrefixedUsername
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan

data class DmUserListMember(
    val uid: String,
    val displayName: String,
    val colorHex: String,
    val photoBase64: String,
    val staffTier: StaffTier,
    val status: PresenceStatus,
    val isSelf: Boolean,
    val isGroupAdmin: Boolean,
    val isSupervisor: Boolean,
    val isSupport: Boolean,
    val isMuted: Boolean,
    val isOnMic: Boolean,
    val isPttEnabled: Boolean,
    val isBroadcastingVideo: Boolean = false,
    val isVideoViewing: Boolean = false,
    val isVisibleHelpStaff: Boolean = false,
    val canRemove: Boolean = false
)

internal fun computeDmUserListMemberIds(
    thread: DirectThread,
    directoryKeys: Set<String>,
    currentUserId: String,
    isMassVoxStaffList: Boolean
): List<String> = if (isMassVoxStaffList) {
    (directoryKeys + thread.participantIds + currentUserId)
        .filter { it.isNotBlank() && it != DirectThread.VOX_OFFICIAL_SENDER_ID }
        .distinct()
} else {
    val visibleStaffIds = if (thread.hasStaffAccessOpen()) {
        thread.staffHelpJoinedIds.filter { it.isNotBlank() }
    } else {
        emptyList()
    }
    (thread.participantIds + visibleStaffIds)
        .filter { it.isNotBlank() }
        .distinct()
}

/**
 * Right-side slide-over User List drawer for Private & Group DMs,
 * styled to match the Chat Room right-side User List drawer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DmUserListDrawerContent(
    thread: DirectThread,
    messages: List<DirectMessage> = emptyList(),
    currentUserId: String,
    myDisplayName: String,
    myColorHex: String,
    myPhotoBase64: String,
    myStaffTier: StaffTier,
    directoryByUid: Map<String, DirectoryEntry>,
    isLocalOnMic: Boolean,
    remoteSpeakingName: String?,
    activeVideoBroadcasterIds: Set<String> = emptySet(),
    viewingVideoUserIds: Set<String> = emptySet(),
    canManageGroup: Boolean,
    nowMillis: Long,
    onSelectUser: (String) -> Unit,
    onToggleViewVideo: (DmUserListMember) -> Unit = {},
    onLongPressUser: (DmUserListMember) -> Unit = {},
    onOpenGroupControls: () -> Unit,
    onRemoveMember: ((uid: String, displayName: String) -> Unit)? = null,
    onReportUser: ((uid: String, displayName: String) -> Unit)? = null,
    onClose: () -> Unit
) {
    val viewerIsStaff = myStaffTier.isStaff()
    val isMassVoxStaffList = thread.voxOfficial && viewerIsStaff
    val isGroupThread = thread.isGroupConversation()
    var searchQuery by remember(thread.id) { mutableStateOf("") }
    var pendingRemoveMember by remember(thread.id) { mutableStateOf<DmUserListMember?>(null) }
    val members = remember(
        thread,
        messages,
        currentUserId,
        myDisplayName,
        myColorHex,
        myPhotoBase64,
        myStaffTier,
        directoryByUid,
        isLocalOnMic,
        remoteSpeakingName,
        activeVideoBroadcasterIds,
        viewingVideoUserIds,
        nowMillis,
        isMassVoxStaffList
    ) {
        val ids = computeDmUserListMemberIds(
            thread = thread,
            directoryKeys = directoryByUid.keys,
            currentUserId = currentUserId,
            isMassVoxStaffList = isMassVoxStaffList
        )
        val visibleHelpStaffSet = if (thread.hasStaffAccessOpen()) {
            thread.staffHelpJoinedIds.filter { it.isNotBlank() }.toSet()
        } else {
            emptySet()
        }
        val remoteSpeakerLower = remoteSpeakingName?.trim()?.lowercase().orEmpty()
        ids.map { uid ->
            val isSelf = uid == currentUserId
            val isVisibleHelpStaff = uid in visibleHelpStaffSet && !thread.participantIds.contains(uid)
            val dir = directoryByUid[uid]
            val name = when {
                isSelf -> myDisplayName.ifBlank { thread.participantNamesById[uid].orEmpty().ifBlank { "You" } }
                !dir?.effectiveDisplayName().isNullOrBlank() -> dir!!.effectiveDisplayName()
                !thread.participantNamesById[uid].isNullOrBlank() -> thread.participantNamesById[uid].orEmpty()
                uid == thread.userAId -> thread.userAName.ifBlank { "Member" }
                uid == thread.userBId -> thread.userBName.ifBlank { "Member" }
                isVisibleHelpStaff -> "VOX Staff"
                else -> "Member"
            }
            val colorHex = when {
                isSelf -> myColorHex
                !dir?.avatarColorHex.isNullOrBlank() -> dir!!.avatarColorHex
                uid == thread.userAId -> thread.userAColorHex
                uid == thread.userBId -> thread.userBColorHex
                else -> "#0088FF"
            }
            val photoBase64 = when {
                isSelf -> myPhotoBase64
                else -> dir?.photoBase64.orEmpty()
            }
            val msgTier = messages.asReversed().firstNotNullOfOrNull { m ->
                if (m.senderId == uid) {
                    val t = m.senderTierEnum()
                    if (t != StaffTier.USER) t else null
                } else null
            } ?: StaffTier.USER
            val tier = when {
                isSelf -> myStaffTier
                dir != null && dir.tierEnum() != StaffTier.USER -> dir.tierEnum()
                uid == thread.userAId && StaffTier.fromRaw(thread.userATier) != StaffTier.USER ->
                    StaffTier.fromRaw(thread.userATier)
                uid == thread.userBId && StaffTier.fromRaw(thread.userBTier) != StaffTier.USER ->
                    StaffTier.fromRaw(thread.userBTier)
                msgTier != StaffTier.USER -> msgTier
                dir != null -> dir.tierEnum()
                uid == thread.userAId -> StaffTier.fromRaw(thread.userATier)
                uid == thread.userBId -> StaffTier.fromRaw(thread.userBTier)
                isVisibleHelpStaff -> StaffTier.SUPPORT
                else -> StaffTier.USER
            }
            val status = if (isSelf || isVisibleHelpStaff) {
                PresenceStatus.ONLINE
            } else {
                dir?.displayedStatusFor(viewerIsStaff = viewerIsStaff, nowMillis = nowMillis)
                    ?: PresenceStatus.OFFLINE
            }
            val isGroupAdmin = thread.isGroupAdmin(uid)
            val isSupervisor = isGroupThread && thread.isGroupSupervisor(uid)
            val isSupport = isGroupThread && thread.isGroupSupport(uid)
            val isMuted = thread.isMutedInGroup(uid)
            val matchesRemoteSpeaker = !isSelf && remoteSpeakerLower.isNotBlank() &&
                name.trim().lowercase() == remoteSpeakerLower
            val isOnMic = when {
                isSelf -> isLocalOnMic
                isGroupAdmin && thread.groupAdminTalking -> true
                matchesRemoteSpeaker -> true
                else -> false
            }
            val isPttEnabled = thread.isPttEnabledFor(uid)
            val isBroadcastingVideo = activeVideoBroadcasterIds.contains(uid)
            val isVideoViewing = isBroadcastingVideo && uid in viewingVideoUserIds
            val canRemove = !isMassVoxStaffList &&
                !isVisibleHelpStaff &&
                (thread.companyOwnerId.isBlank() || uid != thread.companyOwnerId) &&
                thread.canRemoveMember(
                    actorUid = currentUserId,
                    targetUid = uid,
                    actorTier = myStaffTier,
                    targetTier = tier
                )
            DmUserListMember(
                uid = uid,
                displayName = name,
                colorHex = colorHex,
                photoBase64 = photoBase64,
                staffTier = tier,
                status = status,
                isSelf = isSelf,
                isGroupAdmin = isGroupAdmin,
                isSupervisor = isSupervisor,
                isSupport = isSupport,
                isMuted = isMuted,
                isOnMic = isOnMic,
                isPttEnabled = isPttEnabled,
                isBroadcastingVideo = isBroadcastingVideo,
                isVideoViewing = isVideoViewing,
                isVisibleHelpStaff = isVisibleHelpStaff,
                canRemove = canRemove
            )
        }.sortedWith(
            if (isMassVoxStaffList) {
                compareByDescending<DmUserListMember> { it.staffTier == StaffTier.ADMIN }
                    .thenByDescending { it.staffTier == StaffTier.SUPPORT }
                    .thenByDescending { it.status == PresenceStatus.ONLINE }
                    .thenByDescending { it.status == PresenceStatus.IDLE }
                    .thenBy { it.displayName.lowercase() }
            } else {
                compareByDescending<DmUserListMember> { it.isVisibleHelpStaff }
                    .thenByDescending { it.isBroadcastingVideo }
                    .thenByDescending { it.isOnMic }
                    .thenByDescending { it.isGroupAdmin }
                    .thenByDescending { it.isSupervisor || it.isSupport }
                    .thenByDescending { it.status == PresenceStatus.ONLINE }
                    .thenBy { it.displayName.lowercase() }
            }
        )
    }

    val filteredMembers = remember(members, searchQuery, directoryByUid, isMassVoxStaffList) {
        val q = searchQuery.trim()
        if (!isMassVoxStaffList || q.isEmpty()) {
            members
        } else {
            members.filter { member ->
                val handle = directoryByUid[member.uid]?.handle.orEmpty()
                member.displayName.contains(q, ignoreCase = true) ||
                    handle.contains(q, ignoreCase = true)
            }
        }
    }
    val onlineMembersCount = remember(members) {
        members.count { it.status == PresenceStatus.ONLINE }
    }

    val visibleHelpStaffMembers = remember(filteredMembers, isMassVoxStaffList) {
        if (isMassVoxStaffList) emptyList() else filteredMembers.filter { it.isVisibleHelpStaff }
    }
    val leaders = remember(filteredMembers, isGroupThread, isMassVoxStaffList) {
        when {
            isMassVoxStaffList -> filteredMembers.filter { it.staffTier.isStaff() }
            isGroupThread -> filteredMembers.filter { !it.isVisibleHelpStaff && (it.isGroupAdmin || it.isSupervisor || it.isSupport) }
            else -> emptyList()
        }
    }
    val regularMembers = remember(filteredMembers, isGroupThread, isMassVoxStaffList) {
        when {
            isMassVoxStaffList -> filteredMembers.filter { !it.staffTier.isStaff() }
            isGroupThread -> filteredMembers.filter { !it.isVisibleHelpStaff && !it.isGroupAdmin && !it.isSupervisor && !it.isSupport }
            else -> filteredMembers.filter { !it.isVisibleHelpStaff }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isMassVoxStaffList -> "Mass DM Users (${members.size})"
                        isGroupThread -> "Users (${members.size})"
                        else -> "Chat (${members.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isMassVoxStaffList) {
                    Text(
                        text = "$onlineMembersCount online · Tap profile or long-press for actions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "On Mic",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = LiveCoral,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "On Cam",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = SafetyEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "PTT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                        )
                            Text(
                                text = "Muted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Long-press a name for quick actions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("dm_user_list_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close user list"
                )
            }
        }

        if (canManageGroup && isGroupThread) {
            OutlinedButton(
                onClick = {
                    onClose()
                    onOpenGroupControls()
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ModAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_user_list_manage_group_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Group Admin Controls",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        if (isMassVoxStaffList) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(40) },
                placeholder = { Text("Search users…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search mass DM users",
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_user_list_search_input")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        if (visibleHelpStaffMembers.isNotEmpty()) {
            Text(
                text = "Staff & Admin in Chat (${visibleHelpStaffMembers.size})",
                style = MaterialTheme.typography.labelLarge,
                color = SafetyEmerald
            )
            visibleHelpStaffMembers.forEach { member ->
                DmUserListRow(
                    member = member,
                    isCompanyThread = thread.isCompanyThread(),
                    showReportAction = false,
                    onToggleVideo = {
                        val opening = !member.isVideoViewing
                        onToggleViewVideo(member)
                        if (opening) onClose()
                    },
                    onClick = {
                        if (!member.isSelf) {
                            onClose()
                            onSelectUser(member.uid)
                        }
                    },
                    onLongClick = {
                        if (!member.isSelf) {
                            onLongPressUser(member)
                        }
                    }
                )
            }
        }

        if (leaders.isNotEmpty()) {
            Text(
                text = if (isMassVoxStaffList) {
                    "Admins & Staff (${leaders.size})"
                } else {
                    "Group Admins & Staff (${leaders.size})"
                },
                style = MaterialTheme.typography.labelLarge,
                color = ModAmber
            )
            leaders.forEach { member ->
                DmUserListRow(
                    member = member,
                    isCompanyThread = thread.isCompanyThread(),
                    showRemoveAction = member.canRemove && onRemoveMember != null,
                    onRemove = { pendingRemoveMember = member },
                    showReportAction = isGroupThread && !member.isSelf && onReportUser != null,
                    onReport = {
                        onClose()
                        onReportUser?.invoke(member.uid, member.displayName)
                    },
                    onToggleVideo = {
                        val opening = !member.isVideoViewing
                        onToggleViewVideo(member)
                        if (opening) onClose()
                    },
                    onClick = {
                        if (!member.isSelf) {
                            onClose()
                            onSelectUser(member.uid)
                        }
                    },
                    onLongClick = {
                        if (!member.isSelf) {
                            onLongPressUser(member)
                        }
                    }
                )
            }
        }

        if (regularMembers.isNotEmpty()) {
            Text(
                text = when {
                    isMassVoxStaffList -> "Users (${regularMembers.size})"
                    isGroupThread -> "Members (${regularMembers.size})"
                    else -> "Participants (${regularMembers.size})"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            regularMembers.forEach { member ->
                DmUserListRow(
                    member = member,
                    isCompanyThread = thread.isCompanyThread(),
                    showRemoveAction = member.canRemove && onRemoveMember != null,
                    onRemove = { pendingRemoveMember = member },
                    showReportAction = isGroupThread && !member.isSelf && onReportUser != null,
                    onReport = {
                        onClose()
                        onReportUser?.invoke(member.uid, member.displayName)
                    },
                    onToggleVideo = {
                        val opening = !member.isVideoViewing
                        onToggleViewVideo(member)
                        if (opening) onClose()
                    },
                    onClick = {
                        if (!member.isSelf) {
                            onClose()
                            onSelectUser(member.uid)
                        }
                    },
                    onLongClick = {
                        if (!member.isSelf) {
                            onLongPressUser(member)
                        }
                    }
                )
            }
        }
    }

    val confirmRemoveTarget = pendingRemoveMember
    if (confirmRemoveTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingRemoveMember = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PersonRemove,
                    contentDescription = "Remove user from DM",
                    tint = LiveCoral
                )
            },
            title = {
                Text(
                    text = "Remove ${confirmRemoveTarget.displayName} from this DM?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "${confirmRemoveTarget.displayName} will be removed from this DM and immediately disconnected from any active Live PTT or voice session."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = confirmRemoveTarget
                        pendingRemoveMember = null
                        onRemoveMember?.invoke(target.uid, target.displayName)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("dm_drawer_confirm_remove_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingRemoveMember = null },
                    modifier = Modifier.testTag("dm_drawer_cancel_remove_button")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("dm_drawer_remove_confirm_dialog")
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DmUserListRow(
    member: DmUserListMember,
    isCompanyThread: Boolean = false,
    showRemoveAction: Boolean = false,
    onRemove: () -> Unit = {},
    showReportAction: Boolean = false,
    onReport: () -> Unit = {},
    onToggleVideo: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val isLeader = member.isGroupAdmin || member.isSupervisor || member.isSupport
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                enabled = !member.isSelf,
                onClick = onClick,
                onLongClick = {
                    if (!member.isSelf) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                }
            )
            .testTag("dm_user_list_row_${member.uid}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpeakingAvatarCircle(
                displayName = member.displayName,
                colorHex = member.colorHex,
                speakingLevel = if (member.isOnMic) 0.85f else 0f,
                micActive = member.isOnMic,
                size = 32.dp,
                photoBase64 = member.photoBase64,
                userId = member.uid
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PresenceStatusDot(status = member.status)
                    val formattedMemberName = formatStaffPrefixedUsername(
                        name = member.displayName,
                        tier = member.staffTier,
                        userId = member.uid
                    )
                    Text(
                        text = if (member.isSelf) "$formattedMemberName (You)" else formattedMemberName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = usernameColor(member.staffTier, isRoomLeader = isLeader, userId = member.uid),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .openReportUsernameBorder(member.uid)
                    )
                    // Live camera icon directly next to name when user is broadcasting video
                    if (member.isBroadcastingVideo) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Broadcasting live video",
                            tint = LiveCoral,
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("dm_roster_cam_icon_${member.uid}")
                        )
                    }
                    // Little mic icon directly next to name when user is on the microphone
                    if (member.isOnMic) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "On microphone",
                            tint = if (member.isGroupAdmin) ModAmber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("dm_roster_mic_icon_${member.uid}")
                        )
                    }
                    // Red dot directly next to name when user is muted
                    if (member.isMuted) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                                .semantics { contentDescription = "Muted" }
                                .testTag("dm_roster_muted_dot_${member.uid}")
                        )
                    }
                    if (member.isPttEnabled && !member.isMuted) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "PTT enabled",
                            tint = SafetyEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    StaffTierBadge(tier = member.staffTier, userId = member.uid)
                    val roleLabel = when {
                        member.staffTier.isStaff() -> null
                        member.isGroupAdmin -> "Host"
                        member.isSupervisor -> if (isCompanyThread) "Supervisor" else "Mod"
                        else -> null
                    }
                    if (roleLabel != null) {
                        val badgeColor = when {
                            member.isGroupAdmin -> ModAmber
                            member.isSupervisor -> MaterialTheme.colorScheme.primary
                            else -> SafetyEmerald
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    val statusLabel = when {
                        member.isBroadcastingVideo && member.isVideoViewing -> "Live Video · Viewing"
                        member.isBroadcastingVideo -> "Broadcasting Live Video"
                        member.isOnMic && member.isGroupAdmin -> "Priority Mic Live (Talk-Over)"
                        member.isOnMic -> "On microphone"
                        member.isMuted -> "Muted"
                        member.isVisibleHelpStaff -> "In Chat · Assisting"
                        member.isPttEnabled && member.status == PresenceStatus.ONLINE -> "PTT Ready · Online"
                        member.isPttEnabled -> "PTT Ready"
                        else -> member.status.label
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            member.isBroadcastingVideo -> LiveCoral
                            member.isOnMic && member.isGroupAdmin -> ModAmber
                            member.isOnMic -> MaterialTheme.colorScheme.primary
                            member.isMuted -> LiveCoral
                            member.status == PresenceStatus.ONLINE -> PresenceOnlineGreen
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }
            if (member.isBroadcastingVideo) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (member.isVideoViewing) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    } else {
                        LiveCoral.copy(alpha = 0.18f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (member.isVideoViewing) MaterialTheme.colorScheme.primary else LiveCoral.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleVideo)
                        .testTag("dm_roster_video_toggle_${member.uid}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (member.isVideoViewing) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = if (member.isVideoViewing) {
                                "Hide ${member.displayName}'s video"
                            } else {
                                "Watch ${member.displayName}'s video"
                            },
                            tint = if (member.isVideoViewing) MaterialTheme.colorScheme.primary else LiveCoral,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                member.isSelf && member.isVideoViewing -> "Hide"
                                member.isSelf -> "Preview"
                                member.isVideoViewing -> "Hide"
                                else -> "Watch"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (member.isVideoViewing) MaterialTheme.colorScheme.primary else LiveCoral
                        )
                    }
                }
            }
            if (showReportAction) {
                IconButton(
                    onClick = onReport,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_roster_report_user_${member.uid}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Report ${member.displayName}",
                        tint = LiveCoral,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
            if (showRemoveAction) {
                OutlinedButton(
                    onClick = onRemove,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LiveCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 6.dp)
                        .testTag("dm_roster_remove_user_${member.uid}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonRemove,
                        contentDescription = "Remove ${member.displayName} from DM",
                        tint = LiveCoral,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Remove",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun DmTopDropdownChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

