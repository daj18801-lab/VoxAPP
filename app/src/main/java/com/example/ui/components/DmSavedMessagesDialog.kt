package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import java.text.SimpleDateFormat
import java.util.Locale

private enum class SavedMediaFilterTab(val label: String) {
    ALL("All"),
    TEXT("Text"),
    PHOTO("Photo"),
    VIDEO("Video")
}

@Composable
fun DmSavedMessagesDialog(
    savedMessages: List<DirectMessage>,
    thread: DirectThread,
    currentUserId: String,
    isUnlimitedTier: Boolean,
    onJumpToMessage: (String) -> Unit,
    onOpenPhoto: (DirectMessage) -> Unit,
    onOpenVideo: (DirectMessage) -> Unit,
    onCopyText: (String) -> Unit,
    onUnsaveMessage: (DirectMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val voxColors = VoxTheme.colors
    val popupStyle = VoxTheme.popupStyle
    val timeFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(SavedMediaFilterTab.ALL) }

    val sortedNewestFirst = remember(savedMessages) {
        savedMessages.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val textCount = remember(sortedNewestFirst) {
        sortedNewestFirst.count { !it.isPhotoMessage() && !it.isVideoMessage() }
    }
    val photoCount = remember(sortedNewestFirst) {
        sortedNewestFirst.count { it.isPhotoMessage() }
    }
    val videoCount = remember(sortedNewestFirst) {
        sortedNewestFirst.count { it.isVideoMessage() }
    }

    val resolveSender: (DirectMessage) -> String = remember(thread, currentUserId) {
        { msg ->
            when {
                msg.senderId == currentUserId -> "You"
                msg.isNameHiddenFor(currentUserId) -> "Anonymous"
                else -> msg.resolvedSenderName(thread.voxOfficial).ifBlank {
                    thread.participantNamesById[msg.senderId].orEmpty().ifBlank { "Member" }
                }
            }
        }
    }

    val filteredMessages = remember(sortedNewestFirst, selectedFilter, searchQuery, resolveSender) {
        val query = searchQuery.trim().lowercase(Locale.getDefault())
        sortedNewestFirst.filter { msg ->
            val matchesFilter = when (selectedFilter) {
                SavedMediaFilterTab.ALL -> true
                SavedMediaFilterTab.TEXT -> !msg.isPhotoMessage() && !msg.isVideoMessage()
                SavedMediaFilterTab.PHOTO -> msg.isPhotoMessage()
                SavedMediaFilterTab.VIDEO -> msg.isVideoMessage()
            }
            if (!matchesFilter) return@filter false
            if (query.isEmpty()) return@filter true

            val sender = resolveSender(msg).lowercase(Locale.getDefault())
            val bodyText = msg.savedDisplayText().lowercase(Locale.getDefault())
            val typeWord = when {
                msg.isVideoMessage() -> "video"
                msg.isPhotoMessage() -> "photo image snap"
                else -> "text message"
            }
            bodyText.contains(query) || sender.contains(query) || typeWord.contains(query)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val primaryAccent = MaterialTheme.colorScheme.primary
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.88f)
                .testTag("dm_saved_messages_dialog"),
            shape = popupStyle.dialogShape,
            color = popupStyle.surfaceColor(voxColors),
            tonalElevation = 8.dp,
            shadowElevation = popupStyle.shadowElevation,
            border = popupStyle.borderStroke(voxColors, primaryAccent)
        ) {
            VoxLayoutAccentFrame(accentColor = primaryAccent) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(primaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "Saved in Chat",
                            tint = primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saved in Chat",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val tierSuffix = if (isUnlimitedTier) {
                            "Unlimited"
                        } else {
                            "Free: up to ${DirectMessage.FREE_SAVED_MEDIA_LIMIT} photos/videos"
                        }
                        Text(
                            text = "${sortedNewestFirst.size} saved · $tierSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dm_saved_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close saved messages",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = voxColors.cardBorder.copy(alpha = 0.5f))

                // Real-time Keyword Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("dm_saved_search_input"),
                    placeholder = {
                        Text(
                            text = "Search saved messages, captions, or sender...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search saved items",
                            tint = primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("dm_saved_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryAccent,
                        unfocusedBorderColor = voxColors.cardBorder,
                        focusedContainerColor = voxColors.searchFieldSurface,
                        unfocusedContainerColor = voxColors.searchFieldSurface
                    )
                )

                // Filter Pills: All, Text, Photo, Video
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SavedMediaFilterTab.entries.forEach { tab ->
                        val count = when (tab) {
                            SavedMediaFilterTab.ALL -> sortedNewestFirst.size
                            SavedMediaFilterTab.TEXT -> textCount
                            SavedMediaFilterTab.PHOTO -> photoCount
                            SavedMediaFilterTab.VIDEO -> videoCount
                        }
                        val selected = selectedFilter == tab
                        Surface(
                            onClick = { selectedFilter = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            } else {
                                voxColors.subtleCardSurface
                            },
                            border = BorderStroke(
                                width = if (selected) 1.25.dp else 0.75.dp,
                                color = if (selected) primaryAccent else voxColors.cardBorder.copy(alpha = 0.85f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dm_saved_filter_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) {
                                        primaryAccent.copy(alpha = 0.20f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    }
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (selected) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = voxColors.cardBorder.copy(alpha = 0.45f))

                // Saved Content Feed
                if (sortedNewestFirst.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(primaryAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "No saved items yet",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Long-press any text message, photo, or video in this chat and tap \"Save in Chat\" to keep it from expiring after 12 hours.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (filteredMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No matching saved items",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try a different keyword or switch the filter above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredMessages, key = { it.id }) { msg ->
                            val senderName = resolveSender(msg)
                            val savedByName = msg.savedBy?.takeIf { it.isNotBlank() }?.let { saverUid ->
                                if (saverUid == currentUserId) "You"
                                else thread.participantNamesById[saverUid]?.takeIf { it.isNotBlank() }
                            }
                            val timeStr = msg.createdAt?.toDate()?.let { timeFmt.format(it) }.orEmpty()

                            SavedChatItemCard(
                                message = msg,
                                senderName = senderName,
                                savedByName = savedByName,
                                timeStr = timeStr,
                                onJumpToMessage = {
                                    onDismiss()
                                    onJumpToMessage(msg.id)
                                },
                                onOpenPhoto = { onOpenPhoto(msg) },
                                onOpenVideo = { onOpenVideo(msg) },
                                onCopyText = { textToCopy -> onCopyText(textToCopy) },
                                onUnsave = { onUnsaveMessage(msg) }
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
private fun SavedChatItemCard(
    message: DirectMessage,
    senderName: String,
    savedByName: String?,
    timeStr: String,
    onJumpToMessage: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenVideo: () -> Unit,
    onCopyText: (String) -> Unit,
    onUnsave: () -> Unit
) {
    val voxColors = VoxTheme.colors
    val isPhoto = message.isPhotoMessage()
    val isVideo = message.isVideoMessage()
    val displayText = message.savedDisplayText()
    val photoBitmap = if (isPhoto) rememberBase64ImageBitmap(message.imageBase64) else null

    val primaryAccent = MaterialTheme.colorScheme.primary
    val typeColor = when {
        isVideo -> MaterialTheme.colorScheme.tertiary
        isPhoto -> MaterialTheme.colorScheme.secondary
        else -> primaryAccent
    }
    val typeLabel = when {
        isVideo -> "Video"
        isPhoto -> "Photo"
        else -> "Text"
    }
    val typeIcon = when {
        isVideo -> Icons.Rounded.Videocam
        isPhoto -> Icons.Rounded.Image
        else -> Icons.Rounded.TextFields
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = voxColors.subtleCardSurface,
        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                when {
                    isPhoto -> onOpenPhoto()
                    isVideo -> onOpenVideo()
                    else -> onJumpToMessage()
                }
            }
            .testTag("dm_saved_item_${message.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Subtle colored left accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(primaryAccent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top metadata + Unsave action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = senderName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = typeColor.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = null,
                                tint = typeColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = typeColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (timeStr.isNotEmpty()) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onUnsave,
                        modifier = Modifier.testTag("dm_saved_unsave_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkRemove,
                            contentDescription = "Unsave from chat",
                            tint = LiveCoral,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Media preview (Photo or Video)
                if (isPhoto && photoBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .clickable(onClick = onOpenPhoto)
                            .testTag("dm_saved_photo_preview_${message.id}")
                    ) {
                        Image(
                            bitmap = photoBitmap,
                            contentDescription = "Saved photo from $senderName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.60f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Full Screen",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else if (isVideo) {
                    Surface(
                        onClick = onOpenVideo,
                        shape = RoundedCornerShape(12.dp),
                        color = voxColors.cardSurface,
                        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dm_saved_video_preview_${message.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleFilled,
                                contentDescription = "Play saved video",
                                tint = primaryAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved Video",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val durText = if (message.audioDurationSec > 0L) {
                                    "0:%02d · Tap to watch full-screen".format(message.audioDurationSec.coerceAtMost(59L))
                                } else {
                                    "Tap to watch full-screen"
                                }
                                Text(
                                    text = durText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Text / Caption body
                if (displayText.isNotBlank()) {
                    LinkifiedText(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Footer: saved-by note + quick action pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!savedByName.isNullOrBlank()) {
                        Text(
                            text = "Saved by $savedByName",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    if (displayText.isNotBlank()) {
                        Surface(
                            onClick = { onCopyText(displayText) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            border = BorderStroke(0.75.dp, voxColors.cardBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dm_saved_copy_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy text",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Copy",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onJumpToMessage,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(0.75.dp, primaryAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dm_saved_jump_${message.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NorthEast,
                                contentDescription = "Jump to message in chat",
                                tint = primaryAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Jump",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = primaryAccent
                            )
                        }
                    }
                }
            }
        }
    }
}
