package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.LiveDisplayNameRegistry
import com.example.data.StaffTier
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme

private data class GroupReceiptMemberRowData(
    val uid: String,
    val displayName: String,
    val handle: String,
    val photoBase64: String,
    val avatarColorHex: String,
    val roleBadge: String?,
    val hasSeen: Boolean,
    val hasListened: Boolean
)

/**
 * Clean modal bottom sheet for Group DM Admins (and VOX Staff) showing per-member
 * Listen/Unheard receipts for voice notes & PTT clips, or Seen/Unseen receipts for
 * text and media messages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupMessageReceiptsSummarySheet(
    message: DirectMessage,
    thread: DirectThread,
    currentUserId: String,
    directoryByUid: Map<String, DirectoryEntry> = emptyMap(),
    onDismiss: () -> Unit
) {
    val vox = VoxTheme.colors
    val popup = VoxTheme.popupStyle
    val isAudio = message.isAudioReceiptMessage()

    val memberRows = remember(
        thread.participantIds,
        thread.participantNamesById,
        thread.bannedUserIds,
        message.senderId,
        message.seenBy,
        message.listenedBy,
        directoryByUid
    ) {
        thread.participantIds
            .asSequence()
            .filter { uid ->
                uid.isNotBlank() &&
                    uid != message.senderId &&
                    !thread.isBannedInGroup(uid)
            }
            .distinct()
            .map { uid ->
                val dir = directoryByUid[uid]
                val storedName = dir?.displayName?.trim().orEmpty()
                    .ifBlank { thread.participantNamesById[uid]?.trim().orEmpty() }
                    .ifBlank { "Member" }
                val resolvedName = LiveDisplayNameRegistry.resolve(uid, storedName)
                val memberTier = StaffTier.fromRaw(dir?.staffTier)
                GroupReceiptMemberRowData(
                    uid = uid,
                    displayName = if (uid == currentUserId) "$resolvedName (You)" else resolvedName,
                    handle = dir?.handle?.trim().orEmpty(),
                    photoBase64 = dir?.photoBase64.orEmpty(),
                    avatarColorHex = dir?.avatarColorHex?.takeIf { it.isNotBlank() } ?: "#0088FF",
                    roleBadge = thread.groupRoleBadgeFor(uid, memberTier),
                    hasSeen = message.seenBy.contains(uid),
                    hasListened = message.listenedBy.contains(uid)
                )
            }
            .toList()
    }

    val completedMembers = remember(memberRows, isAudio) {
        memberRows.filter { if (isAudio) it.hasListened else it.hasSeen }
    }
    val pendingMembers = remember(memberRows, isAudio) {
        memberRows
            .filterNot { if (isAudio) it.hasListened else it.hasSeen }
            .sortedByDescending { it.hasSeen }
    }
    val totalCount = memberRows.size

    val previewText = remember(message) {
        when {
            message.isAudioReceiptMessage() -> {
                val secs = message.audioDurationSec.coerceAtLeast(1L)
                "Voice / PTT audio · ${secs}s"
            }
            message.isQuickVideo() -> "Quick video clip"
            message.isViewOnceSnap() -> "View-once photo"
            message.isPhotoMessage() && message.text.isBlank() -> "Photo message"
            message.isGroupUrgentAlert() -> "Urgent Alert: ${message.text.replace('\n', ' ').trim().take(80)}"
            else -> message.text.replace(Regex("\\s+"), " ").trim().take(90)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = popup.sheetShape,
        containerColor = popup.surfaceColor(vox),
        modifier = Modifier.testTag("group_message_receipts_sheet")
    ) {
        VoxLayoutTopAccentStrip()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = if (isAudio) Icons.Rounded.Headphones else Icons.Rounded.DoneAll,
                        contentDescription = if (isAudio) {
                            stringResource(R.string.group_receipts_sheet_title_audio)
                        } else {
                            stringResource(R.string.group_receipts_sheet_title_message)
                        },
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(9.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAudio) {
                            stringResource(R.string.group_receipts_sheet_title_audio)
                        } else {
                            stringResource(R.string.group_receipts_sheet_title_message)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (previewText.isNotBlank()) {
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Count Summary Pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SafetyEmerald.copy(alpha = if (vox.isDark) 0.22f else 0.14f),
                    border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = if (isAudio) Icons.Rounded.GraphicEq else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = SafetyEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isAudio) {
                                "Listened: ${completedMembers.size}/$totalCount"
                            } else {
                                "Seen: ${completedMembers.size}/$totalCount"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SafetyEmerald,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (pendingMembers.isEmpty()) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        ModAmber.copy(alpha = if (vox.isDark) 0.20f else 0.14f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (pendingMembers.isEmpty()) {
                            MaterialTheme.colorScheme.outlineVariant
                        } else {
                            ModAmber.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (pendingMembers.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else ModAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isAudio) {
                                "Unheard: ${pendingMembers.size}"
                            } else {
                                "Unseen: ${pendingMembers.size}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (pendingMembers.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else ModAmber,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Section 1: Listened / Seen
            Text(
                text = if (isAudio) {
                    "${stringResource(R.string.group_receipts_section_listened)} (${completedMembers.size})"
                } else {
                    "${stringResource(R.string.group_receipts_section_seen)} (${completedMembers.size})"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = SafetyEmerald
            )
            if (completedMembers.isEmpty()) {
                Text(
                    text = if (isAudio) {
                        "No group members have played this audio yet."
                    } else {
                        "No group members have opened this message yet."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    completedMembers.forEach { member ->
                        GroupReceiptMemberRow(
                            member = member,
                            isCompleted = true,
                            secondaryStatusLabel = null
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Section 2: Haven't Listened / Haven't Opened Chat Yet
            Text(
                text = if (isAudio) {
                    "${stringResource(R.string.group_receipts_section_unheard)} (${pendingMembers.size})"
                } else {
                    "${stringResource(R.string.group_receipts_section_unseen)} (${pendingMembers.size})"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = if (pendingMembers.isEmpty()) SafetyEmerald else LiveCoral
            )
            if (pendingMembers.isEmpty()) {
                Text(
                    text = if (isAudio) {
                        "Everyone in the group has listened!"
                    } else {
                        "Everyone in the group has seen this message!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SafetyEmerald,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pendingMembers.forEach { member ->
                        val statusHint = if (isAudio) {
                            if (member.hasSeen) {
                                stringResource(R.string.group_receipts_opened_not_listened)
                            } else {
                                stringResource(R.string.group_receipts_not_opened_yet)
                            }
                        } else {
                            stringResource(R.string.group_receipts_not_opened_yet)
                        }
                        GroupReceiptMemberRow(
                            member = member,
                            isCompleted = false,
                            secondaryStatusLabel = statusHint
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun GroupReceiptMemberRow(
    member: GroupReceiptMemberRowData,
    isCompleted: Boolean,
    secondaryStatusLabel: String?
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isCompleted) {
                SafetyEmerald.copy(alpha = 0.30f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_receipt_member_${member.uid}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeakingAvatarCircle(
                displayName = member.displayName,
                colorHex = member.avatarColorHex,
                speakingLevel = 0f,
                micActive = false,
                size = 38.dp,
                photoBase64 = member.photoBase64
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = member.displayName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!member.roleBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = member.roleBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (member.handle.isNotBlank()) {
                    Text(
                        text = "@${member.handle.removePrefix("@")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!secondaryStatusLabel.isNullOrBlank()) {
                    Text(
                        text = secondaryStatusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (member.hasSeen) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                contentDescription = if (isCompleted) "Completed" else "Pending",
                tint = if (isCompleted) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
