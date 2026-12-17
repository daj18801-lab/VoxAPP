package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AdminNotification
import com.example.data.AdminNotificationType
import com.example.data.AppPerkType
import com.example.data.CreatorSubscription
import com.example.data.DirectoryEntry
import com.example.data.MinutePackType
import com.example.data.PerkGrant
import com.example.data.PointTransaction
import com.example.data.PttChirpStyle
import com.example.data.PttThemeStyle
import com.example.data.RefundReport
import com.example.data.RefundType
import com.example.data.SpotlightFrameColor
import com.example.data.StaffTier
import com.example.data.formatUsdCents
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan

@Composable
fun AdminNotificationsCard(
    notifications: List<AdminNotification>,
    onMarkRead: (String) -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    onOpenDmThread: ((threadId: String, invisible: Boolean) -> Unit)? = null,
    onResolveDmHelp: ((threadId: String, notifId: String) -> Unit)? = null
) {
    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    var expanded by remember(collapsible, initiallyExpanded) { mutableStateOf(!collapsible || initiallyExpanded) }
    val vox = com.example.ui.theme.VoxTheme.colors
    VoxChatBlockRow(
        backgroundColor = if (unreadCount > 0) {
            LiveCoral.copy(alpha = 0.08f).compositeOver(vox.cardSurface)
        } else {
            vox.cardSurface
        },
        dividerColor = if (unreadCount > 0) LiveCoral.copy(alpha = 0.4f) else vox.cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_notifications_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) {
                            Modifier
                                .clickable { expanded = !expanded }
                                .testTag("admin_notifications_card_toggle")
                        } else {
                            Modifier
                        }
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = "Admin Alerts",
                    tint = if (unreadCount > 0) LiveCoral else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Staff & Admin Safety Alerts",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (collapsible && !expanded) {
                        Text(
                            text = if (notifications.isEmpty()) "No alerts yet · Tap to expand" else "Tap to view ${notifications.size} alerts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (notifications.size > 2) {
                        Text(
                            text = "Scroll to view all ${notifications.size} alerts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (unreadCount > 0) {
                    Surface(
                        color = LiveCoral,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "$unreadCount unread",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else if (notifications.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${notifications.size} total",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse safety alerts" else "Expand safety alerts",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = !collapsible || expanded) {
            if (notifications.isEmpty()) {
                Text(
                    text = "Youth safety DM alerts, bounce-evasion 5-day bans, refund reports, and AutoMod alerts will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 110.dp, max = 340.dp)
                        .testTag("admin_notifications_scrollable_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { "admin_notif_${it.id}" }) { notif ->
                        val notifType = notif.typeEnum()
                        val isOwnerAlert = notifType == AdminNotificationType.OWNER_PROTECTION_ALERT
                        val isUrgentAlert = isOwnerAlert ||
                            notifType == AdminNotificationType.SUPPORT_PERK_THRESHOLD_30_IN_5D ||
                            notifType == AdminNotificationType.SUPPORT_PRO_PACKAGES_5_IN_5D ||
                            notifType == AdminNotificationType.SUPPORT_POINTS_50_IN_5D ||
                            notifType == AdminNotificationType.AUTOMOD_ROOM_FLOOD_SUSPENSION ||
                            notifType == AdminNotificationType.DELETED_ACCOUNT_WITH_REPORTS ||
                            notifType == AdminNotificationType.RETURNING_REPORTED_DEVICE ||
                            notifType == AdminNotificationType.ADULT_TO_MINOR_DM ||
                            notifType == AdminNotificationType.BOUNCE_EVASION_DEVICE_SUSPENSION ||
                            notifType == AdminNotificationType.STAFF_ADMIN_ESCALATION ||
                            notifType == AdminNotificationType.STAFF_BAN_REQUEST ||
                            notifType == AdminNotificationType.STAFF_DELETED_SUPPORT_TICKET ||
                            notifType == AdminNotificationType.DM_HELP_REQUEST ||
                            notifType == AdminNotificationType.MEMBERSHIP_FREQUENT_CANCEL ||
                            notifType == AdminNotificationType.PLAY_REFUND_CHARGEBACK_CLAWBACK
                        val accent = if (isUrgentAlert) LiveCoral else ModAmber
                        val isDmHelpNotif = notif.referenceId.isNotBlank() &&
                            (notifType == AdminNotificationType.DM_HELP_REQUEST ||
                                (notifType == AdminNotificationType.STAFF_ADMIN_ESCALATION &&
                                    notif.title.contains("DM", ignoreCase = true)))
                        val isResolvedDmNotif = isDmHelpNotif && notif.resolved
                        val canJoinDmFromNotif = onOpenDmThread != null && isDmHelpNotif && !notif.resolved
                        val effectiveAccent = if (isResolvedDmNotif) SafetyEmerald else accent
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isResolvedDmNotif -> SafetyEmerald.copy(alpha = 0.06f)
                                !notif.read -> effectiveAccent.copy(alpha = 0.10f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isResolvedDmNotif -> SafetyEmerald.copy(alpha = 0.4f)
                                    !notif.read -> effectiveAccent.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isResolvedDmNotif -> Icons.Rounded.CheckCircle
                                            isOwnerAlert -> Icons.Rounded.Shield
                                            isUrgentAlert -> Icons.Rounded.WarningAmber
                                            else -> Icons.Rounded.CurrencyExchange
                                        },
                                        contentDescription = notif.typeEnum().label,
                                        tint = effectiveAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isResolvedDmNotif) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = SafetyEmerald.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "RESOLVED",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = SafetyEmerald,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatTimestampShort(notif.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = notif.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isResolvedDmNotif) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_notif_resolved_locked_${notif.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Resolved and locked",
                                            tint = SafetyEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = buildString {
                                                append("Resolved")
                                                if (notif.resolvedByName.isNotBlank()) {
                                                    append(" by ${notif.resolvedByName}")
                                                }
                                                append(" · DM access closed")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = SafetyEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else if (canJoinDmFromNotif) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val targetThreadId = notif.referenceId.trim()
                                        Button(
                                            onClick = {
                                                if (!notif.read) onMarkRead(notif.id)
                                                if (targetThreadId.isNotBlank()) {
                                                    onOpenDmThread?.invoke(targetThreadId, false)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SafetyEmerald,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 38.dp)
                                                .testTag("admin_notif_join_dm_${notif.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Join Visible",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (!notif.read) onMarkRead(notif.id)
                                                if (targetThreadId.isNotBlank()) {
                                                    onOpenDmThread?.invoke(targetThreadId, true)
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 38.dp)
                                                .testTag("admin_notif_join_dm_invisible_${notif.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "Join Invisible",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (onResolveDmHelp != null) {
                                            OutlinedButton(
                                                onClick = { onResolveDmHelp(notif.referenceId, notif.id) },
                                                border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.65f)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier
                                                    .height(32.dp)
                                                    .testTag("admin_notif_resolve_dm_${notif.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Mark Resolved",
                                                    tint = SafetyEmerald,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "Mark Resolved",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SafetyEmerald,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        if (!notif.read) {
                                            TextButton(
                                                onClick = { onMarkRead(notif.id) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier
                                                    .height(32.dp)
                                                    .testTag("mark_admin_notif_read_${notif.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MarkEmailRead,
                                                    contentDescription = "Mark Read",
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Mark Read", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                } else if (!notif.read) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = { onMarkRead(notif.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .height(32.dp)
                                                .testTag("mark_admin_notif_read_${notif.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MarkEmailRead,
                                                contentDescription = "Mark Read",
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Mark Read", fontSize = 11.sp, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
fun RefundsManagementSection(
    isAdmin: Boolean,
    isSupport: Boolean,
    refundReports: List<RefundReport>,
    onOpenIssueRefund: () -> Unit,
    onAcknowledgeReport: (String) -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    expanded: Boolean = true,
    onToggleExpanded: () -> Unit = {}
) {
    val pendingAdminAckCount = remember(refundReports) {
        refundReports.count { it.reportedToAdmins && !it.acknowledgedByAdmin }
    }
    val contentVisible = !collapsible || expanded
    var logExpanded by remember(collapsible, pendingAdminAckCount > 0) {
        mutableStateOf(!collapsible || pendingAdminAckCount > 0)
    }

    VoxChatBlockRow(
        dividerColor = if (pendingAdminAckCount > 0) ModAmber.copy(alpha = 0.6f) else com.example.ui.theme.VoxTheme.colors.cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .testTag("refunds_management_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(if (contentVisible) 10.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleExpanded)
                                .testTag("admin_billing_refunds_header")
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ModAmber.copy(alpha = 0.14f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = "Refunds & Memberships",
                            tint = ModAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Refunds & Revocation",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (pendingAdminAckCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ModAmber.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "$pendingAdminAckCount pending review",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ModAmber,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${refundReports.size} ${if (refundReports.size == 1) "record" else "records"}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (contentVisible) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (contentVisible) "Collapse refunds section" else "Expand refunds section",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = contentVisible,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = if (isSupport && !isAdmin) {
                            "Refunding a membership unsubscribes the user and automatically sends a record report to App Admins."
                        } else {
                            "Admins & Support can issue refunds. Refunded memberships are automatically unsubscribed."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onOpenIssueRefund,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_issue_refund_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyExchange,
                            contentDescription = "Issue Refund",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Issue Refund", fontWeight = FontWeight.Bold)
                    }

                    if (refundReports.isEmpty()) {
                        Text(
                            text = "No refunds have been issued yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { logExpanded = !logExpanded }
                                .testTag("refund_record_log_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Refund Record Log (${refundReports.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = if (logExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (logExpanded) "Collapse refund log" else "Expand refund log",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = logExpanded,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                refundReports.take(10).forEach { report ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(
                                            1.dp,
                                            if (report.reportedToAdmins && !report.acknowledgedByAdmin) {
                                                ModAmber.copy(alpha = 0.6f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            val liveTargetName = resolveLiveDisplayName(report.targetUserId, report.targetName)
                                            val liveIssuedByName = resolveLiveDisplayName(report.issuedById, report.issuedByName)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = formatUsdCents(report.amountCents),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = SafetyEmerald
                                                )
                                                if (report.issuedByTierEnum() == StaffTier.USER) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = ModAmber.copy(alpha = 0.18f)
                                                    ) {
                                                        Text(
                                                            text = "SELF-CANCEL",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = ModAmber,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                } else {
                                                    StaffTierBadge(tier = report.issuedByTierEnum())
                                                }
                                            }
                                            Text(
                                                text = "User: $liveTargetName",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                text = "${report.itemLabel} · Issued by $liveIssuedByName",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Reason: ${report.reason}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (report.clawbackExecuted || report.flaggedForAbuse) {
                                                val clawbackSummary = buildList {
                                                    if (report.flaggedForAbuse) add("ACCOUNT FLAGGED")
                                                    if (report.clawedBackPoints > 0L) add("${report.clawedBackPoints} pts frozen")
                                                    if (report.frozenGiftsCount > 0) add("${report.frozenGiftsCount} gift(s) frozen")
                                                    if (report.frozenPaidDmsCount > 0) add("${report.frozenPaidDmsCount} paid DM(s) frozen")
                                                }.joinToString(" • ").ifBlank { "Clawback Executed" }
                                                Surface(
                                                    color = LiveCoral.copy(alpha = 0.12f),
                                                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.35f)),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = clawbackSummary + if (report.playOrderId.isNotBlank()) " • Order ${report.playOrderId}" else "",
                                                        color = LiveCoral,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (report.membershipRevoked) {
                                                    Surface(
                                                        color = LiveCoral.copy(alpha = 0.14f),
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text(
                                                            text = "Membership Unsubscribed",
                                                            color = LiveCoral,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                if (report.reportedToAdmins) {
                                                    Surface(
                                                        color = if (report.acknowledgedByAdmin) {
                                                            SafetyEmerald.copy(alpha = 0.14f)
                                                        } else {
                                                            ModAmber.copy(alpha = 0.16f)
                                                        },
                                                        shape = RoundedCornerShape(999.dp)
                                                    ) {
                                                        Text(
                                                            text = if (report.acknowledgedByAdmin) {
                                                                "Logged by ${report.acknowledgedByAdminName.ifBlank { "Admin" }}"
                                                            } else {
                                                                "Sent to Admins"
                                                            },
                                                            color = if (report.acknowledgedByAdmin) SafetyEmerald else ModAmber,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.weight(1f))
                                                Text(
                                                    text = formatTimestampShort(report.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isAdmin && report.reportedToAdmins && !report.acknowledgedByAdmin) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { onAcknowledgeReport(report.id) },
                                                        modifier = Modifier.testTag("ack_refund_report_${report.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Acknowledge Refund Report",
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Acknowledge Record")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppPerkGrantsSection(
    perkGrants: List<PerkGrant>,
    onOpenGrantPerk: () -> Unit,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    expanded: Boolean = true,
    onToggleExpanded: () -> Unit = {}
) {
    val nowMs = rememberPresenceClockMillis()
    val cutoff = nowMs - PerkGrant.SUPPORT_ALERT_WINDOW_MS
    val supportUserGrants5d = remember(perkGrants, cutoff) {
        perkGrants.filter { grant ->
            grant.grantedByTierEnum() == StaffTier.SUPPORT &&
                !grant.isSelfPerkUsage() &&
                grant.effectiveTimestampMillis() >= cutoff
        }
    }
    val support5dCount = supportUserGrants5d.size
    val support5dProPackages = remember(supportUserGrants5d) {
        supportUserGrants5d.count { it.perkTypeEnum().isProPackage() }
    }
    val support5dPoints = remember(supportUserGrants5d) {
        supportUserGrants5d
            .filter { it.perkTypeEnum() == AppPerkType.BONUS_POINTS }
            .sumOf { it.effectivePointsAmount() }
    }
    val maxSingleStaffPro5d = remember(supportUserGrants5d) {
        supportUserGrants5d
            .filter { it.perkTypeEnum().isProPackage() }
            .groupBy { it.grantedById }
            .values
            .maxOfOrNull { it.size } ?: 0
    }
    val maxSingleStaffPoints5d = remember(supportUserGrants5d) {
        supportUserGrants5d
            .filter { it.perkTypeEnum() == AppPerkType.BONUS_POINTS }
            .groupBy { it.grantedById }
            .values
            .maxOfOrNull { list -> list.sumOf { it.effectivePointsAmount() } } ?: 0L
    }
    val progress = (support5dCount.toFloat() / PerkGrant.SUPPORT_ALERT_THRESHOLD.toFloat()).coerceIn(0f, 1f)
    val proAlertReached = maxSingleStaffPro5d >= PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD
    val pointsAlertReached = maxSingleStaffPoints5d > PerkGrant.SUPPORT_POINTS_THRESHOLD
    val thresholdReached = support5dCount >= PerkGrant.SUPPORT_ALERT_THRESHOLD || proAlertReached || pointsAlertReached

    val contentVisible = !collapsible || expanded
    var limitsExpanded by remember(collapsible, thresholdReached) {
        mutableStateOf(!collapsible || thresholdReached)
    }
    var logExpanded by remember(collapsible) { mutableStateOf(!collapsible) }
    val headerAccent = if (thresholdReached) LiveCoral else VoiceCyan

    VoxChatBlockRow(
        dividerColor = if (thresholdReached) LiveCoral.copy(alpha = 0.6f) else com.example.ui.theme.VoxTheme.colors.cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_perk_grants_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(if (contentVisible) 10.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (collapsible) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleExpanded)
                                .testTag("admin_billing_perks_header")
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = headerAccent.copy(alpha = 0.14f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Grant App Perks",
                            tint = headerAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Pro Packages, Points & Perks",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (thresholdReached) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LiveCoral.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "LIMIT ALERT",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LiveCoral,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = VoiceCyan.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "5d: $support5dCount/${PerkGrant.SUPPORT_ALERT_THRESHOLD}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (thresholdReached) LiveCoral else VoiceCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${perkGrants.size} logged",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (collapsible) {
                    Icon(
                        imageVector = if (contentVisible) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (contentVisible) "Collapse perks section" else "Expand perks section",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = contentVisible,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = "Support Staff get all VOX perks free of charge (logged under their profile) and can gift Pro packages or add points to users.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Collapsible Live Support 5-day perk & abuse monitor
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (thresholdReached) LiveCoral.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (thresholdReached) LiveCoral.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { limitsExpanded = !limitsExpanded }
                                    .testTag("perk_limits_monitor_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "5-Day Staff Limits · $support5dCount / ${PerkGrant.SUPPORT_ALERT_THRESHOLD}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (thresholdReached) LiveCoral else MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (limitsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (limitsExpanded) "Collapse staff limits" else "Expand staff limits",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedVisibility(
                                visible = limitsExpanded,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (proAlertReached) LiveCoral.copy(alpha = 0.14f) else VoiceCyan.copy(alpha = 0.10f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                                Text(
                                                    text = "Pro Pkgs (5d)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "$support5dProPackages (alert ≥ ${PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (proAlertReached) LiveCoral else VoiceCyan
                                                )
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (pointsAlertReached) LiveCoral.copy(alpha = 0.14f) else ModAmber.copy(alpha = 0.12f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                                Text(
                                                    text = "Points Given (5d)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "$support5dPoints pts (alert > ${PerkGrant.SUPPORT_POINTS_THRESHOLD})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (pointsAlertReached) LiveCoral else ModAmber
                                                )
                                            }
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = if (thresholdReached) LiveCoral else VoiceCyan,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    Text(
                                        text = if (thresholdReached) {
                                            "Admin Alert Triggered: A Support Staff member exceeded a 5-day grant limit (5 Pro packages, >50 points, or 30 total perks). Check Admin Alerts or Staff Logs."
                                        } else {
                                            "App Admins are automatically notified if a Support Staff member gives 5+ Pro packages or >50 points within 5 days. Abuse results in Support Staff removal."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (thresholdReached) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onOpenGrantPerk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_grant_perk_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Grant Pro Package, Points or Perk",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Give Pro Package, Points or Perk", fontWeight = FontWeight.Bold)
                    }

                    if (perkGrants.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { logExpanded = !logExpanded }
                                .testTag("perk_usage_log_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Recent Perk & Usage Log (${perkGrants.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = if (logExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (logExpanded) "Collapse perk log" else "Expand perk log",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = logExpanded,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                perkGrants.take(10).forEach { grant ->
                                    val isSelfUsage = grant.isSelfPerkUsage()
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelfUsage) VoiceCyan.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val liveTargetName = resolveLiveDisplayName(grant.targetUserId, grant.targetName)
                                            val liveGrantedByName = resolveLiveDisplayName(grant.grantedById, grant.grantedByName)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = grant.perkLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isSelfUsage) VoiceCyan.copy(alpha = 0.14f) else SafetyEmerald.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = if (isSelfUsage) "SELF PERK" else "GRANTED",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelfUsage) VoiceCyan else SafetyEmerald,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                StaffTierBadge(tier = grant.grantedByTierEnum())
                                            }
                                            Text(
                                                text = if (isSelfUsage) {
                                                    "User: $liveGrantedByName (Self Perk)"
                                                } else {
                                                    "User: $liveTargetName"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (grant.perkDetail.isNotBlank()) {
                                                Text(
                                                    text = grant.perkDetail,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = VoiceCyan,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = "By $liveGrantedByName" +
                                                        if (grant.reason.isNotBlank()) " · ${grant.reason}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = formatTimestampShort(grant.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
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
            }
        }
    }
}

@Composable
fun IssueRefundDialog(
    directoryEntries: List<DirectoryEntry>,
    allTransactions: List<PointTransaction>,
    allCreatorSubscriptions: List<CreatorSubscription>,
    isSupportOnly: Boolean,
    onDismiss: () -> Unit,
    onConfirmRefund: (
        targetUserId: String,
        targetName: String,
        refundType: RefundType,
        itemLabel: String,
        amountCents: Long,
        transactionId: String,
        subscriptionId: String,
        reason: String
    ) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<DirectoryEntry?>(null) }
    var selectedType by remember { mutableStateOf(RefundType.VOX_PRO) }
    var selectedSub by remember { mutableStateOf<CreatorSubscription?>(null) }
    var selectedTx by remember { mutableStateOf<PointTransaction?>(null) }
    var amountDollarsInput by remember { mutableStateOf("7.99") }
    var reasonInput by remember { mutableStateOf("") }

    val filteredUsers = remember(directoryEntries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        directoryEntries
            .filter { entry ->
                q.isEmpty() ||
                    entry.effectiveDisplayName().lowercase().contains(q) ||
                    entry.displayName.lowercase().contains(q) ||
                    entry.handle.lowercase().contains(q)
            }
            .sortedBy { it.effectiveDisplayName().lowercase() }
    }
    val userListState = rememberLazyListState()
    val userSubs = remember(allCreatorSubscriptions, selectedUser) {
        val uid = selectedUser?.userId ?: return@remember emptyList()
        allCreatorSubscriptions.filter { it.subscriberId == uid && it.isCurrentlyActive() }
    }
    val userTransactions = remember(allTransactions, selectedUser) {
        val uid = selectedUser?.userId ?: return@remember emptyList()
        allTransactions.filter { it.buyerId == uid && !it.refunded && it.grossCents > 0L }.take(10)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 340.dp)
                .heightIn(max = 470.dp)
                .testTag("issue_refund_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Compact header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CurrencyExchange,
                        contentDescription = null,
                        tint = ModAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Issue Refund",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Compact body: uninterrupted scrollable user picker first, then refund form once selected
                if (selectedUser == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ModAmber.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = buildString {
                                    append("Immediately revokes active membership.")
                                    if (isSupportOnly) {
                                        append(" A refund report is sent to App Admins.")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "1. Select User",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${filteredUsers.size} users · scroll",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search name or @handle...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("refund_user_search_input")
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(min = 176.dp, max = 250.dp)
                                .testTag("refund_user_list"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            if (filteredUsers.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No matching users",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                LazyColumn(
                                    state = userListState,
                                    contentPadding = PaddingValues(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    items(
                                        items = filteredUsers,
                                        key = { it.userId.ifBlank { it.id } }
                                    ) { entry ->
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    selectedUser = entry
                                                    if (selectedType == RefundType.VOX_PRO) {
                                                        val tier = com.example.data.ProTier.fromRaw(entry.proTier)
                                                        amountDollarsInput = if (tier == com.example.data.ProTier.VIP_PRO) "15.99" else "7.99"
                                                    }
                                                },
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val entryTier = entry.tierEnum()
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = entry.effectiveDisplayName(),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (entry.handle.isNotBlank()) {
                                                        Text(
                                                            text = "@${entry.handle}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (entryTier.isStaff()) {
                                                    StaffTierBadge(tier = entryTier)
                                                } else if (entry.proMember || entry.proLifetime) {
                                                    val isVip = com.example.data.ProTier.fromRaw(entry.proTier) == com.example.data.ProTier.VIP_PRO
                                                    Text(
                                                        text = if (isVip) "VIP PRO" else "PRO",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isVip) MaterialTheme.colorScheme.secondary else VoiceCyan,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedUser!!.effectiveDisplayName()} (@${selectedUser!!.handle})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        selectedUser = null
                                        selectedSub = null
                                        selectedTx = null
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("Change", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                    // 2. Refund type
                    Text(
                        text = "2. Refund Type",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        RefundType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = {
                                    selectedType = type
                                    selectedSub = null
                                    selectedTx = null
                                    amountDollarsInput = when (type) {
                                        RefundType.VOX_PRO -> "7.99"
                                        RefundType.CREATOR_SUBSCRIPTION -> "15.00"
                                        RefundType.PAID_DM -> "5.00"
                                        RefundType.POINTS_TRANSACTION -> "5.00"
                                        RefundType.GOOGLE_PLAY_CHARGEBACK -> "7.99"
                                    }
                                },
                                label = { Text(type.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("refund_type_${type.name}")
                            )
                        }
                    }

                    if (selectedType == RefundType.CREATOR_SUBSCRIPTION && userSubs.isNotEmpty()) {
                        Text(
                            text = "Active Creator Subscriptions (tap to select):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        userSubs.forEach { sub ->
                            val picked = selectedSub?.id == sub.id
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedSub = sub
                                    amountDollarsInput = String.format("%.2f", sub.priceCents / 100.0)
                                },
                                label = {
                                    Text(
                                        "${sub.creatorName} (${formatUsdCents(sub.priceCents)})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }

                    if (userTransactions.isNotEmpty()) {
                        Text(
                            text = "Optional: Link Recent Purchase",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            userTransactions.forEach { tx ->
                                FilterChip(
                                    selected = selectedTx?.id == tx.id,
                                    onClick = {
                                        selectedTx = if (selectedTx?.id == tx.id) null else tx
                                        if (selectedTx != null) {
                                            amountDollarsInput = String.format("%.2f", tx.grossCents / 100.0)
                                        }
                                    },
                                    label = {
                                        Text(
                                            "${tx.typeEnum().label} (${formatUsdCents(tx.grossCents)})",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountDollarsInput,
                        onValueChange = { raw ->
                            if (raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountDollarsInput = raw
                        },
                        label = { Text("Refund Amount (USD)", style = MaterialTheme.typography.labelSmall) },
                        prefix = { Text("$", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("refund_amount_input")
                    )

                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it.take(300) },
                        label = { Text("Refund Reason (required)", style = MaterialTheme.typography.labelSmall) },
                        placeholder = {
                            Text(
                                "e.g., Accidental renewal or support request",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        minLines = 1,
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("refund_reason_input")
                    )
                    }
                }

                // Compact pinned footer buttons
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(6.dp))
                    val target = selectedUser
                    val cents = ((amountDollarsInput.toDoubleOrNull() ?: 0.0) * 100.0).toLong().coerceAtLeast(0L)
                    Button(
                        onClick = {
                            val user = target ?: return@Button
                            val label = when {
                                selectedSub != null -> "Creator Sub: ${selectedSub!!.creatorName}"
                                selectedTx != null -> selectedTx!!.typeEnum().label
                                else -> selectedType.label
                            }
                            onConfirmRefund(
                                user.userId,
                                user.effectiveDisplayName(),
                                selectedType,
                                label,
                                cents,
                                selectedTx?.id.orEmpty(),
                                selectedSub?.id.orEmpty(),
                                reasonInput.trim()
                            )
                        },
                        enabled = target != null && reasonInput.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("confirm_issue_refund_button")
                    ) {
                        Text("Confirm Refund", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GrantAppPerkDialog(
    directoryEntries: List<DirectoryEntry>,
    onDismiss: () -> Unit,
    onConfirmGrant: (
        targetUserId: String,
        targetName: String,
        perkType: AppPerkType,
        detailValue: String,
        pointsAmount: Long,
        reason: String
    ) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var menuOpenUserId by remember { mutableStateOf<String?>(null) }
    var pendingGrant by remember { mutableStateOf<Pair<DirectoryEntry, AppPerkType>?>(null) }

    val grantablePerks = remember { AppPerkType.entries.filter { it.isGrantableToUsers() } }
    val filteredUsers = remember(directoryEntries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        directoryEntries
            .filter {
                q.isEmpty() ||
                    it.effectiveDisplayName().lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q) ||
                    it.handle.lowercase().contains(q)
            }
            .sortedBy { it.effectiveDisplayName().lowercase() }
    }
    val userListState = rememberLazyListState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .heightIn(max = 540.dp)
                .testTag("grant_app_perk_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pinned compact header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VoiceCyan.copy(alpha = 0.14f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Give Pro Package and Perks",
                                tint = VoiceCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Give Pro Package & Perks",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap any member to choose a perk",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close perks dialog",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Search + dedicated scrollable user list
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        placeholder = { Text("Search member or @handle…", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search members",
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("perk_user_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Members",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${filteredUsers.size} users · scroll",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 200.dp, max = 320.dp)
                    ) {
                        if (filteredUsers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching members found.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                state = userListState,
                                contentPadding = PaddingValues(6.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("perk_user_scrollable_list")
                            ) {
                                items(filteredUsers, key = { "perk_user_${it.userId}" }) { entry ->
                                    val isMenuOpen = menuOpenUserId == entry.userId
                                    val liveName = entry.effectiveDisplayName()
                                    val initial = liveName.trim().firstOrNull()?.uppercase() ?: "U"
                                    val tierLabel = when {
                                        entry.isBusinessAccount() -> "BIZ"
                                        entry.proTier.equals("VIP_PRO", ignoreCase = true) && entry.isProActive() -> "VIP"
                                        entry.isProActive() -> "PRO"
                                        else -> "FREE"
                                    }
                                    val tierColor = when (tierLabel) {
                                        "BIZ" -> ModAmber
                                        "VIP" -> LiveCoral
                                        "PRO" -> VoiceCyan
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isMenuOpen) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isMenuOpen) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .combinedClickable(
                                                    onClick = { menuOpenUserId = entry.userId },
                                                    onLongClick = { menuOpenUserId = entry.userId }
                                                )
                                                .testTag("perk_user_row_${entry.userId}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = initial,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Text(
                                                            text = liveName,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = tierColor.copy(alpha = 0.15f)
                                                        ) {
                                                            Text(
                                                                text = tierLabel,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.ExtraBold
                                                                ),
                                                                color = tierColor,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "@${entry.handle}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { menuOpenUserId = entry.userId },
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .testTag("perk_user_menu_btn_${entry.userId}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "Perk options for $liveName",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        val perkMenuVox = com.example.ui.theme.VoxTheme.colors
                                        val perkMenuPopup = com.example.ui.theme.VoxTheme.popupStyle
                                        DropdownMenu(
                                            expanded = isMenuOpen,
                                            onDismissRequest = { menuOpenUserId = null },
                                            shape = perkMenuPopup.menuShape,
                                            containerColor = perkMenuPopup.surfaceColor(perkMenuVox),
                                            shadowElevation = perkMenuPopup.shadowElevation,
                                            border = perkMenuPopup.borderStroke(perkMenuVox),
                                            modifier = Modifier.testTag("perk_user_context_menu_${entry.userId}")
                                        ) {
                                            grantablePerks.forEach { perk ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = perk.label,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CardGiftcard,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    },
                                                    onClick = {
                                                        menuOpenUserId = null
                                                        pendingGrant = entry to perk
                                                    },
                                                    modifier = Modifier.testTag("perk_option_${perk.name}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                // Pinned compact footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }

    pendingGrant?.let { (targetUser, selectedPerk) ->
        CompactPerkGrantConfirmDialog(
            targetUser = targetUser,
            selectedPerk = selectedPerk,
            onDismiss = { pendingGrant = null },
            onConfirm = { detailValue, pointsAmount, reason ->
                pendingGrant = null
                onConfirmGrant(
                    targetUser.userId,
                    targetUser.effectiveDisplayName(),
                    selectedPerk,
                    detailValue,
                    pointsAmount,
                    reason
                )
            }
        )
    }
}

@Composable
private fun CompactPerkGrantConfirmDialog(
    targetUser: DirectoryEntry,
    selectedPerk: AppPerkType,
    onDismiss: () -> Unit,
    onConfirm: (detailValue: String, pointsAmount: Long, reason: String) -> Unit
) {
    var grantUnlimitedPtt by remember { mutableStateOf(true) }
    var grantUnlimitedVoice by remember { mutableStateOf(true) }
    var grantUnlimitedVideo by remember { mutableStateOf(true) }
    var selectedPassDuration by remember { mutableStateOf(com.example.data.UnlimitedPassDuration.ONE_WEEK) }
    var selectedSpotlightColor by remember { mutableStateOf(SpotlightFrameColor.ELECTRIC_CYAN) }
    var selectedPttTheme by remember { mutableStateOf(PttThemeStyle.NEON_MAGENTA) }
    var selectedPttChirp by remember { mutableStateOf(PttChirpStyle.ROGER_BEEP) }
    var selectedPttPack by remember { mutableStateOf(MinutePackType.PTT_100) }
    var selectedVoicePack by remember { mutableStateOf(MinutePackType.VOICE_100) }
    var pointsInput by remember { mutableStateOf("10") }
    var reasonInput by remember { mutableStateOf("") }

    val detailValue = when (selectedPerk) {
        AppPerkType.UNLIMITED_MEDIA_PASS -> com.example.data.UnlimitedPassDuration.encodeUnlimitedMediaDetail(
            grantPtt = grantUnlimitedPtt,
            grantVoice = grantUnlimitedVoice,
            grantVideo = grantUnlimitedVideo,
            duration = selectedPassDuration
        )
        AppPerkType.VOX_PRO_TRIAL -> selectedPassDuration.toDetailToken()
        AppPerkType.SPOTLIGHT_FRAME_24H -> selectedSpotlightColor.primaryHex
        AppPerkType.PTT_THEME -> selectedPttTheme.id
        AppPerkType.PTT_CHIRP -> selectedPttChirp.id
        AppPerkType.PTT_MINUTES_PACK -> selectedPttPack.name
        AppPerkType.VOICE_MINUTES_PACK -> selectedVoicePack.name
        else -> ""
    }
    val pts = pointsInput.toLongOrNull()?.coerceIn(1L, 10_000L) ?: 5L
    val scopeValid = selectedPerk != AppPerkType.UNLIMITED_MEDIA_PASS ||
        (grantUnlimitedPtt || grantUnlimitedVoice || grantUnlimitedVideo)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = selectedPerk.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "For ${targetUser.displayName} (@${targetUser.handle})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                when (selectedPerk) {
                    AppPerkType.UNLIMITED_MEDIA_PASS -> {
                        Text("Features", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = grantUnlimitedPtt,
                                onClick = { grantUnlimitedPtt = !grantUnlimitedPtt },
                                label = { Text("PTT Live") }
                            )
                            FilterChip(
                                selected = grantUnlimitedVoice,
                                onClick = { grantUnlimitedVoice = !grantUnlimitedVoice },
                                label = { Text("Voice") }
                            )
                            FilterChip(
                                selected = grantUnlimitedVideo,
                                onClick = { grantUnlimitedVideo = !grantUnlimitedVideo },
                                label = { Text("Video") }
                            )
                        }
                        Text("Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            com.example.data.UnlimitedPassDuration.entries.forEach { dur ->
                                FilterChip(
                                    selected = selectedPassDuration == dur,
                                    onClick = { selectedPassDuration = dur },
                                    label = { Text(dur.label) }
                                )
                            }
                        }
                    }
                    AppPerkType.VOX_PRO_TRIAL -> {
                        Text("Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            com.example.data.UnlimitedPassDuration.entries.forEach { dur ->
                                FilterChip(
                                    selected = selectedPassDuration == dur,
                                    onClick = { selectedPassDuration = dur },
                                    label = { Text(dur.label) }
                                )
                            }
                        }
                    }
                    AppPerkType.SPOTLIGHT_FRAME_24H -> {
                        Text("Frame Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SpotlightFrameColor.entries.forEach { color ->
                                FilterChip(
                                    selected = selectedSpotlightColor == color,
                                    onClick = { selectedSpotlightColor = color },
                                    label = { Text(color.label) }
                                )
                            }
                        }
                    }
                    AppPerkType.PTT_THEME -> {
                        Text("PTT Theme", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PttThemeStyle.entries.filter { it != PttThemeStyle.CLASSIC }.forEach { theme ->
                                FilterChip(
                                    selected = selectedPttTheme == theme,
                                    onClick = { selectedPttTheme = theme },
                                    label = { Text(theme.label) }
                                )
                            }
                        }
                    }
                    AppPerkType.PTT_CHIRP -> {
                        Text("Chirp Sound", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PttChirpStyle.entries.filter { it != PttChirpStyle.STANDARD }.forEach { chirp ->
                                FilterChip(
                                    selected = selectedPttChirp == chirp,
                                    onClick = { selectedPttChirp = chirp },
                                    label = { Text(chirp.label) }
                                )
                            }
                        }
                    }
                    AppPerkType.PTT_MINUTES_PACK -> {
                        Text("PTT Minute Pack", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MinutePackType.pttPacks().forEach { pack ->
                                FilterChip(
                                    selected = selectedPttPack == pack,
                                    onClick = { selectedPttPack = pack },
                                    label = { Text("${pack.primaryMinutes}m (${pack.priceLabel})") }
                                )
                            }
                        }
                        Text(
                            text = selectedPttPack.perkSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = VoiceCyan
                        )
                    }
                    AppPerkType.VOICE_MINUTES_PACK -> {
                        Text("Voice Call Minute Pack", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MinutePackType.voicePacks().forEach { pack ->
                                FilterChip(
                                    selected = selectedVoicePack == pack,
                                    onClick = { selectedVoicePack = pack },
                                    label = { Text("${pack.primaryMinutes}m (${pack.priceLabel})") }
                                )
                            }
                        }
                        Text(
                            text = selectedVoicePack.perkSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = SafetyEmerald
                        )
                    }
                    AppPerkType.TEMP_NAME_COLOR_7D -> {
                        Text(
                            text = "Unlocks the custom username color picker for 7 days.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ModAmber
                        )
                    }
                    AppPerkType.TEMP_VIP_BADGE_7D -> {
                        Text(
                            text = "Displays a gold VIP badge next to the user's name for 7 days.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ModAmber
                        )
                    }
                    AppPerkType.BONUS_POINTS -> {
                        OutlinedTextField(
                            value = pointsInput,
                            onValueChange = { raw ->
                                if (raw.all { it.isDigit() } && raw.length <= 5) pointsInput = raw
                            },
                            label = { Text("Bonus Points") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("perk_bonus_points_input")
                        )
                    }
                    else -> Unit
                }

                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = { reasonInput = it.take(300) },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("perk_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(detailValue, pts, reasonInput.trim()) },
                enabled = scopeValid,
                modifier = Modifier.testTag("confirm_grant_perk_button")
            ) {
                Text("Grant")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Back") }
        }
    )
}

@Composable
fun SupportStaffPerkAuditSection(
    staffUserId: String,
    staffDisplayName: String,
    perkGrants: List<PerkGrant>,
    isAdmin: Boolean,
    onRemoveSupportStaff: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = rememberPresenceClockMillis()
    val cutoff = nowMs - PerkGrant.SUPPORT_ALERT_WINDOW_MS
    val staffLogs = remember(perkGrants, staffUserId) {
        perkGrants.filter { it.grantedById == staffUserId }
    }
    val selfPerkCount = remember(staffLogs) { staffLogs.count { it.isSelfPerkUsage() } }
    val userGrants5d = remember(staffLogs, cutoff) {
        staffLogs.filter { !it.isSelfPerkUsage() && it.effectiveTimestampMillis() >= cutoff }
    }
    val proPackages5d = remember(userGrants5d) {
        userGrants5d.count { it.perkTypeEnum().isProPackage() }
    }
    val pointsGiven5d = remember(userGrants5d) {
        userGrants5d
            .filter { it.perkTypeEnum() == AppPerkType.BONUS_POINTS }
            .sumOf { it.effectivePointsAmount() }
    }
    val proOverLimit = proPackages5d >= PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD
    val pointsOverLimit = pointsGiven5d > PerkGrant.SUPPORT_POINTS_THRESHOLD
    val anyAbuseFlag = proOverLimit || pointsOverLimit

    var expanded by remember(staffUserId) { mutableStateOf(false) }
    var showConfirmRemoveDialog by remember(staffUserId) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (anyAbuseFlag) LiveCoral.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (anyAbuseFlag) LiveCoral.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("support_perk_audit_$staffUserId")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Free Support Staff Perks",
                    tint = if (anyAbuseFlag) LiveCoral else VoiceCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Free Staff Perks Active · Usage & Grant Log",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (anyAbuseFlag) LiveCoral else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = VoiceCyan.copy(alpha = 0.12f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(
                            text = "Self Perks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$selfPerkCount used",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VoiceCyan
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = if (proOverLimit) LiveCoral.copy(alpha = 0.16f) else SafetyEmerald.copy(alpha = 0.12f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(
                            text = "5d Pro Pkgs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$proPackages5d / ${PerkGrant.SUPPORT_PRO_PACKAGE_THRESHOLD}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (proOverLimit) LiveCoral else SafetyEmerald
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = if (pointsOverLimit) LiveCoral.copy(alpha = 0.16f) else ModAmber.copy(alpha = 0.14f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(
                            text = "5d Points",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$pointsGiven5d / ${PerkGrant.SUPPORT_POINTS_THRESHOLD}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (pointsOverLimit) LiveCoral else ModAmber
                        )
                    }
                }
            }

            if (anyAbuseFlag) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Threshold Exceeded",
                        tint = LiveCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = buildString {
                            append("5-day limit alert: ")
                            if (proOverLimit) append("$proPackages5d Pro packages given")
                            if (proOverLimit && pointsOverLimit) append(" · ")
                            if (pointsOverLimit) append("$pointsGiven5d pts given")
                            append(". Remove support role if abused.")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = LiveCoral,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { expanded = !expanded },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .testTag("perk_audit_toggle_$staffUserId"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.History,
                        contentDescription = "Toggle perk log",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (expanded) "Hide Log (${staffLogs.size})" else "Perk Log (${staffLogs.size})",
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }

                if (isAdmin) {
                    OutlinedButton(
                        onClick = { showConfirmRemoveDialog = true },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("remove_support_abuse_$staffUserId"),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonRemove,
                            contentDescription = "Remove Support Staff",
                            tint = LiveCoral,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Revoke",
                            fontSize = 11.sp,
                            color = LiveCoral,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (expanded) {
                HorizontalDivider()
                if (staffLogs.isEmpty()) {
                    Text(
                        text = "No app perks used or granted by $staffDisplayName yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        staffLogs.take(25).forEach { entry ->
                            val isSelf = entry.isSelfPerkUsage()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val liveEntryTargetName = resolveLiveDisplayName(entry.targetUserId, entry.targetName)
                                    val liveEntryGrantedByName = resolveLiveDisplayName(entry.grantedById, entry.grantedByName)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = entry.perkLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isSelf) VoiceCyan.copy(alpha = 0.14f) else ModAmber.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = if (isSelf) "SELF FREE" else "GIFTED",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelf) VoiceCyan else ModAmber,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isSelf) {
                                            "User: $liveEntryGrantedByName"
                                        } else {
                                            "User: $liveEntryTargetName"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (entry.perkDetail.isNotBlank()) {
                                        Text(
                                            text = entry.perkDetail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = entry.reason.ifBlank {
                                                if (isSelf) "Free Support Staff perk" else "Granted to user"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = formatTimestampShort(entry.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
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
    }

    if (showConfirmRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmRemoveDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PersonRemove,
                    contentDescription = null,
                    tint = LiveCoral
                )
            },
            title = { Text("Remove Support Staff?") },
            text = {
                Text(
                    "Revoke Support Staff status from $staffDisplayName? They will immediately lose all free app perks, moderation tools, and the ability to grant Pro packages or points."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmRemoveDialog = false
                        onRemoveSupportStaff()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_revoke_support_$staffUserId")
                ) {
                    Text("Remove Support Staff")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmRemoveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
