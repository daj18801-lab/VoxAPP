package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DirectMessage
import com.example.media.PingKnockManager
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun PingKnockMessageCard(
    message: DirectMessage,
    currentUserId: String,
    canQuickReply: Boolean,
    onReplyGoAhead: (() -> Unit)? = null,
    onReplyBusy: (() -> Unit)? = null
) {
    val vox = VoxTheme.colors
    val isOwn = message.senderId == currentUserId
    val senderName = message.resolvedSenderName().ifBlank { "Friend" }
    val primaryColor = MaterialTheme.colorScheme.primary
    val timeLabel = message.createdAt?.toDate()?.let { date ->
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
    }.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = if (isOwn) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = primaryColor.copy(alpha = 0.08f).compositeOver(vox.cardSurface),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("dm_ping_knock_card_${message.id}")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(vox.primaryButtonBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = "Radio ping knock",
                            tint = vox.primaryButtonContent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOwn) {
                                "📡 You pinged"
                            } else {
                                PingKnockManager.formatIncomingPingDisplay(senderName)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                if (isOwn) {
                                    append("Are you free to talk?")
                                } else {
                                    append("Radio Knock")
                                }
                                if (timeLabel.isNotBlank()) {
                                    append(" · $timeLabel")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!isOwn && canQuickReply && onReplyGoAhead != null && onReplyBusy != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val goAheadShape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(goAheadShape)
                                .background(vox.primaryButtonBrush, goAheadShape)
                                .clickable(onClick = onReplyGoAhead)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("dm_ping_go_ahead_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Reply 10-4, Go Ahead",
                                    tint = vox.primaryButtonContent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "10-4, Go Ahead",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = vox.primaryButtonContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            onClick = onReplyBusy,
                            shape = RoundedCornerShape(999.dp),
                            color = vox.cardSurface,
                            border = BorderStroke(1.dp, vox.cardBorder),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("dm_ping_busy_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Reply Busy — Talk Later",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Busy — Talk Later",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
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
}
