package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ChatRoom
import com.example.data.RoomVisibility
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

/**
 * Snapshot of the 4 real-time operational health counters shown at the very top
 * of the Admin Console so administrators can read overall app health in 2 seconds.
 */
data class AdminPulseHealthMetrics(
    val activeLiveRoomsCount: Int = 0,
    val openReportsCount: Int = 0,
    val newSignups24hCount: Int = 0,
    val failedOrPendingMinutePackReceiptsCount: Int = 0
) {
    val needsAttention: Boolean
        get() = openReportsCount > 0 || failedOrPendingMinutePackReceiptsCount > 0
}

/**
 * Compact 4-stat Live "Pulse" Health Strip anchored at the top of the Admin Console.
 * Displays Active Live Rooms, Open Reports, 24h New Signups, and Failed/Pending Minute-Pack Receipts.
 */
@Composable
fun AdminLivePulseHealthStrip(
    metrics: AdminPulseHealthMetrics,
    onTapLiveRooms: () -> Unit,
    onTapOpenReports: () -> Unit,
    onTapNewSignups24h: () -> Unit,
    onTapMinutePackReceipts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val pulseTransition = rememberInfiniteTransition(label = "admin_pulse_live_dot")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "admin_pulse_dot_alpha"
    )

    val statusDotColor = if (metrics.needsAttention) LiveCoral else SafetyEmerald
    val statusBadgeColors = if (metrics.needsAttention) vox.dangerBadge else vox.onlineBadge

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vox.subtleCardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (metrics.needsAttention) LiveCoral.copy(alpha = 0.32f) else vox.cardBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_live_pulse_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Micro Pulse Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier.size(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .alpha(pulseAlpha * 0.32f)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(0.65f + pulseAlpha * 0.35f)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                    }
                    Text(
                        text = stringResource(R.string.admin_pulse_title).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBadgeColors.container,
                    border = BorderStroke(0.75.dp, statusBadgeColors.border)
                ) {
                    Text(
                        text = stringResource(
                            if (metrics.needsAttention) {
                                R.string.admin_pulse_status_attention
                            } else {
                                R.string.admin_pulse_status_healthy
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = statusBadgeColors.content,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // 4-Stat Compact Interactive Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdminPulseStatTile(
                    icon = Icons.Rounded.GraphicEq,
                    value = metrics.activeLiveRoomsCount.toString(),
                    label = stringResource(R.string.admin_pulse_live_rooms),
                    accentColor = if (metrics.activeLiveRoomsCount > 0) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    highlighted = metrics.activeLiveRoomsCount > 0,
                    a11yDescription = stringResource(
                        R.string.admin_pulse_live_rooms_a11y,
                        metrics.activeLiveRoomsCount
                    ),
                    testTag = "admin_pulse_live_rooms",
                    onClick = onTapLiveRooms,
                    modifier = Modifier.weight(1f)
                )

                AdminPulseStatTile(
                    icon = Icons.Rounded.Flag,
                    value = metrics.openReportsCount.toString(),
                    label = stringResource(R.string.admin_pulse_open_reports),
                    accentColor = if (metrics.openReportsCount > 0) LiveCoral else SafetyEmerald,
                    highlighted = metrics.openReportsCount > 0,
                    a11yDescription = stringResource(
                        R.string.admin_pulse_open_reports_a11y,
                        metrics.openReportsCount
                    ),
                    testTag = "admin_pulse_open_reports",
                    onClick = onTapOpenReports,
                    modifier = Modifier.weight(1f)
                )

                AdminPulseStatTile(
                    icon = Icons.Rounded.PersonAdd,
                    value = if (metrics.newSignups24hCount > 0) "+${metrics.newSignups24hCount}" else "0",
                    label = stringResource(R.string.admin_pulse_new_signups),
                    accentColor = if (metrics.newSignups24hCount > 0) VoiceCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    highlighted = metrics.newSignups24hCount > 0,
                    a11yDescription = stringResource(
                        R.string.admin_pulse_new_signups_a11y,
                        metrics.newSignups24hCount
                    ),
                    testTag = "admin_pulse_new_signups",
                    onClick = onTapNewSignups24h,
                    modifier = Modifier.weight(1f)
                )

                AdminPulseStatTile(
                    icon = Icons.Rounded.ReceiptLong,
                    value = metrics.failedOrPendingMinutePackReceiptsCount.toString(),
                    label = stringResource(R.string.admin_pulse_pack_receipts),
                    accentColor = if (metrics.failedOrPendingMinutePackReceiptsCount > 0) ModAmber else SafetyEmerald,
                    highlighted = metrics.failedOrPendingMinutePackReceiptsCount > 0,
                    a11yDescription = stringResource(
                        R.string.admin_pulse_pack_receipts_a11y,
                        metrics.failedOrPendingMinutePackReceiptsCount
                    ),
                    testTag = "admin_pulse_pack_receipts",
                    onClick = onTapMinutePackReceipts,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AdminPulseStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    accentColor: Color,
    highlighted: Boolean,
    a11yDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    val containerColor = if (highlighted) {
        accentColor.copy(alpha = 0.11f)
    } else {
        vox.cardSurface
    }
    val borderColor = if (highlighted) {
        accentColor.copy(alpha = 0.36f)
    } else {
        vox.cardBorder
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 56.dp)
            .semantics { contentDescription = a11yDescription }
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = if (highlighted) accentColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Quick-peek modal opened when tapping "Live Rooms" in the Admin Live Pulse Health Strip.
 * Lets the admin inspect every currently active live room and jump directly into any room
 * or open Official VOX Chat room controls.
 */
@Composable
fun AdminLiveRoomsPulseDialog(
    activeLiveRooms: List<ChatRoom>,
    onOpenRoom: (String) -> Unit,
    onOpenRoomSettings: () -> Unit,
    isClearingStuckUsers: Boolean = false,
    onClearStuckUsers: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val vox = VoxTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, vox.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_live_rooms_pulse_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(SafetyEmerald.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = SafetyEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "${stringResource(R.string.admin_pulse_live_rooms_dialog_title)} (${activeLiveRooms.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.admin_pulse_live_rooms_dialog_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_live_rooms_pulse_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.admin_pulse_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = vox.cardBorder)

                if (activeLiveRooms.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vox.subtleCardSurface,
                        border = BorderStroke(1.dp, vox.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.admin_pulse_live_rooms_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activeLiveRooms, key = { it.id }) { room ->
                            val isOfficial = room.isOfficialVoxChatRoom()
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onOpenRoom(room.id)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isOfficial) SafetyEmerald.copy(alpha = 0.09f) else vox.subtleCardSurface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isOfficial) SafetyEmerald.copy(alpha = 0.35f) else vox.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .testTag("admin_pulse_live_room_${room.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isOfficial) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = "Official room",
                                                    tint = SafetyEmerald,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = room.displayTitle(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Host: ${room.hostName.ifBlank { "VOX" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (room.pinLocked) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = "PIN locked",
                                                    tint = ModAmber,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                            if (room.hiddenFromLobby || room.visibilityEnum() != RoomVisibility.PUBLIC) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VisibilityOff,
                                                    contentDescription = "Hidden or private",
                                                    tint = VoiceCyan,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = SafetyEmerald.copy(alpha = 0.14f),
                                        border = BorderStroke(0.75.dp, SafetyEmerald.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Groups,
                                                contentDescription = "Participants",
                                                tint = SafetyEmerald,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = room.participantCount.coerceAtLeast(0L).toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = SafetyEmerald
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (onClearStuckUsers != null && activeLiveRooms.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearStuckUsers,
                        enabled = !isClearingStuckUsers,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_live_rooms_pulse_clear_stuck_btn")
                    ) {
                        Text(
                            text = stringResource(
                                if (isClearingStuckUsers) R.string.room_clear_stuck_working
                                else R.string.room_clear_stuck_button_full
                            ),
                            color = ModAmber,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenRoomSettings()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("admin_live_rooms_pulse_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.admin_pulse_room_settings),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_live_rooms_pulse_done_btn")
                    ) {
                        Text(text = stringResource(R.string.admin_pulse_close))
                    }
                }
            }
        }
    }
}
