package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.DialogProperties
import com.example.data.ReportStatus
import com.example.data.SafetyReport
import com.example.data.UserActivityLimitPeek
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

/**
 * Quiet Staff & Admin Activity & Limit Peek dialog.
 * Read-only inspection of a user's recent 24h message & PTT clip counts, remaining tier minutes
 * and weekly stories, active cooldowns/bounces/rate limits, and report history without notifying
 * the user.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityLimitPeekDialog(
    snapshot: StaffUserQuickSnapshot,
    peek: UserActivityLimitPeek?,
    isLoading: Boolean,
    isAdminViewer: Boolean,
    onRefresh: () -> Unit,
    onOpenAdminHistory: (() -> Unit)? = null,
    onOpenForceDisconnect: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        val primaryAccent = MaterialTheme.colorScheme.primary
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            border = popup.borderStroke(vox, primaryAccent),
            tonalElevation = 6.dp,
            shadowElevation = popup.shadowElevation,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 700.dp)
                .testTag("activity_limit_peek_dialog")
        ) {
            VoxLayoutAccentFrame(accentColor = primaryAccent) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primaryAccent.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = "Quiet Activity Peek",
                                tint = primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = peek?.displayName?.ifBlank { snapshot.displayName } ?: snapshot.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = usernameColor(snapshot.tier, userId = snapshot.userId),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            StaffTierBadge(tier = snapshot.tier, userId = snapshot.userId)
                        }
                        Text(
                            text = buildString {
                                append("Activity & Limit Peek")
                                if (!peek?.handle.isNullOrBlank()) append(" · @${peek!!.handle}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("activity_peek_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh peek",
                            tint = primaryAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("activity_peek_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close peek",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Quiet mode notice pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = primaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Quiet Staff Peek · Read-only snapshot (user is NOT notified)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryAccent,
                            modifier = Modifier.weight(1f)
                        )
                        if (peek != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = peek.proStatusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (isLoading && peek == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Pulling recent activity, tier quotas & cooldowns...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (peek != null) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 1. 24h Activity & Report Summary Tiles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PeekStatTile(
                                value = peek.totalRecentMessages24h.toString(),
                                label = "Msgs (24h)",
                                sub = "${peek.recentRoomMessages24h} rm · ${peek.recentDmMessages24h} dm",
                                accent = SnapBlue,
                                modifier = Modifier.weight(1f)
                            )
                            PeekStatTile(
                                value = peek.totalRecentPttClips24h.toString(),
                                label = "PTT (24h)",
                                sub = "${peek.recentRoomPttClips24h} rm · ${peek.recentDmPttClips24h} dm",
                                accent = VoiceCyan,
                                modifier = Modifier.weight(1f)
                            )
                            PeekStatTile(
                                value = peek.reportsAgainstCount.toString(),
                                label = "Reports",
                                sub = if (peek.openReportsCount > 0) "${peek.openReportsCount} open" else "0 open",
                                accent = if (peek.openReportsCount > 0) LiveCoral else ModAmber,
                                modifier = Modifier.weight(1f)
                            )
                            PeekStatTile(
                                value = peek.warningCount.toString(),
                                label = "Warnings",
                                sub = "Filed ${peek.reportsFiledByUserCount}",
                                accent = if (peek.warningCount > 0) ModAmber else SafetyEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 2. Remaining Tier Minutes & Weekly Stories
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Remaining Tier Minutes & Stories",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val bonusPttMin = peek.profile?.bonusPttMinutesRemaining() ?: 0L
                                val bonusVoiceMin = peek.profile?.bonusVoiceMinutesRemaining() ?: 0L
                                val tempColorRem = peek.profile?.tempNameColorRemainingLabel().orEmpty()
                                val tempVipRem = peek.profile?.tempVipBadgeRemainingLabel().orEmpty()
                                if (
                                    peek.activeUnlimitedPasses.isNotEmpty() ||
                                    bonusPttMin > 0L ||
                                    bonusVoiceMin > 0L ||
                                    tempColorRem.isNotBlank() ||
                                    tempVipRem.isNotBlank()
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        peek.activeUnlimitedPasses.forEach { (passName, rem) ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = SafetyEmerald.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "Unlimited $passName ($rem)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SafetyEmerald,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (bonusPttMin > 0L) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = VoiceCyan.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "+${bonusPttMin}m Bonus PTT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = VoiceCyan,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (bonusVoiceMin > 0L) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = SafetyEmerald.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "+${bonusVoiceMin}m Bonus Voice",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SafetyEmerald,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (tempColorRem.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = ModAmber.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "7d Name Color ($tempColorRem)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ModAmber,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (tempVipRem.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = ModAmber.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "7d VIP Badge ($tempVipRem)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ModAmber,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                val vnDurSuffix = peek.voiceNoteMaxDurationSec?.let { sec ->
                                    if (sec >= 60) "${sec / 60}m max" else "${sec}s max"
                                } ?: "Unlimited"
                                QuotaMeterRow(
                                    icon = Icons.Rounded.Mic,
                                    label = "Voice Notes ($vnDurSuffix)",
                                    used = peek.voiceNotesMonthUsed,
                                    limit = peek.voiceNotesMonthLimit,
                                    unit = "notes",
                                    accent = VoiceCyan
                                )
                                QuotaMeterRow(
                                    icon = Icons.Rounded.GraphicEq,
                                    label = "PTT Live (Monthly)",
                                    used = peek.pttMonthUsedMin,
                                    usedSeconds = peek.pttMonthUsedSec,
                                    limit = peek.pttMonthLimitMin,
                                    unit = "min",
                                    accent = VoiceCyan
                                )
                                QuotaMeterRow(
                                    icon = Icons.Rounded.Call,
                                    label = "Voice Calls (Daily)",
                                    used = peek.voiceDayUsedMin,
                                    usedSeconds = peek.voiceDayUsedSec,
                                    limit = peek.voiceDayLimitMin,
                                    unit = "min",
                                    accent = SafetyEmerald
                                )
                                QuotaMeterRow(
                                    icon = Icons.Rounded.Call,
                                    label = "Voice Calls (Monthly)",
                                    used = peek.voiceMonthUsedMin,
                                    usedSeconds = peek.voiceMonthUsedSec,
                                    limit = peek.voiceMonthLimitMin,
                                    unit = "min",
                                    accent = SafetyEmerald
                                )
                                QuotaMeterRow(
                                    icon = Icons.Rounded.Videocam,
                                    label = "Video Calls (Daily)",
                                    used = peek.videoDayUsedMin,
                                    usedSeconds = peek.videoDayUsedSec,
                                    limit = peek.videoDayLimitMin,
                                    unit = "min",
                                    accent = SnapBlue
                                )
                                QuotaMeterRow(
                                    icon = Icons.Rounded.Videocam,
                                    label = "Video Calls (Monthly)",
                                    used = peek.videoMonthUsedMin,
                                    usedSeconds = peek.videoMonthUsedSec,
                                    limit = peek.videoMonthLimitMin,
                                    unit = "min",
                                    accent = SnapBlue
                                )
                                QuotaMeterRow(
                                    icon = Icons.Rounded.AutoStories,
                                    label = "Stories (Weekly)",
                                    used = peek.storiesUsedThisWeek,
                                    limit = peek.storiesWeeklyLimit,
                                    unit = "stories",
                                    accent = ModAmber
                                )
                                Text(
                                    text = "Photo uploads (10m window): ${peek.recentPicUploads10m}/10 used (${peek.remainingPicUploads10m} left) · Friend adds (24h): ${peek.recentAddPeopleCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 3. Active Cooldowns, Bounces & Rate-Limit Hits
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (peek.activeCooldowns.isNotEmpty()) LiveCoral.copy(alpha = 0.07f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (peek.activeCooldowns.isNotEmpty()) LiveCoral.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = if (peek.activeCooldowns.isNotEmpty()) LiveCoral else SafetyEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Active Cooldowns & Restrictions (${peek.activeCooldowns.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (peek.activeCooldowns.isNotEmpty()) LiveCoral else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (peek.activeCooldowns.isEmpty()) {
                                    Text(
                                        text = "Clean standing — no active suspensions, room bounces, feature cooldowns, or spam locks.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SafetyEmerald
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        peek.activeCooldowns.forEach { cd ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = LiveCoral.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = cd,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = LiveCoral,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (peek.recentLimitHits.isNotEmpty()) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                    Text(
                                        text = "Recent Tier Limit Hits (${peek.recentLimitHits.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ModAmber
                                    )
                                    peek.recentLimitHits.take(4).forEach { hit ->
                                        Text(
                                            text = "• ${hit.limitLabel} (${hit.usedMinutes}/${hit.limitMinutes}) · ${hit.dateKey}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Report History
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = null,
                                        tint = if (peek.openReportsCount > 0) LiveCoral else ModAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Report History (${peek.reportsAgainstCount} received · ${peek.reportsFiledByUserCount} filed)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (peek.recentReportsAgainst.isEmpty()) {
                                    Text(
                                        text = "No safety reports recorded against this user.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    peek.recentReportsAgainst.take(5).forEach { report ->
                                        PeekReportMiniRow(report = report)
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer Quick Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAdminViewer && onOpenAdminHistory != null) {
                        OutlinedButton(
                            onClick = onOpenAdminHistory,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("activity_peek_open_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Full History", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (onOpenForceDisconnect != null) {
                        OutlinedButton(
                            onClick = onOpenForceDisconnect,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("activity_peek_reset_session_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = ModAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reset Session", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PeekStatTile(
    value: String,
    label: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuotaMeterRow(
    icon: ImageVector,
    label: String,
    used: Int,
    limit: Int?,
    unit: String,
    accent: Color,
    usedSeconds: Long? = null
) {
    val remaining = limit?.let { (it - used).coerceAtLeast(0) }
    val progress = if (limit == null || limit <= 0) {
        0f
    } else if (usedSeconds != null && unit == "min") {
        (usedSeconds.toFloat() / (limit.toFloat() * 60f)).coerceIn(0f, 1f)
    } else {
        (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    }
    val usedDisplay = when {
        usedSeconds != null && unit == "min" && usedSeconds in 1L..59L -> "${usedSeconds}s"
        usedSeconds != null && unit == "min" && usedSeconds in 60L..599L && (usedSeconds % 60L) > 0L ->
            "${usedSeconds / 60L}m ${usedSeconds % 60L}s"
        else -> "$used $unit"
    }
    val barColor = when {
        limit == null -> SafetyEmerald
        progress >= 0.9f -> LiveCoral
        progress >= 0.7f -> ModAmber
        else -> accent
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = barColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (limit == null) {
                    "$usedDisplay used · Unlimited"
                } else {
                    "$remaining $unit left ($usedDisplay/$limit $unit)"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = barColor
            )
        }
        if (limit != null) {
            LinearProgressIndicator(
                progress = { progress },
                color = barColor,
                trackColor = barColor.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun PeekReportMiniRow(report: SafetyReport) {
    val status = report.statusEnum()
    val tint = when (status) {
        ReportStatus.OPEN -> LiveCoral
        ReportStatus.RESOLVED -> SafetyEmerald
        ReportStatus.DISMISSED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = report.categoryEnum().name.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${status.name} · ${formatTimestampShort(report.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (report.details.isNotBlank()) {
                Text(
                    text = report.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
