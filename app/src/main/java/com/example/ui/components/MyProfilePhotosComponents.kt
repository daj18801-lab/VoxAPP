package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProfilePost
import com.example.ui.theme.LiveCoral

/**
 * Compact horizontal preview strip shown on the user's own profile so their photos are
 * visible immediately without scrolling through text posts.
 */
@Composable
fun MyProfilePhotosPreviewCard(
    photoPosts: List<ProfilePost>,
    profilePhotoBase64: String,
    onOpenPhoto: (ProfilePost) -> Unit,
    onOpenProfilePhoto: () -> Unit,
    onViewAllPhotos: () -> Unit,
    modifier: Modifier = Modifier
) {
    VoxChatBlockRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("my_profile_photos_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "My Photos",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "${photoPosts.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    onClick = onViewAllPhotos,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.testTag("my_profile_photos_see_all_button")
                ) {
                    Text(
                        text = if (photoPosts.isNotEmpty()) "View All" else "Open Gallery",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (profilePhotoBase64.isNotBlank()) {
                    item(key = "preview_profile_avatar") {
                        MyProfilePreviewAvatarTile(
                            photoBase64 = profilePhotoBase64,
                            onClick = onOpenProfilePhoto
                        )
                    }
                }

                items(photoPosts.take(15), key = { "preview_${it.id}" }) { post ->
                    MyProfilePreviewPhotoTile(
                        post = post,
                        onClick = { onOpenPhoto(post) }
                    )
                }

                if (photoPosts.size > 15) {
                    item(key = "preview_more_tile") {
                        Surface(
                            onClick = onViewAllPhotos,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(78.dp)
                                .testTag("my_profile_photos_more_tile")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "+${photoPosts.size - 15}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "more",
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

@Composable
private fun MyProfilePreviewAvatarTile(
    photoBase64: String,
    onClick: () -> Unit
) {
    val bitmap = rememberBase64ImageBitmap(photoBase64)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        modifier = Modifier
            .size(78.dp)
            .testTag("my_profile_preview_avatar_tile")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "View my profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MyProfilePreviewPhotoTile(
    post: ProfilePost,
    onClick: () -> Unit
) {
    val bitmap = rememberBase64ImageBitmap(post.imageBase64)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .size(78.dp)
            .testTag("my_profile_preview_photo_${post.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = post.text.ifBlank { "My photo" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Photo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            ViewCountOverlayPill(
                viewCount = post.viewCount,
                iconSize = 10.dp,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp),
                testTagValue = "my_profile_preview_photo_views_${post.id}"
            )
        }
    }
}

/**
 * Segmented toggle directly above the own-profile feed allowing instant switching between
 * All Posts and the My Photos gallery grid.
 */
@Composable
fun MyProfileFeedModeToggle(
    selectedMode: Int,
    postsCount: Int,
    photosCount: Int,
    onSelectMode: (Int) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    val vox = com.example.ui.theme.VoxTheme.colors
    if (embedded) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("my_profile_feed_mode_toggle")
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (vox.isDark) {
                    vox.subtleCardSurface
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (vox.isDark) vox.cardBorder.copy(alpha = 0.7f) else com.example.ui.theme.UnifiedCardDividerLight
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MyFeedModePill(
                        label = "Posts ($postsCount)",
                        icon = Icons.Rounded.DynamicFeed,
                        selected = selectedMode == 0,
                        onClick = { onSelectMode(0) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("my_profile_mode_posts")
                    )
                    MyFeedModePill(
                        label = "Photos ($photosCount)",
                        icon = Icons.Rounded.PhotoLibrary,
                        selected = selectedMode == 1,
                        onClick = { onSelectMode(1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("my_profile_mode_photos")
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = vox.cardSurface,
            border = BorderStroke(1.dp, vox.cardBorder),
            shadowElevation = if (vox.isDark) 0.dp else 1.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("my_profile_feed_mode_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MyFeedModePill(
                    label = "Posts ($postsCount)",
                    icon = Icons.Rounded.DynamicFeed,
                    selected = selectedMode == 0,
                    onClick = { onSelectMode(0) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("my_profile_mode_posts")
                )
                MyFeedModePill(
                    label = "Photos ($photosCount)",
                    icon = Icons.Rounded.PhotoLibrary,
                    selected = selectedMode == 1,
                    onClick = { onSelectMode(1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("my_profile_mode_photos")
                )
            }
        }
    }
}

@Composable
private fun MyFeedModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Square gallery grid tile for the user's own Photos tab.
 */
@Composable
fun MyProfilePhotoGridTile(
    post: ProfilePost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberBase64ImageBitmap(post.imageBase64)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .aspectRatio(1f)
            .testTag("my_profile_photo_tile_${post.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = post.text.ifBlank { "My photo" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Photo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ViewCountInlineRow(
                        viewCount = post.viewCount,
                        tint = Color.White,
                        iconSize = 11.dp,
                        fontSize = 10.sp,
                        testTagValue = "my_profile_photo_views_${post.id}"
                    )
                    if (post.likedByUserIds.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = LiveCoral,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${post.likedByUserIds.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                    if (post.commentCount > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${post.commentCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Empty state displayed when the user opens their My Photos gallery tab before posting any photos.
 */
@Composable
fun MyProfilePhotosEmptyState(
    hasProfilePhoto: Boolean,
    onViewProfilePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vox = com.example.ui.theme.VoxTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = vox.cardSurface,
        border = BorderStroke(
            1.dp,
            if (vox.isDark) vox.cardBorder else com.example.ui.theme.UnifiedCardBorderLight
        ),
        shadowElevation = if (vox.isDark) 0.dp else 1.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .testTag("my_profile_photos_empty")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "No photo posts yet",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Any photos you post will show up right here in your gallery for easy viewing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (hasProfilePhoto) {
                OutlinedButton(
                    onClick = onViewProfilePhoto,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("my_profile_photos_empty_view_avatar")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Profile Picture")
                }
            }
        }
    }
}

/**
 * Full-screen photo gallery lightbox for the user's own photos with pinch/double-tap zoom,
 * previous/next navigation across all photos, caption display, and quick Like/Comment/Share/Edit/Delete actions.
 */
@Composable
fun MyPhotoLightboxDialog(
    photoPosts: List<ProfilePost>,
    currentPostId: String,
    currentUserId: String,
    onSelectPostId: (String) -> Unit,
    onToggleLike: (ProfilePost) -> Unit,
    onOpenComments: (ProfilePost) -> Unit,
    onSharePost: (ProfilePost) -> Unit,
    onEditPost: (ProfilePost) -> Unit,
    onDeletePost: (ProfilePost) -> Unit,
    onDismiss: () -> Unit
) {
    val currentIndex = photoPosts.indexOfFirst { it.id == currentPostId }
    if (currentIndex < 0) {
        onDismiss()
        return
    }
    val post = photoPosts[currentIndex]
    val contentViewRecorder = LocalContentViewRecorder.current
    androidx.compose.runtime.LaunchedEffect(post.id) {
        if (post.id.isNotBlank()) {
            contentViewRecorder?.recordPostView(post.id)
        }
    }
    val bitmap = rememberBase64ImageBitmap(post.imageBase64)
    val isLiked = post.isLikedBy(currentUserId)
    val hasPrev = currentIndex > 0
    val hasNext = currentIndex < photoPosts.lastIndex

    var scale by remember(post.id) { mutableFloatStateOf(1f) }
    var offset by remember(post.id) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var showDeleteConfirm by remember(post.id) { mutableStateOf(false) }

    fun clampOffset(raw: Offset, targetScale: Float): Offset {
        if (targetScale <= 1.01f || containerSize.width <= 0 || containerSize.height <= 0) {
            return Offset.Zero
        }
        val maxX = ((containerSize.width * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
        val maxY = ((containerSize.height * (targetScale - 1f)) / 2f).coerceAtLeast(0f)
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .testTag("my_photo_lightbox_dialog")
        ) {
            // Zoomable Photo Stage
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .onSizeChanged { containerSize = it }
                    .pointerInput(post.id) {
                        detectTapGestures(
                            onDoubleTap = { tapOffset ->
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    val targetScale = 2.4f
                                    val centerX = containerSize.width / 2f
                                    val centerY = containerSize.height / 2f
                                    val focusedOffset = Offset(
                                        x = (centerX - tapOffset.x) * (targetScale - 1f),
                                        y = (centerY - tapOffset.y) * (targetScale - 1f)
                                    )
                                    scale = targetScale
                                    offset = clampOffset(focusedOffset, targetScale)
                                }
                            }
                        )
                    }
                    .pointerInput(post.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = if (nextScale <= 1.01f) 1f else nextScale
                            offset = if (scale <= 1.01f) {
                                Offset.Zero
                            } else {
                                clampOffset(offset + pan, scale)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = post.text.ifBlank { "My photo ${currentIndex + 1}" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }
            }

            // Top Overlay Header: Index Counter + Close
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "My Photos  •  ${currentIndex + 1} / ${photoPosts.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .testTag("my_photo_lightbox_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close photo viewer",
                        tint = Color.White
                    )
                }
            }

            // Previous / Next Photo Navigation Buttons
            if (hasPrev) {
                IconButton(
                    onClick = { onSelectPostId(photoPosts[currentIndex - 1].id) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .testTag("my_photo_lightbox_prev")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous photo",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            if (hasNext) {
                IconButton(
                    onClick = { onSelectPostId(photoPosts[currentIndex + 1].id) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .testTag("my_photo_lightbox_next")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next photo",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Bottom Overlay: Caption + Quick Actions
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (post.text.isNotBlank()) {
                    Text(
                        text = post.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LightboxActionPill(
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = "${post.likedByUserIds.size}",
                        tint = if (isLiked) LiveCoral else Color.White,
                        contentDescription = if (isLiked) "Unlike photo" else "Like photo",
                        onClick = { onToggleLike(post) },
                        modifier = Modifier.testTag("my_photo_lightbox_like")
                    )

                    LightboxActionPill(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "${post.commentCount}",
                        tint = Color.White,
                        contentDescription = "View comments",
                        onClick = { onOpenComments(post) },
                        modifier = Modifier.testTag("my_photo_lightbox_comments")
                    )

                    LightboxActionPill(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        tint = Color.White,
                        contentDescription = "Share photo",
                        onClick = { onSharePost(post) },
                        modifier = Modifier.testTag("my_photo_lightbox_share")
                    )

                    ViewCountOverlayPill(
                        viewCount = post.viewCount,
                        iconSize = 14.dp,
                        fontSize = 12.sp,
                        testTagValue = "my_photo_lightbox_views"
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    if (post.authorId == currentUserId) {
                        IconButton(
                            onClick = { onEditPost(post) },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("my_photo_lightbox_edit")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit photo post",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(LiveCoral.copy(alpha = 0.22f))
                            .testTag("my_photo_lightbox_delete")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete photo post",
                            tint = LiveCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete photo post?") },
            text = { Text("This will permanently remove this photo post from your profile.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        val nextId = when {
                            photoPosts.size <= 1 -> null
                            currentIndex < photoPosts.lastIndex -> photoPosts[currentIndex + 1].id
                            else -> photoPosts[currentIndex - 1].id
                        }
                        onDeletePost(post)
                        if (nextId != null) {
                            onSelectPostId(nextId)
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier.testTag("my_photo_lightbox_delete_confirm")
                ) {
                    Text("Delete", color = LiveCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LightboxActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier.heightIn(min = 40.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}
