package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.DirectoryEntry
import com.example.data.PresenceStatus
import com.example.data.StaffTier
import com.example.data.SupportTicket
import com.example.data.SupportTicketCategory
import com.example.data.SupportTicketStatus
import androidx.compose.ui.graphics.compositeOver
import com.example.ui.components.LocalStaffUserQuickActions
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.StaffUserQuickControlsSection
import com.example.ui.components.VoxChatBlockRow
import com.example.ui.components.VoxLayoutAccentFrame
import com.example.ui.components.formatStaffPrefixedUsername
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
    val mutualNames: List<String> = emptyList(),
    val reasonLabel: String = ""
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
    val mutualSummary = if (mutualCount > 0) {
        buildString {
            append(if (mutualCount == 1) "1 mutual friend" else "$mutualCount mutual friends")
            if (previewNames.isNotBlank()) {
                append(" · ")
                append(previewNames)
                if (extraCount > 0) append(" +$extraCount")
            }
        }
    } else {
        suggestion.reasonLabel.ifBlank { "Suggested for you" }
    }

    VoxChatBlockRow(
        modifier = Modifier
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                SpeakingAvatarCircle(
                    displayName = entry.effectiveDisplayName(),
                    colorHex = entry.avatarColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = entry.photoBase64,
                    userId = entry.userId
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(1.5.dp)
                ) {
                    PresenceStatusDot(
                        status = presenceStatus,
                        size = 7.dp,
                        modifier = Modifier.testTag("discover_suggested_presence_${entry.userId}")
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatStaffPrefixedUsername(
                            name = entry.effectiveDisplayName(),
                            tier = tier,
                            userId = entry.userId
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StaffTierBadge(tier = tier, userId = entry.userId)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (tier != StaffTier.ADMIN && entry.handle.isNotBlank()) {
                        Text(
                            text = "@${entry.handle} ·",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = mutualSummary,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onSendFriendRequest)
                        .padding(horizontal = 2.dp)
                        .testTag("discover_suggested_add_${entry.userId}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = "Add ${entry.effectiveDisplayName()}",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onMessageUser,
                    modifier = Modifier.testTag("discover_suggested_message_${entry.userId}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = "Message ${entry.displayName}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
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
    val vox = VoxTheme.colors
    val accent = if (tier == StaffTier.ADMIN) LiveCoral else SafetyEmerald
    val nowPresenceMs = com.example.ui.components.rememberPresenceClockMillis()
    val idleLastSeen = entry.idleLastSeenText(
        viewerIsStaff = false,
        nowMillis = nowPresenceMs
    )
    VoxChatBlockRow(
        backgroundColor = accent.copy(alpha = 0.04f).compositeOver(vox.cardSurface),
        dividerColor = accent.copy(alpha = 0.32f),
        modifier = Modifier
            .clickable(onClick = onClickProfile)
            .testTag("discover_staff_card_${entry.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                SpeakingAvatarCircle(
                    displayName = entry.displayName,
                    colorHex = entry.avatarColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    size = 36.dp,
                    photoBase64 = entry.photoBase64,
                    userId = entry.userId
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(1.5.dp)
                ) {
                    PresenceStatusDot(
                        status = presenceStatus,
                        size = 7.dp,
                        modifier = Modifier.testTag("discover_staff_presence_${entry.userId}")
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatStaffPrefixedUsername(
                            name = entry.effectiveDisplayName(),
                            tier = tier,
                            userId = entry.userId
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(tier, isPro = entry.isProActive(), userId = entry.userId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StaffTierBadge(tier = tier, userId = entry.userId)
                }
                Text(
                    text = buildString {
                        if (tier != StaffTier.ADMIN && entry.handle.isNotBlank()) {
                            append("@${entry.handle} · ")
                        }
                        append(
                            when (presenceStatus) {
                                PresenceStatus.ONLINE -> "Online"
                                PresenceStatus.IDLE -> if (!idleLastSeen.isNullOrBlank()) {
                                    "Idle · $idleLastSeen"
                                } else {
                                    "Idle"
                                }
                                PresenceStatus.OFFLINE -> "Offline"
                            }
                        )
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = when (presenceStatus) {
                        PresenceStatus.ONLINE -> PresenceOnlineGreen
                        PresenceStatus.IDLE -> ModAmber
                        PresenceStatus.OFFLINE -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.bio.isNotBlank()) {
                    Text(
                        text = entry.bio,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isSelf) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenTicketWithStaff)
                            .padding(horizontal = 2.dp)
                            .testTag("discover_staff_ticket_${entry.userId}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ConfirmationNumber,
                                    contentDescription = "Open ticket",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Ticket",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onMessageStaff,
                        modifier = Modifier.testTag("discover_staff_message_${entry.userId}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubble,
                                    contentDescription = "Message ${entry.displayName}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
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

    VoxChatBlockRow(
        modifier = Modifier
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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

            val effectiveReplies = ticket.effectiveReplies()
            val latestReply = effectiveReplies.lastOrNull()
            var cardFullScreenPhotoUrl by remember(ticket.id) { mutableStateOf<String?>(null) }
            if (latestReply != null) {
                val latestPhotoUrl = latestReply.imageUrl?.takeIf { it.isNotBlank() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SafetyEmerald.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                text = buildString {
                                    val role = latestReply.senderRole.ifBlank { "Staff" }
                                    append("$role Reply")
                                    if (latestReply.senderName.isNotBlank()) {
                                        append(" · ${latestReply.senderName}")
                                    } else if (ticket.assignedStaffName.isNotBlank()) {
                                        append(" · ${ticket.assignedStaffName}")
                                    }
                                    if (effectiveReplies.size > 1) {
                                        append(" (${effectiveReplies.size})")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SafetyEmerald
                            )
                        }
                        if (latestReply.replyText.isNotBlank()) {
                            Text(
                                text = latestReply.replyText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (latestPhotoUrl != null) {
                            AsyncImage(
                                model = latestPhotoUrl,
                                contentDescription = "Staff reply attached photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { cardFullScreenPhotoUrl = latestPhotoUrl }
                                    .testTag("support_ticket_card_photo_${ticket.id}")
                            )
                        }
                    }
                }
            }
            cardFullScreenPhotoUrl?.let { photoUrl: String ->
                SupportTicketFullScreenPhotoDialog(
                    imageUrl = photoUrl,
                    onDismiss = { cardFullScreenPhotoUrl = null }
                )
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
    val vox = VoxTheme.colors
    val popupStyle = VoxTheme.popupStyle
    if (staffQuickActions?.hasActiveSubWindow != true) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = popupStyle.dialogShape,
            color = popupStyle.surfaceColor(vox),
            tonalElevation = if (popupStyle.useGlassSurface) 4.dp else 2.dp,
            shadowElevation = popupStyle.shadowElevation,
            border = popupStyle.borderStroke(vox, statusColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("support_ticket_long_press_popup")
        ) {
            VoxLayoutAccentFrame(accentColor = statusColor) {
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

                val threadReplies = ticket.effectiveReplies()
                var fullScreenPhotoUrl by remember(ticket.id) { mutableStateOf<String?>(null) }
                if (threadReplies.isNotEmpty()) {
                    SupportTicketReplyThreadSection(
                        replies = threadReplies,
                        onOpenFullScreenPhoto = { url: String -> fullScreenPhotoUrl = url }
                    )
                }
                fullScreenPhotoUrl?.let { photoUrl: String ->
                    SupportTicketFullScreenPhotoDialog(
                        imageUrl = photoUrl,
                        onDismiss = { fullScreenPhotoUrl = null }
                    )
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

@Composable
private fun StableSupportFormDialog(
    title: String,
    icon: ImageVector,
    onDismiss: () -> Unit,
    actions: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close $title",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        content()
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        actions()
                    }
                }
            }
        }
    }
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

    StableSupportFormDialog(
        title = "Edit Support Ticket",
        icon = Icons.Rounded.Edit,
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(8.dp))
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
        }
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
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .testTag("edit_support_ticket_details_input")
        )
    }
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

    StableSupportFormDialog(
        title = "Create Support Ticket",
        icon = Icons.Rounded.ConfirmationNumber,
        onDismiss = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(8.dp))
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
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("support_ticket_submit_button")
            ) {
                Text(if (isSubmitting) "Sending…" else "Submit Ticket")
            }
        }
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
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .testTag("support_ticket_details_input")
        )

        Text(
            text = if (isFormValid) {
                "Ready to submit your ticket."
            } else {
                "Enter at least 3 characters for subject and 5 for details."
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isFormValid) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RespondSupportTicketDialog(
    ticket: SupportTicket,
    onDismiss: () -> Unit,
    onSubmit: (
        status: SupportTicketStatus,
        response: String,
        photoBytes: ByteArray?,
        onCompleted: (Boolean) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedStatus by remember(ticket.id) {
        mutableStateOf(
            if (ticket.statusEnum() == SupportTicketStatus.OPEN) {
                SupportTicketStatus.IN_PROGRESS
            } else {
                ticket.statusEnum()
            }
        )
    }
    var responseText by remember(ticket.id) { mutableStateOf("") }
    var selectedPhotoUri by remember(ticket.id) { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember(ticket.id) { mutableStateOf(false) }
    var fullScreenPhotoUrl by remember(ticket.id) { mutableStateOf<String?>(null) }
    var photoErrorMessage by remember(ticket.id) { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            selectedPhotoUri = pickedUri
            photoErrorMessage = null
        }
    }

    val existingReplies = ticket.effectiveReplies()
    val canSend = !isSubmitting && (
        responseText.trim().isNotEmpty() ||
            selectedPhotoUri != null ||
            selectedStatus != ticket.statusEnum()
        )

    StableSupportFormDialog(
        title = "Respond to Ticket",
        icon = Icons.Rounded.Reply,
        onDismiss = { if (!isSubmitting) onDismiss() },
        actions = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Cancel")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    isSubmitting = true
                    photoErrorMessage = null
                    val trimmedText = responseText.trim()
                    val pendingUri = selectedPhotoUri
                    if (pendingUri != null) {
                        coroutineScope.launch {
                            val jpegBytes = compressSupportPhotoUriToJpeg(context, pendingUri)
                            if (jpegBytes == null || jpegBytes.isEmpty()) {
                                isSubmitting = false
                                photoErrorMessage = "Could not process selected photo. Try another image."
                                return@launch
                            }
                            onSubmit(selectedStatus, trimmedText, jpegBytes) { _: Boolean ->
                                isSubmitting = false
                            }
                        }
                    } else {
                        onSubmit(selectedStatus, trimmedText, null) { _: Boolean ->
                            isSubmitting = false
                        }
                    }
                },
                enabled = canSend,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("support_ticket_reply_save_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sending…")
                } else {
                    Text(if (trimmedHasReply(responseText, selectedPhotoUri)) "Send Reply" else "Save Status")
                }
            }
        }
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
        if (existingReplies.isNotEmpty()) {
            SupportTicketReplyThreadSection(
                replies = existingReplies,
                onOpenFullScreenPhoto = { url: String -> fullScreenPhotoUrl = url }
            )
        }
        Text(
            text = "Ticket Status",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SupportTicketStatus.entries.forEach { st: SupportTicketStatus ->
                DiscoverChatStylePill(
                    label = st.label,
                    selected = selectedStatus == st,
                    onClick = { if (!isSubmitting) selectedStatus = st },
                    modifier = Modifier.testTag("support_reply_status_${st.name}")
                )
            }
        }

        SupportQuickReplyChipsRow(
            enabled = !isSubmitting,
            onChipSelected = { chipText: String ->
                val currentTrimmed = responseText.trim()
                responseText = if (currentTrimmed.isEmpty()) {
                    chipText.take(1500)
                } else {
                    "$currentTrimmed\n$chipText".take(1500)
                }
            }
        )

        selectedPhotoUri?.let { uri: Uri ->
            SupportReplyPhotoPreviewThumbnail(
                photoUri = uri,
                enabled = !isSubmitting,
                onRemove = {
                    selectedPhotoUri = null
                    photoErrorMessage = null
                }
            )
        }

        if (!photoErrorMessage.isNullOrBlank()) {
            Text(
                text = photoErrorMessage.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Staff Reply",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("support_ticket_add_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = "Add photo attachment",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedPhotoUri != null) "Change Photo" else "Add Photo",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        OutlinedTextField(
            value = responseText,
            onValueChange = { next: String -> responseText = next.take(1500) },
            enabled = !isSubmitting,
            label = { Text("Staff Response") },
            placeholder = { Text("Write your reply or tap a quick reply above…") },
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .testTag("support_ticket_reply_input")
        )
    }

    fullScreenPhotoUrl?.let { photoUrl: String ->
        SupportTicketFullScreenPhotoDialog(
            imageUrl = photoUrl,
            onDismiss = { fullScreenPhotoUrl = null }
        )
    }
}

private fun trimmedHasReply(responseText: String, selectedPhotoUri: Uri?): Boolean =
    responseText.trim().isNotEmpty() || selectedPhotoUri != null

private fun formatSupportTicketTime(ts: Timestamp?): String {
    if (ts == null) return ""
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(ts.toDate())
}
