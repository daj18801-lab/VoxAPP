package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DirectoryEntry
import com.example.data.PostComment
import com.example.data.ProfilePost
import com.example.data.ReportCategory
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UserProfile
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Target payload for opening a user's scrollable Pictures gallery window
 * directly from any mini profile sheet without navigating away from the active screen.
 */
data class MiniUserPhotosTarget(
    val userId: String,
    val displayName: String,
    val colorHex: String = "#0088FF",
    val photoBase64: String = "",
    val tier: StaffTier = StaffTier.USER,
    val initialPhotoPosts: List<ProfilePost> = emptyList()
)

@Stable
fun interface MiniUserPhotosController {
    fun openUserPhotos(target: MiniUserPhotosTarget)
}

val LocalMiniUserPhotosController = compositionLocalOf<MiniUserPhotosController?> { null }

/**
 * Floating gallery window showing all of a user's pictures in a scrollable grid.
 * Tapping any picture opens an interactive detail view inside the same window
 * with options to React, Comment, or Report the photo.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniUserPhotosDialog(
    target: MiniUserPhotosTarget,
    livePostsPool: List<ProfilePost>,
    currentUserId: String,
    userProfile: UserProfile?,
    directoryEntries: List<DirectoryEntry>,
    staffCapabilities: StaffCapabilities,
    onLoadUserPhotoPosts: suspend (String) -> List<ProfilePost>,
    onFetchPostById: suspend (String) -> ProfilePost?,
    onOpenUserProfile: (String) -> Unit,
    onTogglePostReaction: (ProfilePost, String) -> Unit,
    onObservePostComments: (String) -> Flow<List<PostComment>>,
    onAddPostComment: (ProfilePost, String, () -> Unit) -> Unit,
    onReplyPostComment: (ProfilePost, String, PostComment, () -> Unit) -> Unit,
    onTogglePostCommentReaction: (String, String, String) -> Unit,
    onEditPostComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    onDeletePostComment: (String, String) -> Unit,
    onReportContent: (ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val directoryByUid = remember(directoryEntries) {
        directoryEntries.associateBy { it.userId }
    }
    val disguisedAdminIds = LocalDisguisedAdminUserIds.current
    val isDisguisedAdminTarget = target.userId.isNotBlank() &&
        target.userId != currentUserId &&
        (directoryByUid[target.userId]?.isAdminIdentityDisguised() == true || target.userId in disguisedAdminIds)
    val resolvedAuthorPhoto = remember(
        target.userId,
        target.photoBase64,
        userProfile?.photoBase64,
        directoryByUid,
        isDisguisedAdminTarget
    ) {
        when {
            isDisguisedAdminTarget -> ""
            target.userId == currentUserId && userProfile != null -> userProfile.photoBase64
            !directoryByUid[target.userId]?.effectivePhotoBase64().isNullOrBlank() ->
                directoryByUid[target.userId]?.effectivePhotoBase64().orEmpty()
            else -> target.photoBase64
        }
    }

    var fetchedPhotos by remember(target.userId, isDisguisedAdminTarget) {
        mutableStateOf(
            if (isDisguisedAdminTarget) {
                emptyList()
            } else {
                target.initialPhotoPosts
                    .filter { it.authorId == target.userId && !it.isStory() && it.imageBase64.isNotBlank() }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        )
    }
    var isLoadingPhotos by remember(target.userId, isDisguisedAdminTarget) {
        mutableStateOf(!isDisguisedAdminTarget)
    }
    var selectedPhotoId by remember(target.userId) { mutableStateOf<String?>(null) }
    var showReactionPicker by remember(selectedPhotoId) { mutableStateOf(false) }
    var showCommentsDialog by remember(selectedPhotoId) { mutableStateOf(false) }
    var reactionUsersTarget by remember(selectedPhotoId) { mutableStateOf<Pair<String, List<String>>?>(null) }
    var reportTarget by remember(selectedPhotoId) { mutableStateOf<ReportContentTarget?>(null) }

    val profileViewRecorder = LocalProfileViewRecorder.current
    LaunchedEffect(target.userId, currentUserId, profileViewRecorder) {
        if (target.userId.isNotBlank() && target.userId != currentUserId) {
            profileViewRecorder?.recordProfileView(target.userId)
        }
    }

    LaunchedEffect(target.userId, isDisguisedAdminTarget) {
        if (isDisguisedAdminTarget) {
            fetchedPhotos = emptyList()
            isLoadingPhotos = false
            return@LaunchedEffect
        }
        isLoadingPhotos = true
        val remote = runCatching { onLoadUserPhotoPosts(target.userId) }.getOrDefault(emptyList())
        if (remote.isNotEmpty()) {
            fetchedPhotos = remote
                .filter { it.authorId == target.userId && !it.isStory() && it.imageBase64.isNotBlank() }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        isLoadingPhotos = false
    }

    val liveById = remember(livePostsPool) { livePostsPool.associateBy { it.id } }
    val displayPhotos = remember(fetchedPhotos, livePostsPool, target.userId, isDisguisedAdminTarget) {
        if (isDisguisedAdminTarget) return@remember emptyList()
        val mergedById = linkedMapOf<String, ProfilePost>()
        fetchedPhotos.forEach { p ->
            if (!p.isStory() && p.imageBase64.isNotBlank()) {
                mergedById[p.id] = liveById[p.id]?.takeIf { it.imageBase64.isNotBlank() } ?: p
            }
        }
        livePostsPool
            .filter { it.authorId == target.userId && !it.isStory() && it.imageBase64.isNotBlank() }
            .forEach { p ->
                mergedById[p.id] = p
            }
        mergedById.values.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val selectedIndex = remember(selectedPhotoId, displayPhotos) {
        selectedPhotoId?.let { id -> displayPhotos.indexOfFirst { it.id == id } } ?: -1
    }
    val selectedPhoto = if (selectedIndex in displayPhotos.indices) displayPhotos[selectedIndex] else null
    val contentViewRecorder = LocalContentViewRecorder.current
    LaunchedEffect(selectedPhoto?.id) {
        val activeId = selectedPhoto?.id.orEmpty()
        if (activeId.isNotBlank()) {
            contentViewRecorder?.recordPostView(activeId)
        }
    }

    fun refreshSinglePhotoSoon(postId: String) {
        scope.launch {
            delay(350L)
            val refreshed = runCatching { onFetchPostById(postId) }.getOrNull() ?: return@launch
            if (refreshed.imageBase64.isBlank() || refreshed.isStory()) return@launch
            fetchedPhotos = if (fetchedPhotos.any { it.id == refreshed.id }) {
                fetchedPhotos.map { if (it.id == refreshed.id) refreshed else it }
            } else {
                (listOf(refreshed) + fetchedPhotos)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        }
    }

    fun handleReaction(photo: ProfilePost, emoji: String) {
        if (currentUserId.isNotBlank()) {
            val nextMap = photo.reactionsByEmoji.toMutableMap()
            val currentList = nextMap[emoji].orEmpty().toMutableList()
            if (currentUserId in currentList) {
                currentList.remove(currentUserId)
            } else {
                currentList.add(currentUserId)
            }
            if (currentList.isEmpty()) {
                nextMap.remove(emoji)
            } else {
                nextMap[emoji] = currentList
            }
            val updated = photo.copy(reactionsByEmoji = nextMap)
            fetchedPhotos = if (fetchedPhotos.any { it.id == photo.id }) {
                fetchedPhotos.map { if (it.id == photo.id) updated else it }
            } else {
                listOf(updated) + fetchedPhotos
            }
        }
        onTogglePostReaction(photo, emoji)
        if (!liveById.containsKey(photo.id)) {
            refreshSinglePhotoSoon(photo.id)
        }
    }

    Dialog(
        onDismissRequest = {
            if (selectedPhoto != null) {
                selectedPhotoId = null
                showReactionPicker = false
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        BackHandler(enabled = selectedPhoto != null) {
            selectedPhotoId = null
            showReactionPicker = false
        }

        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        Surface(
            shape = popup.dialogShape,
            color = popup.surfaceColor(vox),
            border = popup.borderStroke(vox),
            shadowElevation = popup.shadowElevation,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 700.dp)
                .testTag("mini_user_photos_dialog")
        ) {
            VoxLayoutAccentFrame {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: Gallery Header OR Selected Photo Header with Back + Prev/Next
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (selectedPhoto != null) 6.dp else 14.dp,
                            end = 6.dp,
                            top = 8.dp,
                            bottom = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedPhoto != null) {
                        IconButton(
                            onClick = {
                                selectedPhotoId = null
                                showReactionPicker = false
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_photos_back_to_grid")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to ${target.displayName}'s pictures",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = target.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Picture ${selectedIndex + 1} of ${displayPhotos.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (displayPhotos.size > 1) {
                            IconButton(
                                onClick = {
                                    val prevIdx = if (selectedIndex > 0) selectedIndex - 1 else displayPhotos.lastIndex
                                    selectedPhotoId = displayPhotos[prevIdx].id
                                    showReactionPicker = false
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mini_photos_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous picture",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    val nextIdx = (selectedIndex + 1) % displayPhotos.size
                                    selectedPhotoId = displayPhotos[nextIdx].id
                                    showReactionPicker = false
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mini_photos_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next picture",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        SpeakingAvatarCircle(
                            displayName = target.displayName,
                            colorHex = target.colorHex,
                            speakingLevel = 0f,
                            micActive = false,
                            size = 36.dp,
                            photoBase64 = resolvedAuthorPhoto,
                            userId = target.userId
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${target.displayName}'s Pictures",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isLoadingPhotos && displayPhotos.isEmpty() -> "Loading pictures…"
                                    displayPhotos.isEmpty() -> "No pictures shared yet"
                                    displayPhotos.size == 1 -> "1 picture · Tap to react, comment, or report"
                                    else -> "${displayPhotos.size} pictures · Tap any to react, comment, or report"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mini_photos_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close pictures",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (selectedPhoto == null) {
                    // VIEW 1: Scrollable Photo Gallery Grid
                    when {
                        isLoadingPhotos && displayPhotos.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 52.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "Loading pictures…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        displayPhotos.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 44.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No pictures yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${target.displayName} hasn't posted any pictures yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 136.dp),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .testTag("mini_photos_grid")
                            ) {
                                itemsIndexed(
                                    items = displayPhotos,
                                    key = { _, photo -> "mini_photo_${photo.id}" }
                                ) { idx, photo ->
                                    MiniUserPhotoGridTile(
                                        photo = photo,
                                        index = idx,
                                        onClick = {
                                            selectedPhotoId = photo.id
                                            showReactionPicker = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // VIEW 2: Full Photo Detail + React / Comment / Report Actions
                    val fullBitmap = rememberBase64ImageBitmap(selectedPhoto.imageBase64)
                    val captionText = remember(selectedPhoto.text) { selectedPhoto.postDisplayText() }
                    val reactionEntries = remember(selectedPhoto.reactionsByEmoji) {
                        selectedPhoto.reactionsByEmoji.entries
                            .filter { it.value.isNotEmpty() }
                            .sortedByDescending { it.value.size }
                    }
                    val totalReactions = remember(selectedPhoto.likedByUserIds, selectedPhoto.reactionsByEmoji) {
                        selectedPhoto.likedByUserIds.size + selectedPhoto.reactionsByEmoji.values.sumOf { it.size }
                    }
                    val hasMyReaction = remember(selectedPhoto.likedByUserIds, selectedPhoto.reactionsByEmoji, currentUserId) {
                        currentUserId.isNotBlank() && (
                            currentUserId in selectedPhoto.likedByUserIds ||
                                selectedPhoto.reactionsByEmoji.values.any { currentUserId in it }
                            )
                    }
                    val commentCount = selectedPhoto.commentCount.toInt().coerceAtLeast(0)
                    val canReport = selectedPhoto.authorId != currentUserId

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = vox.subtleCardSurface,
                            border = BorderStroke(1.dp, vox.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp, max = 380.dp)
                                .testTag("mini_photo_full_image_container")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (fullBitmap != null) {
                                    Image(
                                        bitmap = fullBitmap,
                                        contentDescription = captionText.ifBlank { "${target.displayName}'s picture" },
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 240.dp, max = 380.dp)
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }

                        if (captionText.isNotBlank()) {
                            Text(
                                text = captionText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatPostDateTime(selectedPhoto.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ViewCountInlineRow(
                                viewCount = selectedPhoto.viewCount,
                                showLabel = true,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                iconSize = 14.dp,
                                fontSize = 12.sp,
                                testTagValue = "mini_photo_selected_views"
                            )
                        }

                        if (reactionEntries.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                reactionEntries.forEach { (emoji, uids) ->
                                    val isMine = currentUserId.isNotBlank() && currentUserId in uids
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isMine) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .combinedClickable(
                                                onClick = { handleReaction(selectedPhoto, emoji) },
                                                onLongClick = { reactionUsersTarget = emoji to uids }
                                            )
                                            .testTag("mini_photo_reaction_chip_$emoji")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(text = emoji, fontSize = 14.sp)
                                            Text(
                                                text = "${uids.size}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Animated Emoji Reaction Tray
                    AnimatedVisibility(
                        visible = showReactionPicker,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProfilePost.QUICK_REACTIONS.forEachIndexed { idx, emoji ->
                                    val isSelected = currentUserId.isNotBlank() &&
                                        currentUserId in selectedPhoto.reactionsByEmoji[emoji].orEmpty()
                                    Surface(
                                        onClick = {
                                            handleReaction(selectedPhoto, emoji)
                                            showReactionPicker = false
                                        },
                                        shape = CircleShape,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("mini_photo_react_emoji_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = emoji, fontSize = 20.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Bottom Action Bar: React · Comment · Report
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniPhotoActionButton(
                            icon = if (hasMyReaction) Icons.Rounded.Favorite else Icons.Rounded.AddReaction,
                            label = if (totalReactions > 0) "React · $totalReactions" else "React",
                            tint = if (hasMyReaction || showReactionPicker) LiveCoral else MaterialTheme.colorScheme.onSurface,
                            containerColor = if (hasMyReaction || showReactionPicker) {
                                LiveCoral.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            borderColor = if (hasMyReaction || showReactionPicker) {
                                LiveCoral.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            },
                            testTag = "mini_photo_action_react",
                            onClick = { showReactionPicker = !showReactionPicker },
                            modifier = Modifier.weight(1f)
                        )

                        MiniPhotoActionButton(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            label = if (commentCount > 0) "Comment · $commentCount" else "Comment",
                            tint = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            testTag = "mini_photo_action_comment",
                            onClick = {
                                showReactionPicker = false
                                showCommentsDialog = true
                            },
                            modifier = Modifier.weight(1f)
                        )

                        if (canReport) {
                            MiniPhotoActionButton(
                                icon = Icons.Rounded.Flag,
                                label = "Report",
                                tint = MaterialTheme.colorScheme.error,
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                                testTag = "mini_photo_action_report",
                                onClick = {
                                    showReactionPicker = false
                                    reportTarget = ReportContentTarget(
                                        post = selectedPhoto,
                                        contentTypeLabel = "Photo"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showCommentsDialog && selectedPhoto != null) {
        val commentsFlow = remember(selectedPhoto.id) { onObservePostComments(selectedPhoto.id) }
        PostCommentsDialog(
            post = selectedPhoto,
            commentsFlow = commentsFlow,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onAuthorClick = { uid ->
                showCommentsDialog = false
                onDismiss()
                onOpenUserProfile(uid)
            },
            onAddComment = { text, onSent ->
                onAddPostComment(selectedPhoto, text) {
                    onSent()
                    refreshSinglePhotoSoon(selectedPhoto.id)
                }
            },
            onReplyComment = { text, replyTo, onSent ->
                onReplyPostComment(selectedPhoto, text, replyTo) {
                    onSent()
                    refreshSinglePhotoSoon(selectedPhoto.id)
                }
            },
            onToggleCommentReaction = { commentId, emoji ->
                onTogglePostCommentReaction(selectedPhoto.id, commentId, emoji)
            },
            onReportComment = { comment ->
                showCommentsDialog = false
                reportTarget = ReportContentTarget(
                    post = selectedPhoto,
                    contentTypeLabel = "Comment",
                    comment = comment
                )
            },
            onEditComment = onEditPostComment?.let { editHandler ->
                { comment, newText, onSaved ->
                    editHandler(selectedPhoto.id, comment, newText, onSaved)
                }
            },
            onDeleteComment = { commentId ->
                onDeletePostComment(selectedPhoto.id, commentId)
                refreshSinglePhotoSoon(selectedPhoto.id)
            },
            onDismiss = { showCommentsDialog = false }
        )
    }

    reactionUsersTarget?.let { (emoji, uids) ->
        val reactors = remember(emoji, uids, directoryByUid, userProfile) {
            resolveReactionReactors(
                userIds = uids,
                currentUserId = currentUserId,
                myProfile = userProfile,
                directoryByUid = directoryByUid
            )
        }
        ReactionUsersDialog(
            emoji = emoji,
            reactors = reactors,
            currentUserId = currentUserId,
            onDismiss = { reactionUsersTarget = null },
            onOpenUserProfile = { uid ->
                reactionUsersTarget = null
                onDismiss()
                onOpenUserProfile(uid)
            }
        )
    }

    reportTarget?.let { targetReport ->
        ReportContentDialog(
            contentTypeLabel = targetReport.contentTypeLabel,
            targetAuthorName = targetReport.targetAuthorName,
            contentPreview = targetReport.contentPreview,
            onDismiss = { reportTarget = null },
            onSubmit = { category, details ->
                onReportContent(
                    targetReport.post,
                    targetReport.contentTypeLabel,
                    category,
                    details,
                    targetReport.comment
                ) {
                    reportTarget = null
                }
            }
        )
    }
}

@Composable
private fun MiniUserPhotoGridTile(
    photo: ProfilePost,
    index: Int,
    onClick: () -> Unit
) {
    val thumbBitmap = rememberBase64ImageBitmap(photo.imageBase64)
    val totalEngagement = remember(photo.likedByUserIds, photo.reactionsByEmoji) {
        photo.likedByUserIds.size + photo.reactionsByEmoji.values.sumOf { it.size }
    }
    val commentCount = photo.commentCount.toInt().coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("mini_photo_tile_${index}_${photo.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap,
                    contentDescription = photo.postDisplayText().ifBlank { "User picture ${index + 1}" },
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
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ViewCountInlineRow(
                        viewCount = photo.viewCount,
                        tint = Color.White,
                        iconSize = 12.dp,
                        fontSize = 11.sp,
                        testTagValue = "mini_photo_tile_views_${photo.id}"
                    )
                    if (totalEngagement > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = LiveCoral,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$totalEngagement",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    if (commentCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$commentCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPhotoActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    containerColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
