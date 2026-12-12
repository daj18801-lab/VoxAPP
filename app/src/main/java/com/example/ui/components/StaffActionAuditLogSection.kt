package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.AppPerkType
import com.example.data.PerkGrant
import com.example.data.StaffActionLog
import com.example.data.StaffAuditCategory
import com.example.data.StaffTier
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AuditFilter(val label: String) {
    ALL("All"),
    MUTE("Mutes"),
    BAN("Bans"),
    ROOM_EDIT("Room Edits"),
    PERK_TIER("Perks & Tiers"),
    BROADCAST("Notices")
}

/**
 * Immutable Staff Action & Perk Accountability Log shared by Admins and Support Staff.
 * Displays who issued every mute, ban, room edit, perk/tier grant, session reset, or global notice
 * along with duration, reason, target/room, and exact timestamp.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffActionAuditLogSection(
    actionLogs: List<StaffActionLog>,
    perkGrants: List<PerkGrant>,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(AuditFilter.ALL) }

    // Merge live staffActionLogs with any historical perkGrants that predate staffActionLogs
    val mergedLogs = remember(actionLogs, perkGrants) {
        val result = ArrayList<StaffActionLog>(actionLogs.size + perkGrants.size)
        result.addAll(actionLogs)
        val existingPerkKeys = actionLogs
            .filter { it.categoryEnum() == StaffAuditCategory.PERK_TIER }
            .map { "${it.actorId}|${it.targetUserId}|${it.effectiveTimestampMillis() / 10_000L}" }
            .toHashSet()
        perkGrants.forEach { grant ->
            val ts = grant.effectiveTimestampMillis()
            val dedupeKey = "${grant.grantedById}|${grant.targetUserId}|${ts / 10_000L}"
            if (dedupeKey !in existingPerkKeys) {
                val pType = grant.perkTypeEnum()
                val duration = when (pType) {
                    AppPerkType.VOX_PRO_30D, AppPerkType.VIP_PRO_30D -> "30 Days"
                    AppPerkType.VOX_PRO_LIFETIME -> "Lifetime"
                    AppPerkType.SPOTLIGHT_FRAME_24H, AppPerkType.PROFILE_VIEWERS_24H,
                    AppPerkType.PROFILE_BOOST_24H, AppPerkType.POST_BOOST_24H,
                    AppPerkType.REEL_BOOST_24H, AppPerkType.DM_BANNER_24H -> "24h"
                    AppPerkType.BONUS_POINTS -> "+${grant.effectivePointsAmount()} pts"
                    else -> grant.perkDetail.take(40)
                }
                result += StaffActionLog(
                    id = "legacy_perk_${grant.id}",
                    category = StaffAuditCategory.PERK_TIER.name,
                    actionType = "PERK_GRANT",
                    actionLabel = "Granted ${grant.perkLabel.ifBlank { pType.label }}",
                    actorId = grant.grantedById,
                    actorName = grant.grantedByName.ifBlank { "Staff" },
                    actorTier = grant.grantedByTier,
                    targetUserId = grant.targetUserId,
                    targetName = grant.targetName.ifBlank { "User" },
                    durationLabel = duration,
                    reason = grant.reason.ifBlank { grant.perkDetail },
                    createdAtMillis = ts,
                    createdAt = grant.createdAt
                )
            }
        }
        result.sortedByDescending { it.effectiveTimestampMillis() }
    }

    val muteCount = remember(mergedLogs) { mergedLogs.count { it.categoryEnum() == StaffAuditCategory.MUTE } }
    val banCount = remember(mergedLogs) { mergedLogs.count { it.categoryEnum() == StaffAuditCategory.BAN } }
    val roomEditCount = remember(mergedLogs) { mergedLogs.count { it.categoryEnum() == StaffAuditCategory.ROOM_EDIT } }
    val perkCount = remember(mergedLogs) { mergedLogs.count { it.categoryEnum() == StaffAuditCategory.PERK_TIER } }

    val filteredLogs = remember(mergedLogs, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        mergedLogs.filter { log ->
            val catOk = when (selectedFilter) {
                AuditFilter.ALL -> true
                AuditFilter.MUTE -> log.categoryEnum() == StaffAuditCategory.MUTE
                AuditFilter.BAN -> log.categoryEnum() == StaffAuditCategory.BAN
                AuditFilter.ROOM_EDIT -> log.categoryEnum() == StaffAuditCategory.ROOM_EDIT
                AuditFilter.PERK_TIER -> log.categoryEnum() == StaffAuditCategory.PERK_TIER
                AuditFilter.BROADCAST -> log.categoryEnum() == StaffAuditCategory.BROADCAST || log.categoryEnum() == StaffAuditCategory.SESSION
            }
            if (!catOk) return@filter false
            if (q.isEmpty()) return@filter true
            log.actorName.lowercase().contains(q) ||
                log.targetName.lowercase().contains(q) ||
                log.actionLabel.lowercase().contains(q) ||
                log.roomTitle.lowercase().contains(q) ||
                log.reason.lowercase().contains(q) ||
                log.durationLabel.lowercase().contains(q)
        }
    }

    val vox = VoxTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = vox.cardSurface,
        border = BorderStroke(1.dp, vox.cardBorder),
        shadowElevation = if (vox.isDark) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("staff_action_audit_log_section")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "Staff Action and Perk Log",
                    tint = VoiceCyan,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Staff Action & Perk Log",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Immutable accountability trail of mutes, bans, room edits, perks & notices",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = VoiceCyan.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${mergedLogs.size} total",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = VoiceCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 4-tile summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AuditSummaryChip("Mutes", muteCount, ModAmber, Modifier.weight(1f))
                AuditSummaryChip("Bans", banCount, LiveCoral, Modifier.weight(1f))
                AuditSummaryChip("Rooms", roomEditCount, SnapBlue, Modifier.weight(1f))
                AuditSummaryChip("Perks", perkCount, SafetyEmerald, Modifier.weight(1f))
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter by staff, user, room, or reason...", maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search audit log",
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_audit_log_search_input")
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AuditFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        shape = RoundedCornerShape(999.dp),
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = vox.activePillStart,
                            selectedLabelColor = vox.activePillContent,
                            containerColor = vox.subtleCardSurface
                        ),
                        modifier = Modifier.testTag("staff_audit_filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (filteredLogs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "No staff action log entries match \"$searchQuery\"."
                        } else {
                            "No logged actions in this category yet. New mutes, bans, room edits, perk grants, and notices appear here automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 440.dp)
                        .testTag("staff_audit_log_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredLogs, key = { it.id.ifBlank { "${it.actorId}_${it.effectiveTimestampMillis()}_${it.actionType}" } }) { log ->
                        StaffActionLogCard(log = log)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditSummaryChip(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffActionLogCard(log: StaffActionLog) {
    val category = log.categoryEnum()
    val accent: Color
    val icon: ImageVector
    when (category) {
        StaffAuditCategory.MUTE -> {
            accent = ModAmber
            icon = Icons.Rounded.MicOff
        }
        StaffAuditCategory.BAN -> {
            accent = LiveCoral
            icon = Icons.Rounded.Block
        }
        StaffAuditCategory.ROOM_EDIT -> {
            accent = SnapBlue
            icon = Icons.Rounded.Edit
        }
        StaffAuditCategory.PERK_TIER -> {
            accent = SafetyEmerald
            icon = Icons.Rounded.CardGiftcard
        }
        StaffAuditCategory.BROADCAST -> {
            accent = VoiceCyan
            icon = Icons.Rounded.Campaign
        }
        StaffAuditCategory.SESSION -> {
            accent = ModAmber
            icon = Icons.Rounded.PowerSettingsNew
        }
        StaffAuditCategory.OTHER -> {
            accent = MaterialTheme.colorScheme.primary
            icon = Icons.Rounded.Gavel
        }
    }

    val actorTier = log.actorTierEnum()
    val exactTimestamp = remember(log.createdAtMillis, log.createdAt) {
        val ms = log.effectiveTimestampMillis()
        if (ms <= 0L) "Just now"
        else SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(ms))
    }

    val vox = VoxTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vox.subtleCardSurface,
        border = BorderStroke(1.dp, vox.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_audit_card_${log.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = category.label,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
                if (log.durationLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = log.durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = exactTimestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Text(
                text = log.actionLabel.ifBlank { log.actionType },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "By:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = log.actorName.ifBlank { "Staff" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = usernameColor(actorTier, userId = log.actorId)
                    )
                    if (actorTier.isStaff()) {
                        StaffTierBadge(tier = actorTier)
                    }
                }
                if (log.targetName.isNotBlank()) {
                    Text(
                        text = "• Target: ${log.targetName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (log.roomTitle.isNotBlank()) {
                    Text(
                        text = "• Room: ${log.roomTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (log.reason.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reason: ${log.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}
