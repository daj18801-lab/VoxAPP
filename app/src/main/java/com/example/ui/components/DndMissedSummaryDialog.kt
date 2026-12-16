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
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.PhoneMissed
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.notifications.DndMissedItem
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DndMissedSummaryDialog(
    items: List<DndMissedItem>,
    onDismiss: () -> Unit,
    onOpenThread: ((String) -> Unit)? = null
) {
    if (items.isEmpty()) return

    val dmCount = remember(items) { items.count { it.type == DndMissedItem.TYPE_DM } }
    val voiceCount = remember(items) { items.count { it.type == DndMissedItem.TYPE_VOICE_CALL } }
    val videoCount = remember(items) { items.count { it.type == DndMissedItem.TYPE_VIDEO_CALL } }

    val summaryLine = remember(dmCount, voiceCount, videoCount) {
        buildList {
            if (dmCount > 0) add("$dmCount ${if (dmCount == 1) "message" else "messages"}")
            if (voiceCount > 0) add("$voiceCount voice ${if (voiceCount == 1) "call" else "calls"}")
            if (videoCount > 0) add("$videoCount video ${if (videoCount == 1) "call" else "calls"}")
        }.joinToString(" · ")
    }

    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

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
            border = popup.borderStroke(vox),
            tonalElevation = 8.dp,
            shadowElevation = popup.shadowElevation,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("dnd_missed_summary_dialog")
        ) {
            VoxLayoutAccentFrame(accentColor = primaryAccent) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(primaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoNotDisturbOff,
                                contentDescription = "Do Not Disturb turned off",
                                tint = primaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Missed While on DND",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (summaryLine.isNotBlank()) {
                                Text(
                                    text = summaryLine,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primaryAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dnd_missed_summary_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close missed summary",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val (icon, tint, typeBadge) = when (item.type) {
                            DndMissedItem.TYPE_VOICE_CALL -> Triple(
                                Icons.Rounded.PhoneMissed,
                                LiveCoral,
                                "Voice Call"
                            )
                            DndMissedItem.TYPE_VIDEO_CALL -> Triple(
                                Icons.Rounded.VideocamOff,
                                ModAmber,
                                "Video Call"
                            )
                            else -> Triple(
                                Icons.Rounded.ChatBubble,
                                primaryAccent,
                                "Message"
                            )
                        }
                        val timeText = remember(item.timestampMillis) {
                            if (item.timestampMillis > 0L) {
                                timeFormatter.format(Date(item.timestampMillis))
                            } else {
                                ""
                            }
                        }
                        val canOpen = onOpenThread != null && item.threadId.isNotBlank()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (canOpen) {
                                        Modifier.clickable {
                                            onOpenThread?.invoke(item.threadId)
                                            onDismiss()
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("dnd_missed_item_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = typeBadge,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.senderName.ifBlank { item.threadTitle.ifBlank { "Member" } },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (timeText.isNotBlank()) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = timeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.previewText.ifBlank { typeBadge },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dnd_missed_summary_dismiss_button")
                ) {
                    Text(
                        text = "Got It",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            }
        }
    }
}
