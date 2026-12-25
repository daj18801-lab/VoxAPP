package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Reel
import com.example.data.UiState
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme

/**
 * Computes the ranked Top 10 Reels for Discovery's Top Reels tab.
 * Currently promoted Reels are always featured at the top of Top 10 (newest promotion first),
 * followed by highest engagement score and recency.
 */
fun computeTop10Reels(
    allReels: List<Reel>,
    currentUserId: String,
    blockedUserIds: Set<String>,
    nowMs: Long = System.currentTimeMillis(),
    searchQuery: String = ""
): List<Reel> {
    val q = searchQuery.trim()
    return allReels
        .asSequence()
        .filter { reel -> reel.authorId == currentUserId || reel.authorId !in blockedUserIds }
        .filter { reel ->
            q.isEmpty() ||
                reel.authorName.contains(q, ignoreCase = true) ||
                reel.authorHandle.contains(q, ignoreCase = true) ||
                reel.caption.contains(q, ignoreCase = true) ||
                reel.overlayText.contains(q, ignoreCase = true)
        }
        .sortedWith(
            compareByDescending<Reel> { it.isCurrentlyBoosted(nowMs) }
                .thenByDescending { if (it.isCurrentlyBoosted(nowMs)) it.boostedAtMillis else 0L }
                .thenByDescending { it.topReelScore() }
                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
        )
        .take(10)
        .toList()
}

