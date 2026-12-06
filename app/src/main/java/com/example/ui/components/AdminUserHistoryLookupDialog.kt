package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminUserHistoryBundle
import com.example.data.ModActionType
import com.example.data.ModerationLog
import com.example.data.PerkGrant
import com.example.data.SafetyReport
import com.example.data.StaffTier
import com.example.data.UserFileNote
import com.example.data.formatUsdCents
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow

internal fun formatHistoryDateTime(ts: Timestamp?): String {
    val ms = ts?.toDate()?.time ?: 0L
    return formatHistoryDateTimeMillis(ms)
}

private fun formatHistoryDateTimeMillis(ms: Long): String {
    if (ms <= 0L) return "Date unavailable"
    return SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(ms))
}

private fun formatHistoryDateOnly(ts: Timestamp?): String {
    val ms = ts?.toDate()?.time ?: 0L
    if (ms <= 0L) return ""
    return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ms))
}

private enum class AdminHistoryFilterTab(val label: String) {
    ALL("All"),
    BANS_MUTES("Bans & Mutes"),
    PERKS("Perk Grants"),
    NOTES("Notes")
}

private val SESSION_RESET_REASON_PRESETS = listOf(
    "Stuck PTT or audio focus reset",
    "Frozen voice/video call cleanup",
    "Reconnect cleanly after audio drop"
)

/**
 * Confirmation dialog for Staff & Admins to trigger a real-time Force-Disconnect / Session Reset
 * on a target user so stuck audio, voice call, video call, room media, or PTT sessions clear cleanly.
 */
