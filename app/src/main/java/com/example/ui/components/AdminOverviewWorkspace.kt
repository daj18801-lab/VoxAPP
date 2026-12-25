package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme

/**
 * Clean, executive Overview ("Home") workspace components for the Admin Console:
 * - Priority Action Queue card (only shown when items need attention)
 * - Structured 2-column Workspace Quick-Jump grid so every major tool is 1 tap away
 * - Consistent section labels for crisp visual rhythm
 */
@Composable
fun AdminSectionHeaderLabel(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOverviewActionQueueCard(
    totalPending: Int,
    shortcuts: List<AdminAttentionShortcutItem>,
    modifier: Modifier = Modifier
) {
    if (totalPending <= 0 || shortcuts.isEmpty()) return
    val vox = VoxTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vox.dangerBadge.container.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, vox.dangerBadge.border),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("admin_overview_action_queue_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LiveCoral)
                    )
                    Text(
                        text = "Needs Attention ($totalPending)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = vox.dangerBadge.content
                    )
                }
                Text(
                    text = "Tap to review",
                    style = MaterialTheme.typography.labelSmall,
                    color = vox.dangerBadge.content.copy(alpha = 0.85f)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                shortcuts.forEach { shortcut ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = shortcut.onClick)
                            .testTag("overview_${shortcut.testTag}")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, shortcut.severityTint.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = shortcut.severityTint
                                ) {
                                    Text(
                                        text = "${shortcut.count}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminOverviewQuickNavGrid(
    totalUsersCount: Int,
    onlineUsersCount: Int,
    staffCount: Int,
    reportsBadge: Int,
    commsBadge: Int,
    onOpenUsers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenComms: () -> Unit,
    onOpenBilling: () -> Unit,
    onOpenStaff: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("admin_overview_quick_nav_grid"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminQuickNavTile(
                title = "Users Directory",
                subtitle = "$totalUsersCount total · $onlineUsersCount online",
                icon = Icons.Rounded.ManageAccounts,
                accent = PresenceOnlineGreen,
                badgeCount = 0,
                testTag = "admin_quick_nav_users",
                onClick = onOpenUsers,
                modifier = Modifier.weight(1f)
            )
            AdminQuickNavTile(
                title = "Moderation",
                subtitle = if (reportsBadge > 0) "$reportsBadge pending review" else "Reports & safety clear",
                icon = Icons.Rounded.Flag,
                accent = if (reportsBadge > 0) LiveCoral else SafetyEmerald,
                badgeCount = reportsBadge,
                testTag = "admin_quick_nav_reports",
                onClick = onOpenReports,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminQuickNavTile(
                title = "Alerts & Support",
                subtitle = if (commsBadge > 0) "$commsBadge unread / open" else "Broadcasts & tickets",
                icon = Icons.Rounded.NotificationsActive,
                accent = if (commsBadge > 0) ModAmber else MaterialTheme.colorScheme.primary,
                badgeCount = commsBadge,
                testTag = "admin_quick_nav_comms",
                onClick = onOpenComms,
                modifier = Modifier.weight(1f)
            )
            AdminQuickNavTile(
                title = "Billing & Perks",
                subtitle = "Revenue, refunds & packs",
                icon = Icons.Rounded.Verified,
                accent = SafetyEmerald,
                badgeCount = 0,
                testTag = "admin_quick_nav_billing",
                onClick = onOpenBilling,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminQuickNavTile(
                title = "Staff Team",
                subtitle = "$staffCount admins & support",
                icon = Icons.Rounded.SupportAgent,
                accent = MaterialTheme.colorScheme.primary,
                badgeCount = 0,
                testTag = "admin_quick_nav_staff",
                onClick = onOpenStaff,
                modifier = Modifier.weight(1f)
            )
            AdminQuickNavTile(
                title = "App Settings",
                subtitle = "Rooms, banners & cleanup",
                icon = Icons.Rounded.Tune,
                accent = MaterialTheme.colorScheme.primary,
                badgeCount = 0,
                testTag = "admin_quick_nav_settings",
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AdminQuickNavTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = vox.cardSurface,
        border = BorderStroke(1.dp, if (badgeCount > 0) accent.copy(alpha = 0.42f) else vox.cardBorder),
        modifier = modifier
            .heightIn(min = 74.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = accent.copy(alpha = 0.13f),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (badgeCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else "$badgeCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