fun LazyListScope.discoverTopReelsTabItems(
    reelsState: UiState<List<Reel>>,
    top10Reels: List<Reel>,
    myReels: List<Reel>,
    currentUserId: String,
    nowMillis: Long,
    isStaff: Boolean,
    onOpenReelInFeed: (String) -> Unit,
    onToggleLikeReel: (Reel) -> Unit,
    onToggleSaveReel: (Reel) -> Unit,
    onRequestPromoteReel: (Reel) -> Unit,
    onOpenPromotePicker: () -> Unit,
    onOpenCreateReel: () -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    item(key = "discover_top_reels_hero") {
        val vox = VoxTheme.colors
        VoxChatBlockRow(
            backgroundColor = LiveCoral.copy(alpha = 0.09f).compositeOver(vox.cardSurface),
            dividerColor = LiveCoral.copy(alpha = 0.35f),
            modifier = Modifier.testTag("discover_top_reels_banner")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LiveCoral,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Top 10 Reels",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Top 10 Reels",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Trending Reels on VOX. Promote your Reel to appear in Top 10 for 24h!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenCreateReel,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("discover_top_reels_create_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Create Reel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (myReels.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onOpenPromotePicker,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, ModAmber),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("discover_top_reels_promote_mine_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = ModAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isStaff) "Promote (Free)" else "Promote (5 pts)",
                                color = ModAmber,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    when (reelsState) {
        is UiState.Loading -> {
            item(key = "discover_top_reels_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        is UiState.Error -> {
            item(key = "discover_top_reels_error") {
                val vox = VoxTheme.colors
                VoxChatBlockRow(
                    backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f).compositeOver(vox.cardSurface)
                ) {
                    Text(
                        text = reelsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        is UiState.Success -> {
            if (top10Reels.isEmpty()) {
                item(key = "discover_top_reels_empty") {
                    VoxChatBlockRow {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No Reels in Top 10 Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Post a 30-second video or Picture Reel and promote it to claim the #1 spot!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(top10Reels, key = { idx, reel -> "top_reel_${reel.id}_$idx" }) { index, reel ->
                    DiscoverTopReelCard(
                        rank = index + 1,
                        reel = reel,
                        currentUserId = currentUserId,
                        nowMillis = nowMillis,
                        onWatchClick = { onOpenReelInFeed(reel.id) },
                        onAuthorClick = { onOpenUserProfile(reel.authorId) },
                        onLikeClick = { onToggleLikeReel(reel) },
                        onSaveClick = { onToggleSaveReel(reel) },
                        onPromoteClick = { onRequestPromoteReel(reel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverTopReelCard(
    rank: Int,
    reel: Reel,
    currentUserId: String,
    nowMillis: Long,
    onWatchClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit,
    onPromoteClick: () -> Unit
) {
    val isBoosted = reel.isCurrentlyBoosted(nowMillis)
    val isMine = reel.authorId == currentUserId
    val likedByMe = reel.isLikedBy(currentUserId)
    val savedByMe = reel.isSavedBy(currentUserId)
    val rankBg = when (rank) {
        1 -> Color(0xFFFFC107)
        2 -> Color(0xFFB0BEC5)
        3 -> Color(0xFFCD7F32)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val rankFg = if (rank <= 3) Color.Black else MaterialTheme.colorScheme.onSurface

    val thumbBitmap = rememberBase64ImageBitmap(reel.thumbnailBase64)
    val vox = VoxTheme.colors
    val rowBg = if (isBoosted) {
        ModAmber.copy(alpha = 0.08f).compositeOver(vox.cardSurface)
    } else {
        vox.cardSurface
    }

    VoxChatBlockRow(
        backgroundColor = rowBg,
        dividerColor = if (isBoosted) ModAmber.copy(alpha = 0.55f) else vox.cardBorder,
        dividerThickness = if (isBoosted) 1.25.dp else 1.dp,
        modifier = Modifier
            .clickable(onClick = onWatchClick)
            .testTag("discover_top_reel_card_${reel.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Portrait Reel thumbnail preview
            Box(
                modifier = Modifier
                    .width(86.dp)
                    .height(124.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0E1422))
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap,
                        contentDescription = "Reel thumbnail",
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(reelFilterColorMatrix(reel.filterPreset)),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF0F172A)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Rank pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = rankBg,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = rankFg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Play indicator
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play Reel",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Duration / photo pill
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (reel.isPhotoReel()) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = reel.formattedDuration(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White
                        )
                    }
                }
            }

            // Reel metadata & interactive actions
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isBoosted) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ModAmber.copy(alpha = 0.2f),
                        border = BorderStroke(0.8.dp, ModAmber.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = ModAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "PROMOTED · ${reel.boostRemainingLabel(nowMillis)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = ModAmber
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable(onClick = onAuthorClick)
                ) {
                    SpeakingAvatarCircle(
                        displayName = reel.authorName,
                        colorHex = reel.authorColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        photoBase64 = reel.authorPhotoBase64,
                        size = 28.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val reelAuthorTier = reel.authorTierEnum()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = formatStaffPrefixedUsername(
                                    name = reel.authorName,
                                    tier = reelAuthorTier,
                                    userId = reel.authorId
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = usernameColor(reelAuthorTier, userId = reel.authorId),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            StaffTierBadge(tier = reelAuthorTier, userId = reel.authorId)
                        }
                        if (!reelAuthorTier.isAdmin()) {
                            Text(
                                text = "@${reel.authorHandle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                val snippet = reel.caption.ifBlank { reel.overlayText }
                if (snippet.isNotBlank()) {
                    Text(
                        text = snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Interactive engagement stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onLikeClick)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like Reel",
                            tint = if (likedByMe) LiveCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = reel.likedByUserIds.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = reel.commentCount.toString(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    ViewCountInlineRow(
                        viewCount = reel.viewCount,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        iconSize = 15.dp,
                        fontSize = 11.sp,
                        testTagValue = "discover_top_reel_views_${reel.id}"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSaveClick)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (savedByMe) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Save Reel",
                            tint = if (savedByMe) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = reel.savedByUserIds.size.toString(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Shares",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = reel.shareCount.toString(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                if (isMine && !isBoosted) {
                    Surface(
                        onClick = onPromoteClick,
                        shape = RoundedCornerShape(999.dp),
                        color = ModAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("discover_top_reel_promote_${reel.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = ModAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Promote to Top 10",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ModAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PromoteOwnReelPickerDialog(
    myReels: List<Reel>,
    pointsBalance: Long,
    isStaff: Boolean,
    onSelectReelToPromote: (Reel) -> Unit,
    onDismiss: () -> Unit
) {
    val vox = VoxTheme.colors
    val popupStyle = VoxTheme.popupStyle
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = popupStyle.dialogShape,
        containerColor = popupStyle.surfaceColor(vox),
        icon = {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = ModAmber,
                modifier = Modifier.size(30.dp)
            )
        },
        title = { Text("Promote a Reel to Top 10") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isStaff) {
                        "Pick one of your Reels to feature in Top 10 Reels for 24h (Free Staff Perk)."
                    } else {
                        "Pick one of your Reels to feature in Top 10 Reels for 24h (5 pts · Balance: $pointsBalance pts)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                myReels.take(6).forEach { reel ->
                    val boosted = reel.isCurrentlyBoosted()
                    Surface(
                        onClick = { onSelectReelToPromote(reel) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (boosted) ModAmber.copy(alpha = 0.6f) else Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reel.caption.ifBlank { reel.overlayText.ifBlank { "${if (reel.isPhotoReel()) "Picture" else "Video"} Reel (${reel.formattedDuration()})" } },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (boosted) "Currently Promoted · ${reel.boostRemainingLabel()}"
                                    else "${reel.likedByUserIds.size} likes · ${reel.commentCount} comments",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (boosted) ModAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Promote",
                                tint = ModAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
