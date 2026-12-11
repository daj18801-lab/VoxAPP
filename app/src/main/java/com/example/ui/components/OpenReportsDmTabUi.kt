package com.example.ui.components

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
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
    val isCurrentlySuspended: Boolean = false,
    val contextDiffs: List<StaffContextDiffEntry> = emptyList()
) {
    val openCount: Int get() = reports.size
    val latestReport: SafetyReport? get() = reports.firstOrNull()
    val reportIds: List<String> get() = reports.map { it.id }.filter { it.isNotBlank() }

    companion object {
        fun buildGroups(
            openReports: List<SafetyReport>,
            directoryByUid: Map<String, DirectoryEntry>,
            pendingBanUserIds: Set<String> = emptySet(),
            suspendedUserIds: Set<String> = emptySet(),
            liveRooms: List<com.example.data.ChatRoom> = emptyList()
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
                    val diffs = buildStaffContextDiffs(
                        reports = sorted,
                        directoryEntry = entry,
                        hostedRooms = liveRooms.filter { it.hostId == uid }
                    )
                    OpenReportedUserItem(
                        targetUserId = uid,
                        displayName = name,
                        avatarColorHex = entry?.avatarColorHex ?: "#FF5A6E",
                        photoBase64 = entry?.photoBase64.orEmpty(),
                        staffTier = entry?.tierEnum() ?: StaffTier.USER,
                        reports = sorted,
                        hasPendingBanRequest = uid in pendingBanUserIds,
                        isCurrentlySuspended = uid in suspendedUserIds,
                        contextDiffs = diffs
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("open_report_user_row_${item.targetUserId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeakingAvatarCircle(
                displayName = item.displayName,
                colorHex = item.avatarColorHex,
                speakingLevel = 0f,
                micActive = false,
                size = 40.dp,
                photoBase64 = item.photoBase64,
                userId = item.targetUserId
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                    val resolvedReportTier = when {
                        item.targetUserId in LocalDisguisedAdminUserIds.current ->
                            LocalEffectiveStaffTiersByUserId.current[item.targetUserId] ?: StaffTier.USER
                        item.staffTier == StaffTier.USER ->
                            LocalEffectiveStaffTiersByUserId.current[item.targetUserId] ?: StaffTier.USER
                        else -> item.staffTier
                    }
                    StaffTierBadge(tier = resolvedReportTier, userId = item.targetUserId)
                    if (resolvedReportTier == StaffTier.USER &&
                        item.targetUserId !in LocalVipBadgeUserIds.current &&
                        item.targetUserId in LocalProUserIds.current
                    ) {
                        ProMemberBadge(tier = resolvedReportTier)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral
                    ) {
                        Text(
                            text = "${item.openCount} Open",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                        )
                    }
                }

                if (item.hasPendingBanRequest || item.isCurrentlySuspended) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (item.hasPendingBanRequest) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ModAmber.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Ban Pending Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = ModAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                )
                            }
                        } else if (item.isCurrentlySuspended) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LiveCoral.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Suspended",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = LiveCoral,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                    }
                }

                if (item.contextDiffs.isNotEmpty()) {
                    StaffContextDiffLine(
                        diffs = item.contextDiffs,
                        tagKey = "open_report_${item.targetUserId}"
                    )
                }

                if (latest != null) {
                    Text(
                        text = "${latest.categoryEnum().shortLabel()}: ${latest.details}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "By ${latest.reporterName.ifBlank { "Member" }} · ${formatTimestampShort(latest.createdAt)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Tap · Hold",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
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
 * Compact 2-column action window for a reported user inside the Staff & Admin Open Reports tab.
 * All options are immediately visible without scrolling.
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
    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral,
        modifier = Modifier.testTag("open_report_long_press_menu")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f))
                .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpeakingAvatarCircle(
                displayName = item.displayName,
                colorHex = item.avatarColorHex,
                speakingLevel = 0f,
                micActive = false,
                size = 32.dp,
                photoBase64 = item.photoBase64,
                userId = item.targetUserId
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = usernameColor(item.staffTier, userId = item.targetUserId),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.openReportUsernameBorder(item.targetUserId)
                )
                Text(
                    text = "${item.openCount} open report${if (item.openCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = LiveCoral
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(34.dp)
                    .testTag("open_report_menu_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close menu",
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportActionGridTile(
                    icon = Icons.Rounded.Flag,
                    label = "Open Report",
                    tint = LiveCoral,
                    testTag = "open_report_action_open_report",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenReport()
                    }
                )
                ReportActionGridTile(
                    icon = Icons.Rounded.Gavel,
                    label = "Resolve",
                    tint = ModAmber,
                    testTag = "open_report_action_resolve",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onResolve()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportActionGridTile(
                    icon = Icons.Rounded.Mail,
                    label = "Open DM",
                    tint = SnapBlue,
                    testTag = "open_report_action_open_dm",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onOpenDm()
                    }
                )
                ReportActionGridTile(
                    icon = Icons.Rounded.NoteAdd,
                    label = "Add Note",
                    tint = MaterialTheme.colorScheme.primary,
                    testTag = "open_report_action_add_note",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAddNote()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportActionGridTile(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = "Ask Admin",
                    tint = LiveCoral,
                    testTag = "open_report_action_ask_admin",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onAskForAdmin()
                    }
                )
                if (isAdmin) {
                    ReportActionGridTile(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = "Send Alert",
                        tint = VoiceCyan,
                        testTag = "open_report_action_send_message",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onSendMessage()
                        }
                    )
                } else {
                    ReportActionGridTile(
                        icon = Icons.Rounded.DoneAll,
                        label = "Close Report",
                        tint = SafetyEmerald,
                        testTag = "open_report_action_close_resolved",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onCloseReportAsResolved()
                        }
                    )
                }
            }

            if (isAdmin) {
                ReportActionWidePill(
                    icon = Icons.Rounded.DoneAll,
                    label = "Close Report (Mark Resolved)",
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
 * Compact 2-column resolve action window opened from "Resolve" in the Open Report flow.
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
    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = ModAmber,
        modifier = Modifier.testTag("resolve_report_action_menu")
    ) {
        VoxCompactDialogHeader(
            title = "Resolve · ${item.displayName}",
            subtitle = "${item.openCount} open report${if (item.openCount == 1) "" else "s"} · Pick action",
            icon = Icons.Rounded.Gavel,
            accentColor = ModAmber,
            onDismiss = onDismiss
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportActionGridTile(
                    icon = Icons.Rounded.MicOff,
                    label = "Mute",
                    tint = ModAmber,
                    testTag = "resolve_action_mute",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onMute()
                    }
                )
                ReportActionGridTile(
                    icon = Icons.Rounded.Timer,
                    label = "Suspend",
                    tint = ModAmber,
                    testTag = "resolve_action_suspend",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onSuspend()
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportActionGridTile(
                    icon = Icons.Rounded.Lock,
                    label = "Restrict",
                    tint = VoiceCyan,
                    testTag = "resolve_action_restrict",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onRestrictPrivileges()
                    }
                )
                ReportActionGridTile(
                    icon = Icons.Rounded.Block,
                    label = if (isAdmin) "Ban" else "Request Ban",
                    tint = LiveCoral,
                    testTag = "resolve_action_ban",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onDismiss()
                        onBanOrRequestBan()
                    }
                )
            }

            ReportActionWidePill(
                icon = Icons.Rounded.CheckCircle,
                label = "Close Report (No Action)",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffMuteDurationDialog(
    targetName: String,
    onConfirmMute: (minutes: Long, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMinutes by remember { mutableLongStateOf(60L) }
    var reason by remember { mutableStateOf("") }
    val presets = listOf(15L to "15m", 60L to "1h", 360L to "6h", 1440L to "24h", 10080L to "7d")

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = ModAmber
    ) {
        VoxCompactDialogHeader(
            title = "Mute · $targetName",
            subtitle = "Silences PTT & chat, resolves report",
            icon = Icons.Rounded.MicOff,
            accentColor = ModAmber,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                presets.forEach { (mins, label) ->
                    val selected = selectedMinutes == mins
                    Surface(
                        onClick = { selectedMinutes = mins },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) ModAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            if (selected) 1.25.dp else 1.dp,
                            if (selected) ModAmber else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 32.dp)
                            .testTag("mute_duration_$mins")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 5.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) ModAmber else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(200) },
                label = { Text("Reason", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("Disruptive audio or chat…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 2,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mute_reason_input")
            )
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Mute & Resolve",
            confirmContainerColor = ModAmber,
            confirmContentColor = Color(0xFF1F1600),
            confirmTestTag = "confirm_mute_user_button",
            onConfirm = {
                onConfirmMute(selectedMinutes, reason.trim())
                onDismiss()
            }
        )
    }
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

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral
    ) {
        VoxCompactDialogHeader(
            title = if (isAdmin) "Ban · $targetName" else "Request Ban · $targetName",
            subtitle = if (isAdmin) "Permanent account & device ban" else "Suspends & notifies App Admins",
            icon = Icons.Rounded.Block,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it.take(360) },
                label = { Text("Reason (min 3 chars)", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("Violation or evidence…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ban_or_request_ban_reason_input")
            )
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = if (isAdmin) "Ban Permanently" else "Request Ban",
            confirmEnabled = trimmed.length >= 3,
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "confirm_ban_or_request_ban_button",
            onConfirm = {
                if (trimmed.length >= 3) {
                    onConfirm(trimmed)
                    onDismiss()
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AskForAdminDialog(
    targetName: String,
    openReportCount: Int,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    val quickReasons = listOf(
        "Needs Admin" to "Needs App Admin to review and resolve this open report.",
        "Severe" to "Severe safety policy violation — requesting Admin intervention.",
        "Repeat" to "Repeat reported user — needs Admin review for escalated action."
    )

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral
    ) {
        VoxCompactDialogHeader(
            title = "Ask Admin · $targetName",
            subtitle = "$openReportCount open report${if (openReportCount == 1) "" else "s"}",
            icon = Icons.Rounded.AdminPanelSettings,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                quickReasons.forEach { (chip, text) ->
                    val picked = note == text
                    Surface(
                        onClick = { note = text },
                        shape = RoundedCornerShape(8.dp),
                        color = if (picked) LiveCoral.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            if (picked) 1.25.dp else 1.dp,
                            if (picked) LiveCoral else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (picked) LiveCoral else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = { Text("Note for Admin", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("What needs Admin review…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ask_for_admin_note_input")
            )
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Notify Admin",
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "confirm_ask_for_admin_button",
            onConfirm = {
                onConfirm(note.trim().ifBlank { "Needs Admin review to resolve open report." })
                onDismiss()
            }
        )
    }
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

    VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 316.dp,
        widthFraction = 0.84f,
        accentBorderColor = SnapBlue
    ) {
        VoxCompactDialogHeader(
            title = "Notes · $targetName",
            subtitle = "${notes.size} file note${if (notes.size == 1) "" else "s"}",
            icon = Icons.Rounded.Description,
            accentColor = SnapBlue,
            onDismiss = onDismiss
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(450) },
                label = { Text("Private staff note", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("Add note for $targetName…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_staff_note_input")
            )
            if (notes.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 148.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(notes.take(15), key = { it.id }) { n ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, top = 5.dp, bottom = 5.dp, end = if (isAdmin && onDeleteNote != null) 2.dp else 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = n.reason,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${n.reporterName.ifBlank { n.actorRole }} · ${formatTimestampShort(n.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isAdmin && onDeleteNote != null && n.id.isNotBlank()) {
                                    IconButton(
                                        onClick = { pendingDeleteNote = n },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("delete_open_report_file_note_${n.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Remove note from user file",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = onDismiss,
            confirmLabel = "Save Note",
            confirmEnabled = trimmed.length >= 2,
            confirmTestTag = "confirm_add_staff_note_button",
            onConfirm = {
                if (trimmed.length >= 2) {
                    onSaveNote(trimmed)
                    onDismiss()
                }
            }
        )
    }

    pendingDeleteNote?.let { targetNote ->
        VoxCompactDialog(
            onDismissRequest = { pendingDeleteNote = null },
            maxWidth = 300.dp,
            widthFraction = 0.82f,
            accentBorderColor = MaterialTheme.colorScheme.error
        ) {
            VoxCompactDialogHeader(
                title = "Remove Note?",
                subtitle = targetName,
                icon = Icons.Rounded.Delete,
                accentColor = MaterialTheme.colorScheme.error,
                onDismiss = { pendingDeleteNote = null }
            )
            Text(
                text = "\"${targetNote.reason.take(160)}\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
            VoxCompactDialogFooter(
                dismissLabel = "Cancel",
                onDismiss = { pendingDeleteNote = null },
                confirmLabel = "Remove",
                confirmContainerColor = MaterialTheme.colorScheme.error,
                confirmContentColor = MaterialTheme.colorScheme.onError,
                confirmTestTag = "confirm_delete_open_report_file_note_button",
                onConfirm = {
                    onDeleteNote?.invoke(targetNote)
                    pendingDeleteNote = null
                }
            )
        }
    }
}

@Composable
private fun ReportActionGridTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.30f)),
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReportActionWidePill(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.38f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
