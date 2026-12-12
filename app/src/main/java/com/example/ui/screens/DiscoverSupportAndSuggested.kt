package com.example.ui.screens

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.data.SupportTicket
import com.example.data.SupportTicketCategory
import com.example.data.SupportTicketStatus
import com.example.ui.components.LocalStaffUserQuickActions
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.StaffUserQuickControlsSection
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Shared Chat-tab-style rounded pill button used across Discover tabs, filters, and dialogs
 * so Discovery buttons match the exact visual look & feel of ChatsHomeScreen.
 */
@Composable
internal fun DiscoverChatStylePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    count: Int? = null,
    badgeText: String? = null,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
    accentAlert: Boolean = false,
    compact: Boolean = false
) {
    val vox = VoxTheme.colors
    val useActivePillBrush = selected && selectedColor == MaterialTheme.colorScheme.primary
    val containerColor = when {
        useActivePillBrush -> Color.Transparent
        selected -> selectedColor
        accentAlert -> selectedColor.copy(alpha = 0.14f)
        else -> vox.cardSurface
    }
    val borderStroke = if (selected) {
        null
    } else {
        BorderStroke(
            width = 1.dp,
            color = if (accentAlert) selectedColor.copy(alpha = 0.6f) else vox.cardBorder
        )
    }
    val onSelectedColor = if (useActivePillBrush) vox.activePillContent else selectedColor.contrastingForeground()
    val contentColor = when {
        selected -> onSelectedColor
        accentAlert -> selectedColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    val resolvedBadge = badgeText ?: count?.takeIf { it > 0 }?.toString()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        shadowElevation = if (selected) 2.dp else 0.dp,
        border = borderStroke,
        modifier = modifier.heightIn(min = if (compact) 36.dp else 38.dp)
    ) {
        Row(
            modifier = Modifier
                .then(if (compact) Modifier.fillMaxWidth() else Modifier)
                .then(if (useActivePillBrush) Modifier.background(vox.activePillBrush) else Modifier)
                .padding(
                    horizontal = if (compact) 4.dp else 11.dp,
                    vertical = if (compact) 6.dp else 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) {
                Arrangement.spacedBy(2.5.dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.spacedBy(5.dp)
            }
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) onSelectedColor else if (accentAlert) selectedColor else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compact) 11.5.dp else 15.dp)
                )
            }
            Text(
                text = label,
                style = if (compact) {
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = (-0.15).sp
                    )
                } else {
                    MaterialTheme.typography.labelMedium
                },
                fontWeight = if (selected || accentAlert) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (!resolvedBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        selected -> onSelectedColor.copy(alpha = 0.22f)
                        accentAlert -> selectedColor
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = resolvedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            selected || accentAlert -> onSelectedColor
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(
                            horizontal = if (compact) 4.dp else 5.dp,
                            vertical = if (compact) 0.dp else 1.dp
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

internal data class SuggestedFriend(
    val entry: DirectoryEntry,
    val mutualNames: List<String>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SuggestedFriendCard(
    suggestion: SuggestedFriend,
    presenceStatus: PresenceStatus,
    onClickProfile: () -> Unit,
    onSendFriendRequest: () -> Unit,
    onMessageUser: () -> Unit
) {
    val entry = suggestion.entry
    val tier = entry.tierEnum()
    val giftController = com.example.ui.components.LocalMinutePackGiftController.current
    val mutualCount = suggestion.mutualNames.size
    val previewNames = suggestion.mutualNames.take(2).joinToString(", ")
    val extraCount = (mutualCount - 2).coerceAtLeast(0)
    val mutualSummary = buildString {
        append(if (mutualCount == 1) "1 mutual friend" else "$mutualCount mutual friends")
        if (previewNames.isNotBlank()) {
            append(" · ")
            append(previewNames)
            if (extraCount > 0) append(" +$extraCount")
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClickProfile,
                onLongClick = {
                    giftController?.onOpenGiftForUser(
                        com.example.ui.components.MinutePackGiftTarget(
                            userId = entry.userId,
                            displayName = entry.effectiveDisplayName(),
                            handle = entry.handle
                        )
                    )
                }
            )
            .testTag("discover_suggested_card_${entry.userId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakingAvatarCircle(
                    displayName = entry.effectiveDisplayName(),
                    colorHex = entry.avatarColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 54.dp,
                    photoBase64 = entry.photoBase64,
                    userId = entry.userId
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PresenceStatusDot(
                            status = presenceStatus,
                            modifier = Modifier.testTag("discover_suggested_presence_${entry.userId}")
                        )
                        Text(
                            text = entry.effectiveDisplayName(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StaffTierBadge(tier = tier, userId = entry.userId)
                    }
                    if (tier != StaffTier.ADMIN && entry.handle.isNotBlank()) {
                        Text(
                            text = "@${entry.handle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = mutualSummary,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onClickProfile,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag("discover_suggested_profile_${entry.userId}")
                ) {
                    Text(
                        text = "View Profile",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onSendFriendRequest,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag("discover_suggested_add_${entry.userId}")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Friend",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onMessageUser)
                        .testTag("discover_suggested_message_${entry.userId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = "Message ${entry.displayName}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SupportStaffMemberCard(
    entry: DirectoryEntry,
    presenceStatus: PresenceStatus,
    isSelf: Boolean,
    onClickProfile: () -> Unit,
    onMessageStaff: () -> Unit,
    onOpenTicketWithStaff: () -> Unit
) {
    val tier = entry.tierEnum()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (tier == StaffTier.ADMIN) {
                LiveCoral.copy(alpha = 0.35f)
            } else {
                SafetyEmerald.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickProfile)
            .testTag("discover_staff_card_${entry.userId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakingAvatarCircle(
                    displayName = entry.displayName,
                    colorHex = entry.avatarColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 52.dp,
                    photoBase64 = entry.photoBase64,
                    userId = entry.userId
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PresenceStatusDot(
                            status = presenceStatus,
                            modifier = Modifier.testTag("discover_staff_presence_${entry.userId}")
                        )
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StaffTierBadge(tier = tier, userId = entry.userId)
                    }
                    val nowPresenceMs = com.example.ui.components.rememberPresenceClockMillis()
                    val idleLastSeen = entry.idleLastSeenText(
                        viewerIsStaff = false,
                        nowMillis = nowPresenceMs
                    )
                    Text(
                        text = buildString {
                            if (tier != StaffTier.ADMIN && entry.handle.isNotBlank()) {
                                append("@${entry.handle} · ")
                            }
                            append(
                                when (presenceStatus) {
                                    PresenceStatus.ONLINE -> "Online now"
                                    PresenceStatus.IDLE -> if (!idleLastSeen.isNullOrBlank()) {
                                        "Idle · $idleLastSeen"
                                    } else {
                                        "Idle"
                                    }
                                    PresenceStatus.OFFLINE -> "Offline"
                                }
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when (presenceStatus) {
                            PresenceStatus.ONLINE -> PresenceOnlineGreen
                            PresenceStatus.IDLE -> ModAmber
                            PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (entry.bio.isNotBlank()) {
                        Text(
                            text = entry.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!isSelf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onMessageStaff,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("discover_staff_message_${entry.userId}")
                    ) {
                        Icon(Icons.Rounded.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Message", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onOpenTicketWithStaff,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("discover_staff_ticket_${entry.userId}")
                    ) {
                        Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Ticket", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SupportTicketCard(
    ticket: SupportTicket,
    currentUserId: String,
    isStaff: Boolean,
    onViewTicket: () -> Unit,
    onLongPressTicket: () -> Unit,
    onReplyTicket: () -> Unit,
    onCloseTicket: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val status = ticket.statusEnum()
    val category = ticket.categoryEnum()
    val statusColor = when (status) {
        SupportTicketStatus.OPEN -> LiveCoral
        SupportTicketStatus.IN_PROGRESS -> ModAmber
        SupportTicketStatus.RESOLVED -> SafetyEmerald
    }
    val ticketBody = ticket.effectiveMessage()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onViewTicket,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPressTicket()
                }
            )
            .testTag("support_ticket_card_${ticket.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onLongPressTicket,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("support_ticket_menu_${ticket.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Ticket options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = ticket.subject.ifBlank { "Support Request" },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = buildString {
                    append("By ${ticket.requesterName.ifBlank { "Member" }}")
                    if (ticket.assignedStaffName.isNotBlank()) {
                        append(" · Assigned to ${ticket.assignedStaffName}")
                    }
                    val dateLabel = formatSupportTicketTime(ticket.createdAt)
                    if (dateLabel.isNotBlank()) {
                        append(" · $dateLabel")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (ticketBody.isNotBlank()) {
                Text(
                    text = ticketBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (ticket.staffResponse.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SafetyEmerald.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = SafetyEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (ticket.assignedStaffName.isNotBlank()) {
                                    "Staff Reply · ${ticket.assignedStaffName}"
                                } else {
                                    "Staff Reply"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SafetyEmerald
                            )
                        }
                        Text(
                            text = ticket.staffResponse,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val canCloseMine = ticket.requesterId == currentUserId && status != SupportTicketStatus.RESOLVED
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isStaff) {
                    DiscoverChatStylePill(
                        label = "Reply",
                        selected = true,
                        icon = Icons.Rounded.Reply,
                        onClick = onReplyTicket,
                        modifier = Modifier.testTag("support_ticket_reply_${ticket.id}")
                    )
                }
                if (canCloseMine) {
                    DiscoverChatStylePill(
                        label = "Mark Resolved",
                        selected = false,
                        icon = Icons.Rounded.CheckCircle,
                        onClick = onCloseTicket,
                        modifier = Modifier.testTag("support_ticket_resolve_${ticket.id}")
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Hold for options",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SupportTicketLongPressMenuDialog(
    ticket: SupportTicket,
    currentUserId: String,
    isStaff: Boolean,
    requesterEntry: DirectoryEntry?,
    onViewTicket: () -> Unit,
    onReplyTicket: () -> Unit,
    onEditTicket: () -> Unit,
    onViewUserProfile: () -> Unit,
    onDmUser: () -> Unit,
    onDeleteTicket: () -> Unit,
    onQuickUpdateStatus: (SupportTicketStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val staffQuickActions = LocalStaffUserQuickActions.current
    val requesterId = ticket.requesterId
    val requesterName = ticket.requesterName.ifBlank { requesterEntry?.displayName ?: "Member" }
    val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
    val isOwner = requesterId == currentUserId
    val canEdit = isStaff || isOwner
    val canDelete = isStaff || isOwner
    val status = ticket.statusEnum()
    val statusColor = when (status) {
        SupportTicketStatus.OPEN -> LiveCoral
        SupportTicketStatus.IN_PROGRESS -> ModAmber
        SupportTicketStatus.RESOLVED -> SafetyEmerald
    }
    val showFullStaffUserControls = isStaff &&
        staffQuickActions != null &&
        staffQuickActions.isStaff &&
        requesterId.isNotBlank() &&
        requesterId != currentUserId
    val staffSnapshot = if (showFullStaffUserControls) {
        staffQuickActions!!.resolveSnapshot(
            targetUserId = requesterId,
            fallbackName = requesterName,
            fallbackTier = requesterTier
        )
    } else {
        null
    }

    val ticketPopupScrollState = rememberScrollState()
    if (staffQuickActions?.hasActiveSubWindow != true) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_ticket_long_press_popup")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(ticketPopupScrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = ticket.subject.ifBlank { "Support Request" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "By $requesterName",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("support_ticket_popup_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close ticket menu"
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Core Ticket Options: View, Reply, Edit, View User Profile, DM User, Delete Ticket
                SupportTicketPopupActionRow(
                    icon = Icons.Rounded.Visibility,
                    label = "View Ticket",
                    tint = SnapBlue,
                    testTag = "support_ticket_opt_view",
                    onClick = {
                        onDismiss()
                        onViewTicket()
                    }
                )

                if (isStaff) {
                    SupportTicketPopupActionRow(
                        icon = Icons.Rounded.Reply,
                        label = "Reply to Ticket",
                        tint = MaterialTheme.colorScheme.primary,
                        testTag = "support_ticket_opt_reply",
                        onClick = {
                            onDismiss()
                            onReplyTicket()
                        }
                    )
                }

                if (canEdit) {
                    SupportTicketPopupActionRow(
                        icon = Icons.Rounded.Edit,
                        label = "Edit Ticket",
                        tint = ModAmber,
                        testTag = "support_ticket_opt_edit",
                        onClick = {
                            onDismiss()
                            onEditTicket()
                        }
                    )
                }

                if (requesterId.isNotBlank()) {
                    SupportTicketPopupActionRow(
                        icon = Icons.Rounded.Person,
                        label = "View User Profile",
                        tint = SnapBlue,
                        testTag = "support_ticket_opt_profile",
                        onClick = {
                            onDismiss()
                            onViewUserProfile()
                        }
                    )
                }

                if (requesterId.isNotBlank() && requesterId != currentUserId) {
                    SupportTicketPopupActionRow(
                        icon = Icons.Rounded.Mail,
                        label = "DM $requesterName",
                        tint = VoiceCyan,
                        testTag = "support_ticket_opt_dm",
                        onClick = {
                            onDismiss()
                            onDmUser()
                        }
                    )
                }

                if (canDelete) {
                    SupportTicketPopupActionRow(
                        icon = Icons.Rounded.Delete,
                        label = if (isStaff) "Delete Ticket (Logged)" else "Delete Ticket",
                        tint = LiveCoral,
                        testTag = "support_ticket_opt_delete",
                        onClick = {
                            onDismiss()
                            onDeleteTicket()
                        }
                    )
                }

                // Staff & Admin Quick Ticket Resolution Commands
                if (isStaff) {
                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = "Quick Ticket Commands",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (status != SupportTicketStatus.IN_PROGRESS) {
                            DiscoverChatStylePill(
                                label = "Claim / In Progress",
                                selected = false,
                                icon = Icons.Rounded.PendingActions,
                                selectedColor = ModAmber,
                                accentAlert = true,
                                onClick = {
                                    onDismiss()
                                    onQuickUpdateStatus(SupportTicketStatus.IN_PROGRESS)
                                },
                                modifier = Modifier.testTag("support_ticket_cmd_in_progress")
                            )
                        }
                        if (status != SupportTicketStatus.RESOLVED) {
                            DiscoverChatStylePill(
                                label = "Mark Resolved",
                                selected = false,
                                icon = Icons.Rounded.CheckCircle,
                                selectedColor = SafetyEmerald,
                                accentAlert = true,
                                onClick = {
                                    onDismiss()
                                    onQuickUpdateStatus(SupportTicketStatus.RESOLVED)
                                },
                                modifier = Modifier.testTag("support_ticket_cmd_resolve")
                            )
                        }
                        if (status == SupportTicketStatus.RESOLVED) {
                            DiscoverChatStylePill(
                                label = "Reopen Ticket",
                                selected = false,
                                icon = Icons.Rounded.Refresh,
                                selectedColor = LiveCoral,
                                accentAlert = true,
                                onClick = {
                                    onDismiss()
                                    onQuickUpdateStatus(SupportTicketStatus.OPEN)
                                },
                                modifier = Modifier.testTag("support_ticket_cmd_reopen")
                            )
                        }
                    }
                }

                // Full Admin & Staff User Controls (same full suite as Admin Console -> Users)
                if (staffQuickActions != null && staffSnapshot != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    StaffUserQuickControlsSection(
                        staffQuickActions = staffQuickActions,
                        staffSnapshot = staffSnapshot,
                        onDismissParent = onDismiss,
                        sectionTitle = if (staffQuickActions.isAdmin) {
                            "Admin Commands · $requesterName"
                        } else {
                            "Staff Commands · $requesterName"
                        }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun SupportTicketPopupActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun ViewSupportTicketDialog(
    ticket: SupportTicket,
    currentUserId: String,
    isStaff: Boolean,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onViewUserProfile: () -> Unit,
    onDmUser: () -> Unit,
    onDismiss: () -> Unit
) {
    val status = ticket.statusEnum()
    val statusColor = when (status) {
        SupportTicketStatus.OPEN -> LiveCoral
        SupportTicketStatus.IN_PROGRESS -> ModAmber
        SupportTicketStatus.RESOLVED -> SafetyEmerald
    }
    val canEdit = isStaff || ticket.requesterId == currentUserId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = ticket.subject.ifBlank { "Support Request" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = ticket.categoryEnum().label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = buildString {
                        append("Submitted by ${ticket.requesterName.ifBlank { "Member" }}")
                        val created = formatSupportTicketTime(ticket.createdAt)
                        if (created.isNotBlank()) append(" · $created")
                        if (ticket.assignedStaffName.isNotBlank()) {
                            append("\nAssigned to ${ticket.assignedStaffName}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ticket.effectiveMessage().ifBlank { "No additional details provided." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                if (ticket.staffResponse.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SafetyEmerald.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (ticket.assignedStaffName.isNotBlank()) {
                                    "Staff Reply · ${ticket.assignedStaffName}"
                                } else {
                                    "Staff Reply"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SafetyEmerald
                            )
                            Text(
                                text = ticket.staffResponse,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ticket.requesterId.isNotBlank()) {
                        DiscoverChatStylePill(
                            label = "Profile",
                            selected = false,
                            icon = Icons.Rounded.Person,
                            onClick = {
                                onDismiss()
                                onViewUserProfile()
                            }
                        )
                    }
                    if (ticket.requesterId.isNotBlank() && ticket.requesterId != currentUserId) {
                        DiscoverChatStylePill(
                            label = "DM",
                            selected = false,
                            icon = Icons.Rounded.Mail,
                            onClick = {
                                onDismiss()
                                onDmUser()
                            }
                        )
                    }
                    if (canEdit) {
                        DiscoverChatStylePill(
                            label = "Edit",
                            selected = false,
                            icon = Icons.Rounded.Edit,
                            onClick = {
                                onDismiss()
                                onEdit()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (isStaff) {
                Button(
                    onClick = {
                        onDismiss()
                        onReply()
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("Reply")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("Close")
                }
            }
        },
        dismissButton = {
            if (isStaff) {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditSupportTicketDialog(
    ticket: SupportTicket,
    onDismiss: () -> Unit,
    onSubmit: (category: SupportTicketCategory, subject: String, details: String) -> Unit
) {
    var selectedCategory by remember(ticket.id) { mutableStateOf(ticket.categoryEnum()) }
    var subject by remember(ticket.id) { mutableStateOf(ticket.subject) }
    var details by remember(ticket.id) { mutableStateOf(ticket.effectiveMessage()) }
    var isSaving by remember(ticket.id) { mutableStateOf(false) }

    val isFormValid = subject.trim().length >= 2 && details.trim().length >= 4

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Edit Support Ticket")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SupportTicketCategory.entries.forEach { cat ->
                        DiscoverChatStylePill(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            modifier = Modifier.testTag("edit_support_category_${cat.name}")
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(100) },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_support_ticket_subject_input")
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(600) },
                    label = { Text("Details") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_support_ticket_details_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isSaving && isFormValid) {
                        isSaving = true
                        onSubmit(selectedCategory, subject.trim(), details.trim())
                    }
                },
                enabled = isFormValid && !isSaving,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("edit_support_ticket_save_button")
            ) {
                Text(if (isSaving) "Saving…" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun ConfirmDeleteSupportTicketDialog(
    ticket: SupportTicket,
    isStaff: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Delete ticket",
                tint = LiveCoral
            )
        },
        title = { Text("Delete Support Ticket?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Are you sure you want to permanently delete \"${ticket.subject.ifBlank { "Support Request" }}\"?",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isStaff) {
                    Text(
                        text = "This deletion will be permanently recorded in the Admin audit log.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ModAmber
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_support_ticket_button")
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreateSupportTicketDialog(
    initialStaffMember: DirectoryEntry?,
    onDismiss: () -> Unit,
    onSubmit: (
        category: SupportTicketCategory,
        subject: String,
        details: String,
        assignedStaffId: String,
        assignedStaffName: String
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(SupportTicketCategory.GENERAL) }
    var subject by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val staffDisplayName = initialStaffMember
        ?.effectiveDisplayName()
        ?.trim()
        ?.ifBlank { initialStaffMember.displayName }
        .orEmpty()
    val isFormValid = subject.trim().length >= 3 && details.trim().length >= 5

    LaunchedEffect(isSubmitting) {
        if (isSubmitting) {
            delay(6000)
            isSubmitting = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ConfirmationNumber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Create Support Ticket")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialStaffMember != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Directed to: $staffDisplayName",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SupportTicketCategory.entries.forEach { cat ->
                        DiscoverChatStylePill(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            modifier = Modifier.testTag("support_category_${cat.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text("Subject") },
                    placeholder = { Text("Brief summary of your question or issue") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_ticket_subject_input")
                )

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(1500) },
                    label = { Text("Details") },
                    placeholder = { Text("Describe what happened and how we can help…") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_ticket_details_input")
                )

                if (!isFormValid && (subject.isNotEmpty() || details.isNotEmpty())) {
                    Text(
                        text = "Enter at least 3 characters for the subject and 5 characters for details.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isSubmitting && isFormValid) {
                        isSubmitting = true
                        onSubmit(
                            selectedCategory,
                            subject.trim(),
                            details.trim(),
                            initialStaffMember?.userId.orEmpty(),
                            staffDisplayName
                        )
                    }
                },
                enabled = isFormValid && !isSubmitting,
                modifier = Modifier.testTag("support_ticket_submit_button")
            ) {
                Text(if (isSubmitting) "Sending…" else "Submit Ticket")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RespondSupportTicketDialog(
    ticket: SupportTicket,
    onDismiss: () -> Unit,
    onSubmit: (status: SupportTicketStatus, response: String) -> Unit
) {
    var selectedStatus by remember(ticket.id) {
        mutableStateOf(
            if (ticket.statusEnum() == SupportTicketStatus.OPEN) {
                SupportTicketStatus.IN_PROGRESS
            } else {
                ticket.statusEnum()
            }
        )
    }
    var responseText by remember(ticket.id) { mutableStateOf(ticket.staffResponse) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Respond to Ticket") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = ticket.subject.ifBlank { "Support Request" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "From ${ticket.requesterName.ifBlank { "Member" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Ticket Status",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SupportTicketStatus.entries.forEach { st ->
                        DiscoverChatStylePill(
                            label = st.label,
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            modifier = Modifier.testTag("support_reply_status_${st.name}")
                        )
                    }
                }
                OutlinedTextField(
                    value = responseText,
                    onValueChange = { responseText = it.take(1500) },
                    label = { Text("Staff Response") },
                    placeholder = { Text("Write your reply to the member…") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_ticket_reply_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedStatus, responseText.trim()) },
                enabled = responseText.trim().isNotEmpty() || selectedStatus != ticket.statusEnum(),
                modifier = Modifier.testTag("support_ticket_reply_save_button")
            ) {
                Text("Save Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatSupportTicketTime(ts: Timestamp?): String {
    if (ts == null) return ""
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(ts.toDate())
}
