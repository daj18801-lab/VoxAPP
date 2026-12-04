package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DirectoryEntry
import com.example.data.SafetyReport
import com.example.data.StaffTier
import com.example.data.UserFileNote
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import kotlinx.coroutines.flow.Flow

/**
 * Aggregated open-report summary for one reported user, rendered inside the
 * Staff & Admin "Open Reports" tab on the Private DM list.
 */
data class OpenReportedUserItem(
    val targetUserId: String,
    val displayName: String,
    val avatarColorHex: String,
    val photoBase64: String,
    val staffTier: StaffTier,
    val reports: List<SafetyReport>,
    val hasPendingBanRequest: Boolean = false,
    val isCurrentlySuspended: Boolean = false
) {
    val openCount: Int get() = reports.size
    val latestReport: SafetyReport? get() = reports.firstOrNull()
    val reportIds: List<String> get() = reports.map { it.id }.filter { it.isNotBlank() }

    companion object {
        fun buildGroups(
            openReports: List<SafetyReport>,
            directoryByUid: Map<String, DirectoryEntry>,
            pendingBanUserIds: Set<String> = emptySet(),
            suspendedUserIds: Set<String> = emptySet()
        ): List<OpenReportedUserItem> {
            return openReports
                .filter { it.targetUserId.isNotBlank() }
                .groupBy { it.targetUserId }
                .map { (uid, list) ->
                    val sorted = list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    val entry = directoryByUid[uid]
                    val name = entry?.effectiveDisplayName()?.ifBlank { null }
                        ?: sorted.firstOrNull()?.targetName?.ifBlank { null }
                        ?: "Member"
                    OpenReportedUserItem(
                        targetUserId = uid,
                        displayName = name,
                        avatarColorHex = entry?.avatarColorHex ?: "#FF5A6E",
                        photoBase64 = entry?.photoBase64.orEmpty(),
                        staffTier = entry?.tierEnum() ?: StaffTier.USER,
                        reports = sorted,
                        hasPendingBanRequest = uid in pendingBanUserIds,
                        isCurrentlySuspended = uid in suspendedUserIds
                    )
                }
                .sortedByDescending { it.latestReport?.createdAt?.toDate()?.time ?: 0L }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OpenReportedUserRow(
    item: OpenReportedUserItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = item.latestReport
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, LiveCoral.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("open_report_user_row_${item.targetUserId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpeakingAvatarCircle(
                displayName = item.displayName,
                colorHex = item.avatarColorHex,
                speakingLevel = 0f,
                micActive = false,
                size = 46.dp,
                photoBase64 = item.photoBase64,
                userId = item.targetUserId
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = usernameColor(item.staffTier, userId = item.targetUserId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .openReportUsernameBorder(item.targetUserId)
                    )
                    StaffTierBadge(tier = item.staffTier)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral
                    ) {
                        Text(
                            text = "${item.openCount} Open",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (item.hasPendingBanRequest || item.isCurrentlySuspended) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (item.hasPendingBanRequest) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ModAmber.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Ban Pending Admin Approval",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ModAmber,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else if (item.isCurrentlySuspended) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LiveCoral.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Suspended",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LiveCoral,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (latest != null) {
                    Text(
                        text = "${latest.categoryEnum().label}: ${latest.details}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "By ${latest.reporterName.ifBlank { "Member" }} · ${formatTimestampShort(latest.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Hold for actions",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Long-press popup menu for a reported user inside the Staff & Admin Open Reports tab.
 * Options: Open Report, Resolve, Send Message, Open DM, Ask for Admin, Add Note, Close Report.
 */
@Composable
fun OpenReportUserLongPressMenuDialog(
    item: OpenReportedUserItem,
    isAdmin: Boolean,
    onOpenReport: () -> Unit,
    onResolve: () -> Unit,
    onSendMessage: () -> Unit,
    onOpenDm: () -> Unit,
    onAskForAdmin: () -> Unit,
    onAddNote: () -> Unit,
    onCloseReportAsResolved: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_report_long_press_menu")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpeakingAvatarCircle(
                        displayName = item.displayName,
                        colorHex = item.avatarColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        size = 42.dp,
                        photoBase64 = item.photoBase64,
                        userId = item.targetUserId
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = usernameColor(item.staffTier, userId = item.targetUserId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.openReportUsernameBorder(item.targetUserId)
                        )
                        Text(
                            text = "${item.openCount} open safety report${if (item.openCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveCoral
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_report_menu_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close menu")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                ReportMenuActionRow(
                    icon = Icons.Rounded.Flag,
                    label = "Open Report",
                    subtitle = "Inspect all ${item.openCount} open report details",
                    tint = LiveCoral,
                    testTag = "open_report_action_open_report",
                    onClick = {
                        onDismiss()
                        onOpenReport()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.Gavel,
                    label = "Resolve",
                    subtitle = if (isAdmin) {
                        "Mute, Ban, Suspend, Restrict Privileges, or Close"
                    } else {
                        "Mute, Request Ban, Suspend, Restrict Privileges, or Close"
                    },
                    tint = ModAmber,
                    testTag = "open_report_action_resolve",
                    onClick = {
                        onDismiss()
                        onResolve()
                    }
                )

                if (isAdmin) {
                    ReportMenuActionRow(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = "Send Message",
                        subtitle = "Send an official notice or warning alert to user",
                        tint = VoiceCyan,
                        testTag = "open_report_action_send_message",
                        onClick = {
                            onDismiss()
                            onSendMessage()
                        }
                    )
                }

                ReportMenuActionRow(
                    icon = Icons.Rounded.Mail,
                    label = "Open DM",
                    subtitle = "Jump into a private chat with ${item.displayName}",
                    tint = SnapBlue,
                    testTag = "open_report_action_open_dm",
                    onClick = {
                        onDismiss()
                        onOpenDm()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = "Ask for Admin",
                    subtitle = "Notify an App Admin to review and resolve this report",
                    tint = LiveCoral,
                    testTag = "open_report_action_ask_admin",
                    onClick = {
                        onDismiss()
                        onAskForAdmin()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.NoteAdd,
                    label = "Add Note",
                    subtitle = "Record a private staff note on user's moderation file",
                    tint = MaterialTheme.colorScheme.primary,
                    testTag = "open_report_action_add_note",
                    onClick = {
                        onDismiss()
                        onAddNote()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.DoneAll,
                    label = "Close Report",
                    subtitle = "Closes report and marks as resolved",
                    tint = SafetyEmerald,
                    testTag = "open_report_action_close_resolved",
                    onClick = {
                        onDismiss()
                        onCloseReportAsResolved()
                    }
                )
            }
        }
    }
}

/**
 * Resolve action menu opened from "Resolve" in the Open Report user long-press menu.
 * Options: Mute, Ban (Admin = Ban; Staff = Request Ban & Suspend), Suspend, Restrict Privileges, Close Report (do nothing).
 */
@Composable
fun ResolveReportActionMenuDialog(
    item: OpenReportedUserItem,
    isAdmin: Boolean,
    onMute: () -> Unit,
    onBanOrRequestBan: () -> Unit,
    onSuspend: () -> Unit,
    onRestrictPrivileges: () -> Unit,
    onCloseReportNoAction: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("resolve_report_action_menu")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = "Resolve report",
                        tint = ModAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resolve · ${item.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Choose moderation action for ${item.openCount} open report${if (item.openCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close resolve menu")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                ReportMenuActionRow(
                    icon = Icons.Rounded.MicOff,
                    label = "Mute",
                    subtitle = "Temporarily mute user's voice (PTT) & messaging",
                    tint = ModAmber,
                    testTag = "resolve_action_mute",
                    onClick = {
                        onDismiss()
                        onMute()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.Block,
                    label = if (isAdmin) "Ban" else "Ban (Request Admin Approval)",
                    subtitle = if (isAdmin) {
                        "Permanently ban account & device and resolve report"
                    } else {
                        "Staff can't ban directly — suspends user & notifies Admin to approve ban"
                    },
                    tint = LiveCoral,
                    testTag = "resolve_action_ban",
                    onClick = {
                        onDismiss()
                        onBanOrRequestBan()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.Timer,
                    label = "Suspend",
                    subtitle = "Temporarily suspend account for a chosen duration",
                    tint = ModAmber,
                    testTag = "resolve_action_suspend",
                    onClick = {
                        onDismiss()
                        onSuspend()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.Lock,
                    label = "Restrict Privileges",
                    subtitle = if (isAdmin) {
                        "Disable or time-suspend specific VOX features"
                    } else {
                        "Time-suspend specific features (DMs, rooms, PTT, posts)"
                    },
                    tint = VoiceCyan,
                    testTag = "resolve_action_restrict",
                    onClick = {
                        onDismiss()
                        onRestrictPrivileges()
                    }
                )

                ReportMenuActionRow(
                    icon = Icons.Rounded.CheckCircle,
                    label = "Close Report",
                    subtitle = "Do nothing — marks report as closed without penalty",
                    tint = SafetyEmerald,
                    testTag = "resolve_action_close_no_action",
                    onClick = {
                        onDismiss()
                        onCloseReportNoAction()
                    }
                )
            }
        }
    }
}

@Composable
fun StaffMuteDurationDialog(
    targetName: String,
    onConfirmMute: (minutes: Long, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMinutes by remember { mutableLongStateOf(60L) }
    var reason by remember { mutableStateOf("") }
    val presets = listOf(15L to "15m", 60L to "1h", 360L to "6h", 1440L to "24h", 10080L to "7d")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.MicOff, contentDescription = "Mute user", tint = ModAmber)
        },
        title = { Text("Mute $targetName", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mutes voice (PTT) and messaging for the selected duration and resolves open reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { (mins, label) ->
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = { selectedMinutes = mins },
                            label = { Text(label) },
                            modifier = Modifier.testTag("mute_duration_$mins")
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(200) },
                    label = { Text("Reason") },
                    placeholder = { Text("Disruptive audio or chat behavior…") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mute_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmMute(selectedMinutes, reason.trim())
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ModAmber,
                    contentColor = Color(0xFF1F1600)
                ),
                modifier = Modifier.testTag("confirm_mute_user_button")
            ) {
                Text("Mute & Resolve", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RequestBanOrAdminBanDialog(
    targetName: String,
    isAdmin: Boolean,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val trimmed = reason.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.Block, contentDescription = "Ban user", tint = LiveCoral)
        },
        title = {
            Text(
                text = if (isAdmin) "Ban $targetName" else "Request Ban for $targetName",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LiveCoral.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isAdmin) {
                            "This permanently bans $targetName's account and device from VOX and marks their open reports resolved."
                        } else {
                            "Support Staff cannot directly ban users. Submitting this immediately suspends $targetName and sends a Ban Approval Request to App Admins."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(360) },
                    label = { Text("Reason (required)") },
                    placeholder = { Text("Explain the severe violation or evidence…") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = { Text("${trimmed.length}/360 characters (minimum 3)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ban_or_request_ban_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trimmed.length >= 3) {
                        onConfirm(trimmed)
                        onDismiss()
                    }
                },
                enabled = trimmed.length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_ban_or_request_ban_button")
            ) {
                Text(
                    text = if (isAdmin) "Ban Permanently" else "Suspend & Request Ban",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AskForAdminDialog(
    targetName: String,
    openReportCount: Int,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    val quickReasons = listOf(
        "Needs Admin review & decision" to "Needs App Admin to review and resolve this open report.",
        "Severe violation" to "Severe safety policy violation — requesting Admin intervention.",
        "Repeat offender" to "Repeat reported user — needs Admin review for escalated action."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = "Ask for Admin", tint = LiveCoral)
        },
        title = { Text("Ask for Admin · $targetName", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sends an immediate notification to App Admins to review and resolve $openReportCount open report${if (openReportCount == 1) "" else "s"} on $targetName.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickReasons.forEach { (chip, text) ->
                        FilterChip(
                            selected = note == text,
                            onClick = { note = text },
                            label = { Text(chip) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Message for Admin") },
                    placeholder = { Text("Explain what the Admin needs to resolve…") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_for_admin_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(note.trim().ifBlank { "Needs Admin review to resolve open report." })
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_ask_for_admin_button")
            ) {
                Text("Notify Admin", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddStaffNoteDialog(
    targetName: String,
    existingNotesFlow: Flow<List<UserFileNote>>,
    isAdmin: Boolean = false,
    onDeleteNote: ((UserFileNote) -> Unit)? = null,
    onSaveNote: (noteText: String) -> Unit,
    onDismiss: () -> Unit
) {
    val notes by existingNotesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var draft by remember { mutableStateOf("") }
    var pendingDeleteNote by remember { mutableStateOf<UserFileNote?>(null) }
    val trimmed = draft.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.Description, contentDescription = "Add staff note", tint = SnapBlue)
        },
        title = { Text("File Notes · $targetName", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(450) },
                    label = { Text("Add Private Staff Note") },
                    placeholder = { Text("Enter moderation note for $targetName's file…") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_staff_note_input")
                )
                if (notes.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Recent File Notes (${notes.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(notes.take(15), key = { it.id }) { n ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = if (isAdmin && onDeleteNote != null) 2.dp else 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = n.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${n.reporterName.ifBlank { n.actorRole }} · ${formatTimestampShort(n.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isAdmin && onDeleteNote != null && n.id.isNotBlank()) {
                                        IconButton(
                                            onClick = { pendingDeleteNote = n },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("delete_open_report_file_note_${n.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Remove note from user file",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trimmed.length >= 2) {
                        onSaveNote(trimmed)
                        onDismiss()
                    }
                },
                enabled = trimmed.length >= 2,
                modifier = Modifier.testTag("confirm_add_staff_note_button")
            ) {
                Text("Save Note", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    pendingDeleteNote?.let { targetNote ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Remove File Note?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Remove this note from $targetName's file?\n\n\"${targetNote.reason.take(180)}\"",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNote?.invoke(targetNote)
                        pendingDeleteNote = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_open_report_file_note_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ReportMenuActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
