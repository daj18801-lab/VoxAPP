package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.GcScheduleCadence
import com.example.media.OrphanedMediaGarbageCollector
import com.example.media.OrphanedMediaGcSnapshot
import com.example.media.OrphanedMediaScope
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStorageGcCard(
    snapshot: OrphanedMediaGcSnapshot,
    isRunning: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onUpdateSchedule: (enabled: Boolean, cadence: GcScheduleCadence, scope: OrphanedMediaScope) -> Unit,
    onRunDryScan: () -> Unit,
    onRunLiveCleanup: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "admin_storage_gc"
) {
    val vox = VoxTheme.colors
    var showConfirmCleanupDialog by remember { mutableStateOf(false) }

    val statusBadgeText = when {
        isRunning -> stringResource(R.string.admin_storage_gc_badge_running)
        snapshot.scheduleEnabled -> stringResource(
            R.string.admin_storage_gc_badge_scheduled,
            snapshot.cadence.shortLabel
        )
        else -> stringResource(R.string.admin_storage_gc_badge_paused)
    }

    val primaryBlue = MaterialTheme.colorScheme.primary
    val statusBadgeBg = when {
        isRunning -> primaryBlue.copy(alpha = 0.14f)
        snapshot.scheduleEnabled -> SafetyEmerald.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val statusBadgeFg = when {
        isRunning -> primaryBlue
        snapshot.scheduleEnabled -> SafetyEmerald
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val dividerAccent = when {
        expanded -> primaryBlue.copy(alpha = 0.65f)
        snapshot.lastOrphansFoundCount > 0 && snapshot.lastRunDryRun -> ModAmber.copy(alpha = 0.55f)
        snapshot.scheduleEnabled -> SafetyEmerald.copy(alpha = 0.40f)
        else -> vox.cardBorder
    }

    val formattedLastTime = remember(snapshot.lastRunAtMillis) {
        if (snapshot.lastRunAtMillis <= 0L) ""
        else SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(snapshot.lastRunAtMillis))
    }

    VoxChatBlockRow(
        dividerColor = dividerAccent,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row (48dp+ touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleExpanded)
                    .padding(vertical = 2.dp)
                    .testTag("${testTagPrefix}_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = primaryBlue.copy(alpha = 0.12f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = stringResource(R.string.admin_storage_gc_title),
                                tint = primaryBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.admin_storage_gc_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.15).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusBadgeBg
                        ) {
                            Text(
                                text = statusBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = statusBadgeFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (snapshot.lastStatusSummary.isNotBlank()) {
                            snapshot.lastStatusSummary
                        } else {
                            stringResource(R.string.admin_storage_gc_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse Storage GC" else "Expand Storage GC",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 4-Stat Last Run Breakdown Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StorageGcStatPill(
                            icon = Icons.Rounded.AutoStories,
                            label = stringResource(R.string.admin_storage_gc_stat_stories),
                            value = snapshot.lastStoryPhotosCount.toString(),
                            accent = primaryBlue,
                            modifier = Modifier.weight(1f)
                        )
                        StorageGcStatPill(
                            icon = Icons.Rounded.GraphicEq,
                            label = stringResource(R.string.admin_storage_gc_stat_voice),
                            value = snapshot.lastVoiceClipsCount.toString(),
                            accent = primaryBlue,
                            modifier = Modifier.weight(1f)
                        )
                        StorageGcStatPill(
                            icon = Icons.Rounded.Face,
                            label = stringResource(R.string.admin_storage_gc_stat_avatars),
                            value = snapshot.lastProfileAvatarsCount.toString(),
                            accent = ModAmber,
                            modifier = Modifier.weight(1f)
                        )
                        StorageGcStatPill(
                            icon = Icons.Rounded.DeleteSweep,
                            label = stringResource(R.string.admin_storage_gc_stat_freed),
                            value = OrphanedMediaGarbageCollector.formatBytesCompact(snapshot.lastBytesReclaimed),
                            accent = SafetyEmerald,
                            modifier = Modifier.weight(1.15f)
                        )
                    }

                    // Scheduled Auto-Cleanup Control Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = vox.subtleCardSurface,
                        border = BorderStroke(1.dp, vox.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = stringResource(R.string.admin_storage_gc_schedule_label),
                                    tint = if (snapshot.scheduleEnabled) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.admin_storage_gc_schedule_label),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.admin_storage_gc_schedule_hint),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = snapshot.scheduleEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSchedule(enabled, snapshot.cadence, snapshot.scope)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("${testTagPrefix}_schedule_switch")
                                )
                            }

                            // Cadence Selector Row
                            if (snapshot.scheduleEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.admin_storage_gc_cadence_title),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        GcScheduleCadence.entries.forEach { cadenceOption ->
                                            val selected = snapshot.cadence == cadenceOption
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    onUpdateSchedule(true, cadenceOption, snapshot.scope)
                                                },
                                                label = {
                                                    Text(
                                                        text = cadenceOption.fullLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                },
                                                leadingIcon = if (selected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                } else null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = SafetyEmerald.copy(alpha = 0.18f),
                                                    selectedLabelColor = SafetyEmerald,
                                                    selectedLeadingIconColor = SafetyEmerald
                                                ),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("${testTagPrefix}_cadence_${cadenceOption.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = vox.cardBorder.copy(alpha = 0.65f))

                            // Media Scope Target Chips
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.admin_storage_gc_scope_title),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilterChip(
                                        selected = snapshot.scope.includeStoryPhotos,
                                        onClick = {
                                            onUpdateSchedule(
                                                snapshot.scheduleEnabled,
                                                snapshot.cadence,
                                                snapshot.scope.copy(includeStoryPhotos = !snapshot.scope.includeStoryPhotos)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.admin_storage_gc_scope_stories),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoStories,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("${testTagPrefix}_scope_stories")
                                    )
                                    FilterChip(
                                        selected = snapshot.scope.includeVoiceClips,
                                        onClick = {
                                            onUpdateSchedule(
                                                snapshot.scheduleEnabled,
                                                snapshot.cadence,
                                                snapshot.scope.copy(includeVoiceClips = !snapshot.scope.includeVoiceClips)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.admin_storage_gc_scope_voice),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("${testTagPrefix}_scope_voice")
                                    )
                                    FilterChip(
                                        selected = snapshot.scope.includeProfileAvatars,
                                        onClick = {
                                            onUpdateSchedule(
                                                snapshot.scheduleEnabled,
                                                snapshot.cadence,
                                                snapshot.scope.copy(includeProfileAvatars = !snapshot.scope.includeProfileAvatars)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(R.string.admin_storage_gc_scope_avatars),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Face,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("${testTagPrefix}_scope_avatars")
                                    )
                                }
                            }
                        }
                    }

                    // Primary Actions: Dry-Run Scan + Live Cleanup
                    val canRun = !isRunning && snapshot.scope.hasAnySelected()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRunDryScan,
                            enabled = canRun,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("${testTagPrefix}_dry_run_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ManageSearch,
                                contentDescription = stringResource(R.string.admin_storage_gc_btn_dry_run),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRunning) {
                                    stringResource(R.string.admin_storage_gc_btn_working)
                                } else {
                                    stringResource(R.string.admin_storage_gc_btn_dry_run)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = { showConfirmCleanupDialog = true },
                            enabled = canRun,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyEmerald,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("${testTagPrefix}_clean_now_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.admin_storage_gc_btn_clean_now),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRunning) {
                                    stringResource(R.string.admin_storage_gc_btn_working)
                                } else {
                                    stringResource(R.string.admin_storage_gc_btn_clean_now)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Diagnostic / Bucket Note & Sample Orphans
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = SafetyEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.admin_storage_gc_grace_note),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (snapshot.lastStorageBucketNote.isNotBlank()) {
                                Text(
                                    text = snapshot.lastStorageBucketNote,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (snapshot.lastRunAtMillis <= 0L) {
                                Text(
                                    text = stringResource(R.string.admin_storage_gc_never_run),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (snapshot.lifetimeRemovedCount > 0L) {
                                Text(
                                    text = stringResource(
                                        R.string.admin_storage_gc_lifetime_label,
                                        snapshot.lifetimeRemovedCount.toInt(),
                                        OrphanedMediaGarbageCollector.formatBytesCompact(snapshot.lifetimeBytesReclaimed)
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = SafetyEmerald
                                )
                            }

                            if (snapshot.lastSampleOrphans.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.padding(top = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    snapshot.lastSampleOrphans.take(4).forEach { sample ->
                                        Text(
                                            text = "• $sample",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recent Runs History
                    if (snapshot.recentRuns.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.admin_storage_gc_recent_runs_title),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (formattedLastTime.isNotBlank()) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = formattedLastTime,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            snapshot.recentRuns.take(4).forEach { run ->
                                val runDate = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                                    .format(Date(run.executedAtMillis))
                                val tagColor = when {
                                    run.dryRun -> SnapBlue
                                    run.removedCount > 0 -> SafetyEmerald
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(vox.subtleCardSurface)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = tagColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = run.source,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = tagColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = if (run.dryRun) {
                                            "${run.orphanedFoundCount} found · ${OrphanedMediaGarbageCollector.formatBytesCompact(run.bytesReclaimed)}"
                                        } else {
                                            "${run.removedCount} removed · ${OrphanedMediaGarbageCollector.formatBytesCompact(run.bytesReclaimed)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = runDate,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmCleanupDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmCleanupDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = LiveCoral
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.admin_storage_gc_confirm_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.admin_storage_gc_confirm_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmCleanupDialog = false
                        onRunLiveCleanup()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.admin_storage_gc_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmCleanupDialog = false },
                    modifier = Modifier.testTag("${testTagPrefix}_cancel_delete_button")
                ) {
                    Text(stringResource(R.string.admin_storage_gc_cancel))
                }
            }
        )
    }
}

@Composable
private fun StorageGcStatPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = vox.subtleCardSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