@Composable
fun ForceDisconnectSessionDialog(
    targetName: String,
    onConfirm: (reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    var reasonDraft by remember { mutableStateOf(SESSION_RESET_REASON_PRESETS.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            EnableVolumeDownPttInDialog()
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = "Force-disconnect session reset",
                tint = LiveCoral
            )
        },
        title = {
            Text(
                text = "Force-Disconnect & Reset",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Drop any stuck PTT, voice call, video call, or room audio/video session for $targetName so their device reconnects cleanly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Stuck PTT" to SESSION_RESET_REASON_PRESETS[0],
                        "Frozen Call" to SESSION_RESET_REASON_PRESETS[1],
                        "Clean Reconnect" to SESSION_RESET_REASON_PRESETS[2]
                    ).forEach { (chip, text) ->
                        FilterChip(
                            selected = reasonDraft == text,
                            onClick = { reasonDraft = text },
                            label = { Text(chip) },
                            modifier = Modifier.testTag("force_reset_preset_${chip.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                OutlinedTextField(
                    value = reasonDraft,
                    onValueChange = { reasonDraft = it.take(180) },
                    label = { Text("Reason (shown in staff log)") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("force_reset_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reasonDraft.trim().ifBlank { SESSION_RESET_REASON_PRESETS.first() }) },
                colors = ButtonDefaults.buttonColors(containerColor = LiveCoral),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("force_reset_confirm_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Sessions")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("force_reset_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Admin-only single-screen dossier pulling up a user's recent bans, mutes, safety reports,
 * perk grants, active account flags, and live internal staff/admin notes before making a call.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUserHistoryLookupDialog(
    snapshot: StaffUserQuickSnapshot,
    bundle: AdminUserHistoryBundle?,
    isLoading: Boolean,
    notesFlow: Flow<List<UserFileNote>>,
    onRefresh: () -> Unit,
    onAddNote: (noteText: String, onSaved: () -> Unit) -> Unit,
    onDeleteNote: (note: UserFileNote) -> Unit,
    onForceDisconnectSession: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val rawNotes by notesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val notes = remember(rawNotes) {
        rawNotes.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    var selectedTab by remember { mutableStateOf(AdminHistoryFilterTab.ALL) }
    var noteDraft by remember { mutableStateOf("") }
    var isSavingNote by remember { mutableStateOf(false) }

    val profile = bundle?.profile
    val modFile = bundle?.moderationFile
    val modLogs = bundle?.modLogs.orEmpty()
    val safetyReports = bundle?.safetyReports.orEmpty()
    val perkGrants = bundle?.perkGrants.orEmpty()

    val banMuteLogs = remember(modLogs) {
        modLogs.filter { log ->
            when (log.actionTypeEnum()) {
                ModActionType.BAN,
                ModActionType.UNBAN,
                ModActionType.SUSPEND,
                ModActionType.MUTE,
                ModActionType.UNMUTE,
                ModActionType.BOUNCE,
                ModActionType.UNBOUNCE,
                ModActionType.KICK,
                ModActionType.STAGE_MUTE,
                ModActionType.AUTO_MOD -> true
                else -> false
            }
        }
    }

    val nowMs = System.currentTimeMillis()
    val activeRestrictionBadges = remember(profile, nowMs) {
        profile?.activeFeatureRestrictionBadges(nowMs).orEmpty()
    }
    val hasActiveBanOrSuspension = (profile?.globallyBanned == true) ||
        (profile?.currentlySuspended() == true) ||
        (modFile?.isCurrentlySuspended() == true) ||
        (profile?.disableMic == true) ||
        (profile?.disableVideo == true) ||
        (profile?.disableMessaging == true) ||
        activeRestrictionBadges.isNotEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 540.dp)
                .heightIn(max = 680.dp)
                .testTag("admin_user_history_lookup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = usernameColor(StaffTier.ADMIN).copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Admin history lookup",
                                tint = usernameColor(StaffTier.ADMIN),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile?.displayName?.ifBlank { snapshot.displayName } ?: snapshot.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = usernameColor(snapshot.tier, isBusiness = snapshot.isBusinessAccount),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StaffTierBadge(tier = snapshot.tier, userId = snapshot.userId)
                        }
                        val handleText = profile?.handle?.takeIf { it.isNotBlank() }?.let { "@$it · " }.orEmpty()
                        Text(
                            text = "${handleText}Admin History & Notes Lookup",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("admin_history_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh history"
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("admin_history_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close lookup"
                        )
                    }
                }

                // Quick Account Status & Economy Pills
                if (profile != null) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (profile.globallyBanned) {
                            HistoryStatusBadge("BANNED", LiveCoral)
                        }
                        if (profile.currentlySuspended()) {
                            HistoryStatusBadge("SUSPENDED (${profile.remainingSuspensionLabel()})", ModAmber)
                        }
                        if (profile.disableMic) {
                            HistoryStatusBadge("MIC DISABLED", LiveCoral)
                        }
                        if (profile.disableMessaging) {
                            HistoryStatusBadge("DM DISABLED", LiveCoral)
                        }
                        val proTier = profile.effectiveProTier(snapshot.tier, nowMs)
                        if (profile.proLifetime) {
                            HistoryStatusBadge("PRO LIFETIME", VoiceCyan)
                        } else if (profile.isProSubscriberOnly(nowMs)) {
                            HistoryStatusBadge(proTier.label.uppercase(), VoiceCyan)
                        }
                        HistoryStatusBadge("${profile.formattedPointsBalance()} pts", SafetyEmerald)
                        if (profile.bonusPttSeconds > 0L) {
                            HistoryStatusBadge("Bonus PTT: ${profile.bonusPttMinutesRemaining()}m", VoiceCyan)
                        }
                        if (profile.bonusVoiceSeconds > 0L) {
                            HistoryStatusBadge("Bonus Voice: ${profile.bonusVoiceMinutesRemaining()}m", SafetyEmerald)
                        }
                        val tempColorRem = profile.tempNameColorRemainingLabel(nowMs)
                        if (tempColorRem.isNotBlank()) {
                            HistoryStatusBadge("7d Color: $tempColorRem", ModAmber)
                        }
                        val tempVipRem = profile.tempVipBadgeRemainingLabel(nowMs)
                        if (tempVipRem.isNotBlank()) {
                            HistoryStatusBadge("7d VIP Badge: $tempVipRem", ModAmber)
                        }
                        if (profile.totalSpentCents > 0L) {
                            HistoryStatusBadge("Spent: ${formatUsdCents(profile.totalSpentCents)}", SafetyEmerald)
                        }
                        val joinedDate = formatHistoryDateOnly(profile.createdAt)
                        if (joinedDate.isNotBlank()) {
                            HistoryStatusBadge("Joined $joinedDate", MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // 4-Metric Summary Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HistorySummaryStatTile(
                        label = "Bans/Mutes",
                        value = "${banMuteLogs.size}",
                        tint = if (banMuteLogs.isNotEmpty()) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    HistorySummaryStatTile(
                        label = "Perks",
                        value = "${perkGrants.size}",
                        tint = if (perkGrants.isNotEmpty()) VoiceCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    HistorySummaryStatTile(
                        label = "Reports",
                        value = "${maxOf(safetyReports.size, modFile?.reportCount ?: 0)}",
                        tint = if (safetyReports.isNotEmpty() || (modFile?.reportCount ?: 0) > 0) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    HistorySummaryStatTile(
                        label = "Notes",
                        value = "${notes.size}",
                        tint = SnapBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Filter Tabs (2x2 non-scrolling grid so all buttons are visible at once)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AdminHistoryFilterTab.entries.chunked(2).forEach { rowTabs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowTabs.forEach { tab ->
                                    val isSelected = selectedTab == tab
                                    Surface(
                                        onClick = { selectedTab = tab },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = if (isSelected) {
                                            null
                                        } else {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                        },
                                        shadowElevation = if (isSelected) 2.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .testTag("admin_history_tab_${tab.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Main Scrollable Dossier Content
                if (isLoading && bundle == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp))
                            Text(
                                text = "Loading bans, mutes, perks & notes…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 180.dp, max = 380.dp)
                            .testTag("admin_history_content_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 6.dp)
                    ) {
                        // Active Restrictions Summary (when viewing All or Bans & Mutes)
                        if ((selectedTab == AdminHistoryFilterTab.ALL || selectedTab == AdminHistoryFilterTab.BANS_MUTES) &&
                            hasActiveBanOrSuspension
                        ) {
                            item(key = "active_restrictions_card") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = LiveCoral.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Warning,
                                                contentDescription = null,
                                                tint = LiveCoral,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Active Account Restrictions",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = LiveCoral
                                            )
                                        }
                                        val reason = profile?.suspensionReason
                                            ?.ifBlank { modFile?.suspensionReason.orEmpty() }
                                            ?.ifBlank { modFile?.lastResolutionNote.orEmpty() }
                                            .orEmpty()
                                        if (reason.isNotBlank()) {
                                            Text(
                                                text = "Reason: $reason",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        val effectiveSuspendedUntil = maxOf(
                                            profile?.suspendedUntilMillis ?: 0L,
                                            modFile?.suspendedUntilMillis ?: 0L
                                        )
                                        if (effectiveSuspendedUntil > nowMs) {
                                            Text(
                                                text = "Suspended until: ${formatHistoryDateTimeMillis(effectiveSuspendedUntil)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        val lastWarnMs = modFile?.lastWarningAtMillis ?: 0L
                                        if (lastWarnMs > 0L) {
                                            Text(
                                                text = "Last warning: ${formatHistoryDateTimeMillis(lastWarnMs)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (modFile?.updatedAt != null) {
                                            Text(
                                                text = "File updated: ${formatHistoryDateTime(modFile.updatedAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (activeRestrictionBadges.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                activeRestrictionBadges.forEach { (badge, isPerm) ->
                                                    HistoryStatusBadge(
                                                        label = badge,
                                                        color = if (isPerm) LiveCoral else ModAmber
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // SECTION 1: Recent Bans, Mutes & Safety Reports
                        if (selectedTab == AdminHistoryFilterTab.ALL || selectedTab == AdminHistoryFilterTab.BANS_MUTES) {
                            item(key = "header_bans_mutes") {
                                HistorySectionHeader(
                                    icon = Icons.Rounded.Gavel,
                                    title = "Recent Bans, Mutes & Reports",
                                    count = banMuteLogs.size + safetyReports.size,
                                    tint = LiveCoral
                                )
                            }
                            if (banMuteLogs.isEmpty() && safetyReports.isEmpty()) {
                                item(key = "empty_bans_mutes") {
                                    HistoryEmptyCard("No recent bans, mutes, bounces, or safety reports on record.")
                                }
                            } else {
                                items(
                                    items = banMuteLogs.take(20),
                                    key = { "modlog_${it.id}_${it.createdAt?.seconds ?: 0L}" }
                                ) { log ->
                                    HistoryModLogRow(log = log)
                                }
                                items(
                                    items = safetyReports.take(15),
                                    key = { "report_${it.id}_${it.createdAt?.seconds ?: 0L}" }
                                ) { report ->
                                    HistorySafetyReportRow(report = report)
                                }
                            }
                        }

                        // SECTION 2: Perk Grants
                        if (selectedTab == AdminHistoryFilterTab.ALL || selectedTab == AdminHistoryFilterTab.PERKS) {
                            item(key = "header_perks") {
                                HistorySectionHeader(
                                    icon = Icons.Rounded.CardGiftcard,
                                    title = "Perk Grants & Passes",
                                    count = perkGrants.size,
                                    tint = VoiceCyan
                                )
                            }
                            if (perkGrants.isEmpty()) {
                                item(key = "empty_perks") {
                                    HistoryEmptyCard("No perk grants recorded for this account.")
                                }
                            } else {
                                items(
                                    items = perkGrants.take(20),
                                    key = { "perk_${it.id}_${it.effectiveTimestampMillis()}" }
                                ) { grant ->
                                    HistoryPerkGrantRow(grant = grant)
                                }
                            }
                        }

                        // SECTION 3: Internal Staff & Admin Notes + Quick Add
                        if (selectedTab == AdminHistoryFilterTab.ALL || selectedTab == AdminHistoryFilterTab.NOTES) {
                            item(key = "header_notes") {
                                HistorySectionHeader(
                                    icon = Icons.Rounded.Description,
                                    title = "Internal Notes",
                                    count = notes.size,
                                    tint = SnapBlue
                                )
                            }
                            item(key = "add_note_composer") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = noteDraft,
                                            onValueChange = { noteDraft = it.take(360) },
                                            label = { Text("Add internal admin note") },
                                            placeholder = { Text("Context before taking action…") },
                                            minLines = 2,
                                            maxLines = 3,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_history_add_note_input")
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Button(
                                                enabled = noteDraft.isNotBlank() && !isSavingNote,
                                                onClick = {
                                                    val clean = noteDraft.trim()
                                                    if (clean.isNotEmpty()) {
                                                        isSavingNote = true
                                                        onAddNote(clean) {
                                                            noteDraft = ""
                                                            isSavingNote = false
                                                        }
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("admin_history_save_note_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AddComment,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isSavingNote) "Saving…" else "Save Note")
                                            }
                                        }
                                    }
                                }
                            }
                            if (notes.isEmpty()) {
                                item(key = "empty_notes") {
                                    HistoryEmptyCard("No internal staff or admin notes yet.")
                                }
                            } else {
                                items(
                                    items = notes,
                                    key = { "note_${it.id}_${it.createdAt?.seconds ?: 0L}" }
                                ) { note ->
                                    HistoryInternalNoteRow(
                                        note = note,
                                        onDelete = { onDeleteNote(note) }
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onForceDisconnectSession != null) {
                        OutlinedButton(
                            onClick = onForceDisconnectSession,
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_history_reset_session_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = LiveCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset Session",
                                color = LiveCoral,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_history_done_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryStatusBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun HistorySummaryStatTile(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistorySectionHeader(
    icon: ImageVector,
    title: String,
    count: Int,
    tint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun HistoryEmptyCard(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun HistoryDateStamp(
    dateText: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HistoryModLogRow(log: ModerationLog) {
    val action = log.actionTypeEnum()
    val tint = when (action) {
        ModActionType.BAN, ModActionType.SUSPEND -> LiveCoral
        ModActionType.MUTE, ModActionType.BOUNCE, ModActionType.KICK, ModActionType.STAGE_MUTE -> ModAmber
        ModActionType.UNBAN, ModActionType.UNMUTE, ModActionType.UNBOUNCE -> SafetyEmerald
        else -> MaterialTheme.colorScheme.primary
    }
    val icon = when (action) {
        ModActionType.MUTE, ModActionType.STAGE_MUTE -> Icons.Rounded.MicOff
        ModActionType.BAN -> Icons.Rounded.Block
        else -> Icons.Rounded.Gavel
    }
    val dateLabel = remember(log.createdAt) { formatHistoryDateTime(log.createdAt) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HistoryDateStamp(dateText = dateLabel)
            if (log.reason.isNotBlank()) {
                Text(
                    text = log.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "By ${log.actorName.ifBlank { "Moderator" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistorySafetyReportRow(report: SafetyReport) {
    val isOpen = report.status.equals("OPEN", ignoreCase = true)
    val tint = if (isOpen) LiveCoral else ModAmber
    val dateLabel = remember(report.createdAt) { formatHistoryDateTime(report.createdAt) }
    val updatedLabel = remember(report.updatedAt) {
        report.updatedAt?.let { formatHistoryDateTime(it) }.orEmpty()
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.07f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Report · ${report.categoryEnum().label} (${report.status})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HistoryDateStamp(dateText = dateLabel)
            if (report.details.isNotBlank()) {
                Text(
                    text = report.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (report.resolutionNote.isNotBlank()) {
                val resolvedSuffix = if (!isOpen && updatedLabel.isNotBlank() && updatedLabel != dateLabel) {
                    " ($updatedLabel)"
                } else ""
                Text(
                    text = "Resolution: ${report.resolutionNote}$resolvedSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = SafetyEmerald
                )
            }
            Text(
                text = "Filed by ${report.reporterName.ifBlank { "Member" }} · ${report.roomTitle.ifBlank { "DM / Profile" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistoryPerkGrantRow(grant: PerkGrant) {
    val dateLabel = remember(grant.effectiveTimestampMillis()) {
        formatHistoryDateTimeMillis(grant.effectiveTimestampMillis())
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VoiceCyan.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = VoiceCyan,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = grant.perkLabel.ifBlank { grant.perkTypeEnum().label },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = VoiceCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HistoryDateStamp(dateText = dateLabel)
            if (grant.perkDetail.isNotBlank()) {
                Text(
                    text = grant.perkDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (grant.reason.isNotBlank()) {
                Text(
                    text = "Note: ${grant.reason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Granted by ${grant.grantedByName.ifBlank { "Staff" }} (${grant.grantedByTierEnum().label})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistoryInternalNoteRow(
    note: UserFileNote,
    onDelete: () -> Unit
) {
    val dateLabel = remember(note.createdAt) { formatHistoryDateTime(note.createdAt) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${note.reporterName.ifBlank { "Staff" }} · ${note.actorRole}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HistoryDateStamp(dateText = dateLabel)
                if (note.reason.isNotBlank()) {
                    Text(
                        text = note.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("admin_history_delete_note_${note.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete internal note",
                    tint = LiveCoral.copy(alpha = 0.8f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
