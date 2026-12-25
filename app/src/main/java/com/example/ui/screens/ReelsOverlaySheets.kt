package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Reel
import com.example.data.formatCompactViewCount
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme

internal enum class ReelsFeedFilter(val label: String) {
    FOR_YOU("For You"),
    TOP_10("Top 10"),
    SAVED("Saved"),
    MINE("My Reels")
}

private val QuickReelCommentEmojis = listOf("😂", "❤️", "🔥", "👏", "😮", "👍", "🙌", "🎉")

@Composable
internal fun ReelDockedCommentBar(
    activeReel: Reel,
    draftText: String,
    onDraftChange: (String) -> Unit,
    onSubmitComment: () -> Unit,
    onOpenCommentsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEmojiStrip by remember(activeReel.id) { mutableStateOf(false) }
    val mentionHandle = remember(activeReel.authorHandle, activeReel.authorName) {
        activeReel.authorHandle.trim()
            .ifBlank { activeReel.authorName.trim().replace(" ", "") }
            .ifBlank { "creator" }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .navigationBarsPadding()
    ) {
        AnimatedVisibility(visible = showEmojiStrip) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickReelCommentEmojis.forEach { emoji ->
                    Surface(
                        onClick = {
                            if (draftText.length + emoji.length <= 400) {
                                onDraftChange(draftText + emoji)
                            }
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "Add a comment",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = { if (it.length <= 400) onDraftChange(it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (draftText.isNotBlank()) {
                                        showEmojiStrip = false
                                        onSubmitComment()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reel_docked_comment_input")
                        )
                    }

                    IconButton(
                        onClick = {
                            val token = "@$mentionHandle "
                            val updated = if (draftText.isBlank()) {
                                token
                            } else if (draftText.endsWith(" ")) {
                                draftText + token
                            } else {
                                "$draftText $token"
                            }
                            if (updated.length <= 400) {
                                onDraftChange(updated)
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("reel_comment_mention_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AlternateEmail,
                            contentDescription = "Mention creator",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = { showEmojiStrip = !showEmojiStrip },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("reel_comment_emoji_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SentimentSatisfied,
                            contentDescription = if (showEmojiStrip) "Hide quick emojis" else "Insert quick emoji",
                            tint = if (showEmojiStrip) ModAmber else Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    if (draftText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                showEmojiStrip = false
                                onSubmitComment()
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("reel_docked_comment_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send comment",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onOpenCommentsSheet,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("reel_docked_open_comments_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "View all comments",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReelsFeedFilterChipRow(
    activeFilter: ReelsFeedFilter,
    onSelectFilter: (ReelsFeedFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = VoxTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReelsFeedFilter.entries.forEach { filter ->
            val selected = activeFilter == filter
            Surface(
                onClick = { onSelectFilter(filter) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) {
                    when (filter) {
                        ReelsFeedFilter.TOP_10 -> ModAmber
                        ReelsFeedFilter.SAVED -> SafetyEmerald
                        else -> vox.signatureGradientStart
                    }
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("reels_filter_${filter.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (filter == ReelsFeedFilter.TOP_10) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (selected) Color.Black else ModAmber,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            selected && filter == ReelsFeedFilter.TOP_10 -> Color.Black
                            selected && filter == ReelsFeedFilter.SAVED -> Color.White
                            selected -> vox.activePillContent
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReelsSearchSheetContent(
    searchQuery: String,
    activeFilter: ReelsFeedFilter,
    matchingReels: List<Reel>,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (ReelsFeedFilter) -> Unit,
    onSelectReel: (Reel) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Search & Filter Reels",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close search")
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { if (it.length <= 80) onSearchQueryChange(it) },
            placeholder = { Text("Search captions, #hashtags, or creators…") },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reels_search_input")
        )

        ReelsFeedFilterChipRow(
            activeFilter = activeFilter,
            onSelectFilter = onSelectFilter
        )

        HorizontalDivider()

        if (matchingReels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "No Reels match \"$searchQuery\"."
                    } else {
                        "No Reels in ${activeFilter.label} yet."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(matchingReels.take(25), key = { it.id }) { reel ->
                    val thumb = remember(reel.thumbnailBase64) {
                        if (reel.thumbnailBase64.isBlank()) null
                        else runCatching {
                            val bytes = Base64.decode(reel.thumbnailBase64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }.getOrNull()
                    }
                    Surface(
                        onClick = { onSelectReel(reel) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (reel.isPhotoReel()) Icons.Rounded.PhotoLibrary else Icons.Rounded.VideoLibrary,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reel.authorName.ifBlank { "Creator" },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = reel.caption.ifBlank {
                                        if (reel.isPhotoReel()) "Picture Reel · ${reel.formattedDuration()}"
                                        else "Reel · ${reel.formattedDuration()}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatCompactViewCount(reel.viewCount)} views · ${formatCompactViewCount(reel.likedByUserIds.size.toLong())} likes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
internal fun ReelsGlobalMenuSheetContent(
    activeFilter: ReelsFeedFilter,
    tierLabel: String,
    dailyLimit: Int,
    isMuted: Boolean,
    safetyBadgeCount: Int,
    onSelectFilter: (ReelsFeedFilter) -> Unit,
    onCreateReel: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSafety: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Reels",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Swipe up/down · Max 30s · $tierLabel ($dailyLimit/day)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Reels menu")
            }
        }

        ReelsFeedFilterChipRow(
            activeFilter = activeFilter,
            onSelectFilter = {
                onSelectFilter(it)
                onClose()
            }
        )

        HorizontalDivider()

        ReelSheetActionRow(
            icon = Icons.Rounded.Add,
            title = "Create Reel",
            subtitle = "Record up to 30s video or build a Picture Reel",
            tint = MaterialTheme.colorScheme.primary,
            testTag = "reels_menu_create_button",
            onClick = {
                onClose()
                onCreateReel()
            }
        )

        ReelSheetActionRow(
            icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
            title = if (isMuted) "Unmute Reels Audio" else "Mute Reels Audio",
            subtitle = if (isMuted) "Video audio is currently muted" else "Video audio is playing",
            tint = MaterialTheme.colorScheme.onSurface,
            testTag = "reels_menu_mute_button",
            onClick = {
                onToggleMute()
                onClose()
            }
        )

        ReelSheetActionRow(
            icon = Icons.Rounded.Shield,
            title = if (safetyBadgeCount > 0) "Safety Center ($safetyBadgeCount)" else "Safety Center",
            subtitle = "Moderation reports, blocks, and safety controls",
            tint = if (safetyBadgeCount > 0) LiveCoral else SafetyEmerald,
            testTag = "reels_menu_safety_button",
            onClick = {
                onClose()
                onOpenSafety()
            }
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
internal fun ReelItemOptionsSheetContent(
    reel: Reel,
    isMine: Boolean,
    canDelete: Boolean,
    isBoosted: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onOpenAuthor: () -> Unit,
    onEditClick: () -> Unit,
    onBoostClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: (() -> Unit)?,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onClose()
                    onOpenAuthor()
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SpeakingAvatarCircle(
                displayName = reel.authorName,
                colorHex = reel.authorColorHex,
                speakingLevel = 0f,
                micActive = false,
                photoBase64 = reel.authorPhotoBase64,
                size = 40.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reel.authorName.ifBlank { "Creator" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("reel_views_count_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${formatCompactViewCount(reel.viewCount)} views · ${reel.formattedDuration()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close options")
            }
        }

        HorizontalDivider()

        ReelSheetActionRow(
            icon = Icons.Rounded.Person,
            title = "View ${reel.authorName.ifBlank { "Creator" }}'s Profile",
            tint = MaterialTheme.colorScheme.onSurface,
            testTag = "reel_option_author_${reel.id}",
            onClick = {
                onClose()
                onOpenAuthor()
            }
        )

        if (!reel.isPhotoReel()) {
            ReelSheetActionRow(
                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                title = if (isMuted) "Unmute Audio" else "Mute Audio",
                tint = MaterialTheme.colorScheme.onSurface,
                testTag = "reel_mute_button_${reel.id}",
                onClick = {
                    onToggleMute()
                    onClose()
                }
            )
        }

        if (isMine) {
            ReelSheetActionRow(
                icon = Icons.Rounded.Edit,
                title = "Edit Reel",
                subtitle = "Update caption, filters, text, or sticker overlays",
                tint = MaterialTheme.colorScheme.primary,
                testTag = "reel_edit_button_${reel.id}",
                onClick = {
                    onClose()
                    onEditClick()
                }
            )
            ReelSheetActionRow(
                icon = Icons.Rounded.Bolt,
                title = if (isBoosted) "Promoted to Top 10 (${reel.boostRemainingLabel()})" else "Promote to Top 10 Reels",
                subtitle = "Feature this Reel in Top 10 Reels for 24 hours",
                tint = ModAmber,
                testTag = "reel_boost_button_${reel.id}",
                onClick = {
                    onClose()
                    onBoostClick()
                }
            )
        }

        if (canDelete) {
            ReelSheetActionRow(
                icon = Icons.Rounded.DeleteOutline,
                title = if (isMine) "Delete Reel" else "Delete Reel (Staff)",
                tint = LiveCoral,
                testTag = "reel_delete_button_${reel.id}",
                onClick = {
                    onClose()
                    onDeleteClick()
                }
            )
        }

        if (onReportClick != null && !isMine) {
            ReelSheetActionRow(
                icon = Icons.Rounded.OutlinedFlag,
                title = "Report Reel",
                subtitle = "Flag inappropriate content for moderation review",
                tint = LiveCoral,
                testTag = "reel_report_button_${reel.id}",
                onClick = {
                    onClose()
                    onReportClick()
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun ReelSheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tint == LiveCoral) LiveCoral else MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
