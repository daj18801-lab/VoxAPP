package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Build
import android.util.Base64
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Reel
import com.example.data.ReelChunk
import com.example.data.ReelComment
import com.example.data.ReelEditOptions
import com.example.data.ReportCategory
import com.example.data.StaffCapabilities
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatCompactViewCount
import com.example.media.ReelVideoHelper
import com.example.ui.components.LocalBadgeOnDarkSurface
import com.example.ui.components.LocalProUserIds
import com.example.ui.components.ReelCreativeOverlays
import com.example.ui.components.ReelFilterAndBrightnessOverlay
import com.example.ui.components.ReelStudioEditorDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.reelFilterColorMatrix
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File

private val ReelTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.65f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelsScreen(
    reelsState: UiState<List<Reel>>,
    currentUserId: String,
    myProfile: UserProfile,
    staffCapabilities: StaffCapabilities,
    isUploadingReel: Boolean,
    initialReelId: String? = null,
    onConsumedInitialReelId: () -> Unit = {},
    blockedUserIds: Set<String> = emptySet(),
    followingUserIds: Set<String> = emptySet(),
    onToggleFollowUser: (userId: String, currentlyFollowing: Boolean, displayName: String) -> Unit = { _, _, _ -> },
    onNavigateBack: (() -> Unit)? = null,
    onOpenCreateReel: () -> Unit,
    onLoadReelChunks: suspend (String) -> Result<List<ReelChunk>>,
    onToggleLikeReel: (Reel) -> Unit,
    onToggleSaveReel: (Reel) -> Unit,
    onUpdateReel: (Reel, ReelEditOptions, () -> Unit) -> Unit,
    onBoostReel: (Reel, () -> Unit) -> Unit,
    onDeleteReel: (Reel) -> Unit,
    onObserveReelComments: (String) -> Flow<List<ReelComment>>,
    onAddReelComment: (String, String, () -> Unit) -> Unit,
    onDeleteReelComment: (String, String) -> Unit,
    onIncrementReelShareCount: (String) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenBuyPoints: () -> Unit,
    onReportReel: ((Reel, ReportCategory, String, () -> Unit) -> Unit)? = null,
    safetyBadgeCount: Int = 0,
    onOpenSafety: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeFilter by remember { mutableStateOf(ReelsFeedFilter.FOR_YOU) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showGlobalMenuSheet by remember { mutableStateOf(false) }
    var optionsReel by remember { mutableStateOf<Reel?>(null) }
    var pendingJumpReelId by remember { mutableStateOf<String?>(null) }
    var commentsReel by remember { mutableStateOf<Reel?>(null) }
    var editingReel by remember { mutableStateOf<Reel?>(null) }
    var editingReelPhotoFrames by remember { mutableStateOf<List<String>>(emptyList()) }
    var isSavingReelEdit by remember { mutableStateOf(false) }
    var confirmBoostReel by remember { mutableStateOf<Reel?>(null) }
    var confirmDeleteReel by remember { mutableStateOf<Reel?>(null) }
    var reportingReel by remember { mutableStateOf<Reel?>(null) }
    var isMuted by remember { mutableStateOf(false) }
    var dockedCommentDraft by remember { mutableStateOf("") }

    val dailyLimit = myProfile.dailyReelPostLimit(staffCapabilities.tier)
    val tierLabel = myProfile.reelTierLabel(staffCapabilities.tier)

    BackHandler(enabled = onNavigateBack != null) {
        onNavigateBack?.invoke()
    }

    LaunchedEffect(initialReelId) {
        if (!initialReelId.isNullOrBlank()) {
            activeFilter = ReelsFeedFilter.FOR_YOU
            searchQuery = ""
        }
    }

    LaunchedEffect(editingReel?.id) {
        val target = editingReel
        if (target != null && target.isPhotoReel()) {
            editingReelPhotoFrames = emptyList()
            val chunks = onLoadReelChunks(target.id).getOrNull().orEmpty()
            editingReelPhotoFrames = chunks.sortedBy { it.chunkIndex }.map { it.dataBase64 }
        } else {
            editingReelPhotoFrames = emptyList()
        }
    }

    val nowMs = System.currentTimeMillis()
    val visibleAllReels = remember(reelsState, blockedUserIds, currentUserId) {
        val all = (reelsState as? UiState.Success)?.data.orEmpty()
        all.filter { reel ->
            reel.authorId == currentUserId || reel.authorId !in blockedUserIds
        }
    }
    val filteredReels = remember(visibleAllReels, activeFilter, searchQuery, currentUserId, nowMs) {
        val byFilter = when (activeFilter) {
            ReelsFeedFilter.FOR_YOU -> visibleAllReels.sortedWith(
                compareByDescending<Reel> { it.isCurrentlyBoosted(nowMs) }
                    .thenByDescending { if (it.isCurrentlyBoosted(nowMs)) it.boostedAtMillis else 0L }
                    .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
            )
            ReelsFeedFilter.TOP_10 -> visibleAllReels.sortedWith(
                compareByDescending<Reel> { it.isCurrentlyBoosted(nowMs) }
                    .thenByDescending { if (it.isCurrentlyBoosted(nowMs)) it.boostedAtMillis else 0L }
                    .thenByDescending { it.topReelScore() }
                    .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
            ).take(10)
            ReelsFeedFilter.SAVED -> visibleAllReels.filter { it.isSavedBy(currentUserId) }
            ReelsFeedFilter.MINE -> visibleAllReels.filter { it.authorId == currentUserId }
        }
        val cleanQuery = searchQuery.trim().lowercase()
        if (cleanQuery.isBlank()) {
            byFilter
        } else {
            byFilter.filter { reel ->
                reel.caption.lowercase().contains(cleanQuery) ||
                    reel.authorName.lowercase().contains(cleanQuery) ||
                    reel.authorHandle.lowercase().contains(cleanQuery) ||
                    reel.overlayText.lowercase().contains(cleanQuery)
            }
        }
    }

    val pagerState = rememberPagerState(pageCount = { filteredReels.size })
    val activeReel = if (reelsState is UiState.Success && filteredReels.isNotEmpty()) {
        filteredReels.getOrNull(pagerState.currentPage.coerceIn(0, filteredReels.lastIndex))
    } else {
        null
    }

    LaunchedEffect(activeReel?.id) {
        dockedCommentDraft = ""
    }

    LaunchedEffect(initialReelId, filteredReels) {
        val targetId = initialReelId
        if (!targetId.isNullOrBlank()) {
            val idx = filteredReels.indexOfFirst { it.id == targetId }
            if (idx >= 0) {
                pagerState.scrollToPage(idx)
                onConsumedInitialReelId()
            }
        }
    }

    LaunchedEffect(pendingJumpReelId, filteredReels) {
        val targetId = pendingJumpReelId
        if (!targetId.isNullOrBlank()) {
            val idx = filteredReels.indexOfFirst { it.id == targetId }
            if (idx >= 0) {
                pagerState.scrollToPage(idx)
            }
            pendingJumpReelId = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .imePadding()
    ) {
        // Full-bleed vertical video/photo stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
        ) {
            when (reelsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Loading Reels...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = reelsState.message,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredReels.isEmpty()) {
                        EmptyReelsPlaceholder(
                            activeFilter = activeFilter,
                            searchQuery = searchQuery,
                            tierLabel = tierLabel,
                            dailyLimit = dailyLimit,
                            onCreateClick = onOpenCreateReel,
                            onShowAllClick = {
                                activeFilter = ReelsFeedFilter.FOR_YOU
                                searchQuery = ""
                            }
                        )
                    } else {
                        VerticalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("reels_vertical_pager"),
                            key = { index -> filteredReels.getOrNull(index)?.id ?: index }
                        ) { page ->
                            val reel = filteredReels[page]
                            val isCurrentPage = pagerState.currentPage == page
                            val topRank = if (activeFilter == ReelsFeedFilter.TOP_10) page + 1 else null
                            val isFollowingCreator = reel.authorId in followingUserIds
                            ReelMediaPage(
                                reel = reel,
                                topRank = topRank,
                                isCurrentPage = isCurrentPage,
                                isMuted = isMuted,
                                currentUserId = currentUserId,
                                isFollowingCreator = isFollowingCreator,
                                onToggleFollow = {
                                    onToggleFollowUser(
                                        reel.authorId,
                                        isFollowingCreator,
                                        reel.authorName
                                    )
                                },
                                onToggleMute = { isMuted = !isMuted },
                                onLoadReelChunks = onLoadReelChunks,
                                onLikeClick = { onToggleLikeReel(reel) },
                                onCommentClick = { commentsReel = reel },
                                onSaveClick = { onToggleSaveReel(reel) },
                                onShareClick = {
                                    onIncrementReelShareCount(reel.id)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Watch ${reel.authorName}'s Reel on VOX: ${reel.caption.ifBlank { "Check out this ${reel.formattedDuration()} Reel!" }}"
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Reel"))
                                    }
                                },
                                onMoreOptionsClick = { optionsReel = reel },
                                onAuthorClick = { onOpenUserProfile(reel.authorId) }
                            )
                        }
                    }
                }
            }

            // Clean, minimalist top overlay bar (Back chevron on left; Search & (...) on right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.48f),
                                Color.Black.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (onNavigateBack != null) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("reels_back_button")
                            ) {
                                ShadowedReelIcon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    size = 34.dp
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        // Subtle clearable filter pill only when user switched off default For You or applied search
                        if (activeFilter != ReelsFeedFilter.FOR_YOU || searchQuery.isNotBlank()) {
                            val badgeLabel = buildString {
                                if (activeFilter != ReelsFeedFilter.FOR_YOU) {
                                    append(activeFilter.label)
                                }
                                if (searchQuery.isNotBlank()) {
                                    if (isNotEmpty()) append(" · ")
                                    append("\"${searchQuery.trim().take(16)}\"")
                                }
                            }
                            Surface(
                                onClick = {
                                    activeFilter = ReelsFeedFilter.FOR_YOU
                                    searchQuery = ""
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.52f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("reels_active_filter_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear filter",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (isUploadingReel) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Posting…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { showSearchSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reels_search_button")
                        ) {
                            ShadowedReelIcon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search Reels",
                                tint = Color.White,
                                size = 28.dp
                            )
                        }

                        IconButton(
                            onClick = { showGlobalMenuSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reels_top_more_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.22f),
                                    border = BorderStroke(1.8.dp, Color.White),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreHoriz,
                                            contentDescription = "Reels options and filters",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (safetyBadgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-2).dp)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(LiveCoral)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pure-black docked "Add a comment" bar anchored directly beneath the video stage
        if (activeReel != null) {
            ReelDockedCommentBar(
                activeReel = activeReel,
                draftText = dockedCommentDraft,
                onDraftChange = { dockedCommentDraft = it },
                onSubmitComment = {
                    val trimmed = dockedCommentDraft.trim()
                    if (trimmed.isNotBlank()) {
                        onAddReelComment(activeReel.id, trimmed) {
                            dockedCommentDraft = ""
                        }
                    }
                },
                onOpenCommentsSheet = { commentsReel = activeReel }
            )
        } else {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }

    // Search & Filter Bottom Sheet
    if (showSearchSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        ModalBottomSheet(
            onDismissRequest = { showSearchSheet = false },
            sheetState = sheetState,
            shape = popup.sheetShape,
            containerColor = popup.surfaceColor(vox)
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            ReelsSearchSheetContent(
                searchQuery = searchQuery,
                activeFilter = activeFilter,
                matchingReels = filteredReels,
                onSearchQueryChange = { searchQuery = it },
                onSelectFilter = { activeFilter = it },
                onSelectReel = { selected ->
                    pendingJumpReelId = selected.id
                    showSearchSheet = false
                },
                onClose = { showSearchSheet = false }
            )
        }
    }

    // Global Reels Menu Bottom Sheet (Filters, Create Reel, Mute, Safety)
    if (showGlobalMenuSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        ModalBottomSheet(
            onDismissRequest = { showGlobalMenuSheet = false },
            sheetState = sheetState,
            shape = popup.sheetShape,
            containerColor = popup.surfaceColor(vox)
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            ReelsGlobalMenuSheetContent(
                activeFilter = activeFilter,
                tierLabel = tierLabel,
                dailyLimit = dailyLimit,
                isMuted = isMuted,
                safetyBadgeCount = safetyBadgeCount,
                onSelectFilter = { activeFilter = it },
                onCreateReel = onOpenCreateReel,
                onToggleMute = { isMuted = !isMuted },
                onOpenSafety = onOpenSafety,
                onClose = { showGlobalMenuSheet = false }
            )
        }
    }

    // Per-Reel Options Sheet (Views, Mute, Edit, Promote, Delete, Report)
    val activeOptionsReel = optionsReel
    if (activeOptionsReel != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        val isMine = activeOptionsReel.authorId == currentUserId
        val canDelete = isMine || staffCapabilities.isStaff
        ModalBottomSheet(
            onDismissRequest = { optionsReel = null },
            sheetState = sheetState,
            shape = popup.sheetShape,
            containerColor = popup.surfaceColor(vox)
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            ReelItemOptionsSheetContent(
                reel = activeOptionsReel,
                isMine = isMine,
                canDelete = canDelete,
                isBoosted = activeOptionsReel.isCurrentlyBoosted(),
                isMuted = isMuted,
                onToggleMute = { isMuted = !isMuted },
                onOpenAuthor = { onOpenUserProfile(activeOptionsReel.authorId) },
                onEditClick = { editingReel = activeOptionsReel },
                onBoostClick = { confirmBoostReel = activeOptionsReel },
                onDeleteClick = { confirmDeleteReel = activeOptionsReel },
                onReportClick = if (!isMine && onReportReel != null) {
                    { reportingReel = activeOptionsReel }
                } else {
                    null
                },
                onClose = { optionsReel = null }
            )
        }
    }

    // Edit Own Reel Studio Dialog
    val editTarget = editingReel
    if (editTarget != null) {
        ReelStudioEditorDialog(
            isEditMode = true,
            mediaType = editTarget.mediaType,
            durationSec = editTarget.durationSec,
            previewThumbnailBase64 = editTarget.thumbnailBase64,
            photoSlideFramesBase64 = editingReelPhotoFrames,
            initialOptions = editTarget.toEditOptions(),
            pointsBalance = myProfile.pointsBalance.toInt(),
            isStaff = staffCapabilities.isStaff,
            isSubmitting = isSavingReelEdit,
            onDismiss = {
                if (!isSavingReelEdit) {
                    editingReel = null
                }
            },
            onSubmit = { options, _ ->
                isSavingReelEdit = true
                onUpdateReel(editTarget, options) {
                    isSavingReelEdit = false
                    editingReel = null
                }
            }
        )
    }

    // Confirm Promote to Top 10 Reels Dialog
    val boostTarget = confirmBoostReel
    if (boostTarget != null) {
        val isStaff = staffCapabilities.isStaff
        AlertDialog(
            onDismissRequest = { confirmBoostReel = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = ModAmber,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = { Text("Promote to Top 10 Reels") },
            text = {
                Text(
                    if (isStaff) {
                        "Feature your Reel in Discovery's Top 10 Reels and at the top of the Reels feed for 24 hours? (Free Staff Perk)"
                    } else {
                        "Spend 5 points (\$5) to feature your Reel in Discovery's Top 10 Reels and pin it near the top of the Reels feed for 24 hours?\n\nYour current balance: ${myProfile.pointsBalance} pts."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = boostTarget
                        confirmBoostReel = null
                        onBoostReel(target, onOpenBuyPoints)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.Black),
                    modifier = Modifier.testTag("confirm_boost_reel_button")
                ) {
                    Text(if (isStaff) "Promote Free (Staff)" else "Promote Now (5 pts)")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBoostReel = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Confirm Delete Dialog
    val deleteTarget = confirmDeleteReel
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteReel = null },
            title = { Text("Delete Reel?") },
            text = { Text("This will permanently remove this Reel from the Reels feed and Top 10 Reels.") },
            confirmButton = {
                Button(
                    onClick = {
                        val target = deleteTarget
                        confirmDeleteReel = null
                        onDeleteReel(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral),
                    modifier = Modifier.testTag("confirm_delete_reel_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteReel = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Report Reel Dialog
    val reportTarget = reportingReel
    if (reportTarget != null && onReportReel != null) {
        val reelPreview = remember(reportTarget.id, reportTarget.caption, reportTarget.overlayText) {
            reportTarget.caption.trim()
                .ifBlank { reportTarget.overlayText.trim() }
                .ifBlank {
                    if (reportTarget.isPhotoReel()) "Picture Reel"
                    else "Video Reel (${reportTarget.formattedDuration()})"
                }
                .take(120)
        }
        ReportContentDialog(
            contentTypeLabel = "Reel",
            targetAuthorName = reportTarget.authorName.ifBlank { "Member" },
            contentPreview = reelPreview,
            onDismiss = { reportingReel = null },
            onSubmit = { category, details ->
                val target = reportTarget
                onReportReel(target, category, details) {
                    reportingReel = null
                }
            }
        )
    }

    // Comments Bottom Sheet
    val activeCommentsReel = commentsReel
    if (activeCommentsReel != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val vox = VoxTheme.colors
        val popup = VoxTheme.popupStyle
        ModalBottomSheet(
            onDismissRequest = { commentsReel = null },
            sheetState = sheetState,
            shape = popup.sheetShape,
            containerColor = popup.surfaceColor(vox)
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            ReelCommentsSheetContent(
                reel = activeCommentsReel,
                currentUserId = currentUserId,
                staffCapabilities = staffCapabilities,
                commentsFlow = remember(activeCommentsReel.id) {
                    onObserveReelComments(activeCommentsReel.id)
                },
                onAddComment = { text, onSent ->
                    onAddReelComment(activeCommentsReel.id, text, onSent)
                },
                onDeleteComment = { commentId ->
                    onDeleteReelComment(activeCommentsReel.id, commentId)
                },
                onClose = { commentsReel = null }
            )
        }
    }
}

@Composable
private fun EmptyReelsPlaceholder(
    activeFilter: ReelsFeedFilter,
    searchQuery: String,
    tierLabel: String,
    dailyLimit: Int,
    onCreateClick: () -> Unit,
    onShowAllClick: () -> Unit
) {
    val hasSearch = searchQuery.isNotBlank()
    val title = when {
        hasSearch -> "No Matching Reels"
        activeFilter == ReelsFeedFilter.SAVED -> "No Saved Reels Yet"
        activeFilter == ReelsFeedFilter.MINE -> "You Haven't Posted a Reel Yet"
        activeFilter == ReelsFeedFilter.TOP_10 -> "No Top Reels Yet"
        else -> "No Reels Yet"
    }
    val subtitle = when {
        hasSearch -> "Try a different keyword or clear your search filter to browse all Reels."
        activeFilter == ReelsFeedFilter.SAVED -> "Tap the Bookmark button on any Reel to save it here for quick viewing."
        activeFilter == ReelsFeedFilter.MINE -> "Record a 30s video, upload a clip, or create a Picture Reel with text & filters. ($tierLabel: $dailyLimit/day)"
        activeFilter == ReelsFeedFilter.TOP_10 -> "Post a Reel or promote your Reel to appear in the Top 10 Reels!"
        else -> "Be the first to share a 30-second vertical Reel or Picture Reel with text, pictures & filters."
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A162E), Color(0xFF050A14))
                )
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SnapBlue.copy(alpha = 0.2f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            hasSearch -> Icons.Rounded.Search
                            activeFilter == ReelsFeedFilter.SAVED -> Icons.Rounded.Bookmark
                            activeFilter == ReelsFeedFilter.TOP_10 -> Icons.Rounded.LocalFireDepartment
                            else -> Icons.Rounded.VideoLibrary
                        },
                        contentDescription = null,
                        tint = if (activeFilter == ReelsFeedFilter.TOP_10 && !hasSearch) ModAmber else SnapBlue,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (hasSearch || activeFilter == ReelsFeedFilter.SAVED) {
                Button(
                    onClick = onShowAllClick,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_reels_browse_all_btn")
                ) {
                    Text("Browse All Reels")
                }
            } else {
                Button(
                    onClick = onCreateClick,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_upload_reel_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Reel (Max 30s)")
                }
            }
        }
    }
}

@Composable
private fun ReelMediaPage(
    reel: Reel,
    topRank: Int?,
    isCurrentPage: Boolean,
    isMuted: Boolean,
    currentUserId: String,
    isFollowingCreator: Boolean,
    onToggleFollow: () -> Unit,
    onToggleMute: () -> Unit,
    onLoadReelChunks: suspend (String) -> Result<List<ReelChunk>>,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onMoreOptionsClick: () -> Unit,
    onAuthorClick: () -> Unit
) {
    val context = LocalContext.current
    val isPhotoReel = reel.isPhotoReel()
    var cachedVideoFile by remember(reel.id) { mutableStateOf<File?>(null) }
    var photoSlideBitmaps by remember(reel.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var currentSlideIndex by remember(reel.id) { mutableIntStateOf(0) }
    var loadError by remember(reel.id) { mutableStateOf<String?>(null) }
    var isLoadingMedia by remember(reel.id) { mutableStateOf(true) }
    var userPaused by remember(reel.id) { mutableStateOf(false) }
    var captionExpanded by remember(reel.id) { mutableStateOf(false) }

    val thumbnailBitmap = remember(reel.thumbnailBase64) {
        if (reel.thumbnailBase64.isBlank()) null
        else runCatching {
            val bytes = Base64.decode(reel.thumbnailBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    LaunchedEffect(reel.id, isPhotoReel) {
        isLoadingMedia = true
        loadError = null
        if (isPhotoReel) {
            val chunksResult = onLoadReelChunks(reel.id)
            isLoadingMedia = false
            chunksResult.onSuccess { chunks ->
                val decoded = chunks.sortedBy { it.chunkIndex }.mapNotNull { chunk ->
                    runCatching {
                        val bytes = Base64.decode(chunk.dataBase64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }.getOrNull()
                }
                photoSlideBitmaps = decoded
                if (decoded.isEmpty() && thumbnailBitmap == null) {
                    loadError = "Unable to load Picture Reel."
                }
            }.onFailure { err ->
                loadError = err.message ?: "Unable to load Picture Reel."
            }
        } else {
            val result = ReelVideoHelper.getOrAssembleCachedVideoFile(
                context = context,
                reelId = reel.id,
                loadChunks = { onLoadReelChunks(reel.id) }
            )
            isLoadingMedia = false
            result.onSuccess { file ->
                cachedVideoFile = file
            }.onFailure { err ->
                loadError = err.message ?: "Unable to load video."
            }
        }
    }

    // Record public view count whenever this Reel becomes the active page
    val contentViewRecorder = com.example.ui.components.LocalContentViewRecorder.current
    LaunchedEffect(reel.id, isCurrentPage) {
        if (isCurrentPage && reel.id.isNotBlank()) {
            contentViewRecorder?.recordReelView(reel.id)
        }
    }

    // Reset pause state whenever user swipes away and comes back
    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage) {
            userPaused = false
            currentSlideIndex = 0
        }
    }

    val shouldPlay = isCurrentPage && !userPaused

    // Auto-advance Picture Reel slides while active and unpaused
    LaunchedEffect(isPhotoReel, shouldPlay, photoSlideBitmaps.size, reel.slideDurationSec) {
        if (!isPhotoReel || !shouldPlay || photoSlideBitmaps.size <= 1) return@LaunchedEffect
        val slideMs = reel.slideDurationSec.coerceIn(2, 6) * 1000L
        while (true) {
            delay(slideMs)
            currentSlideIndex = (currentSlideIndex + 1) % photoSlideBitmaps.size
        }
    }

    val likedByMe = reel.isLikedBy(currentUserId)
    val savedByMe = reel.isSavedBy(currentUserId)
    val isMine = reel.authorId == currentUserId
    val isBoosted = reel.isCurrentlyBoosted()
    val proIds = LocalProUserIds.current
    val authorIsPro = reel.authorId in proIds
    val formattedCaption = remember(reel.caption) { buildHashtagCaption(reel.caption) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                userPaused = !userPaused
            }
    ) {
        if (isPhotoReel) {
            val activeSlide = photoSlideBitmaps.getOrNull(
                currentSlideIndex.coerceIn(0, (photoSlideBitmaps.size - 1).coerceAtLeast(0))
            )
            if (activeSlide != null) {
                Image(
                    bitmap = activeSlide.asImageBitmap(),
                    contentDescription = "Picture Reel slide",
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(reelFilterColorMatrix(reel.filterPreset)),
                    modifier = Modifier.fillMaxSize()
                )
            } else if (thumbnailBitmap != null) {
                Image(
                    bitmap = thumbnailBitmap,
                    contentDescription = "Reel preview thumbnail",
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(reelFilterColorMatrix(reel.filterPreset)),
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Cover thumbnail underneath video while buffering
            if (thumbnailBitmap != null) {
                Image(
                    bitmap = thumbnailBitmap,
                    contentDescription = "Reel preview thumbnail",
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(reelFilterColorMatrix(reel.filterPreset)),
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Smooth TextureView + MediaPlayer looping video playback with speed control
            val videoFile = cachedVideoFile
            if (videoFile != null && videoFile.exists()) {
                ReelTextureVideoPlayer(
                    videoFile = videoFile,
                    shouldPlay = shouldPlay,
                    isMuted = isMuted,
                    playbackSpeed = reel.playbackSpeed.coerceIn(0.5f, 2f),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Filter tint & brightness layer
        ReelFilterAndBrightnessOverlay(
            filterPreset = reel.filterPreset,
            brightnessAdjust = reel.brightnessAdjust,
            modifier = Modifier.fillMaxSize()
        )

        // Custom text & picture sticker overlays
        ReelCreativeOverlays(
            overlayText = reel.overlayText,
            overlayTextColorHex = reel.overlayTextColorHex,
            overlayTextBgStyle = reel.overlayTextBgStyle,
            overlayTextPosition = reel.overlayTextPosition,
            overlayTextSizeSp = reel.overlayTextSizeSp,
            overlayImageBase64 = reel.overlayImageBase64,
            overlayImagePosition = reel.overlayImagePosition,
            modifier = Modifier.fillMaxSize()
        )

        // Slide progress bars for multi-photo Picture Reels
        if (isPhotoReel && photoSlideBitmaps.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 58.dp, start = 14.dp, end = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                photoSlideBitmaps.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (idx == currentSlideIndex) Color.White
                                else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }

        // Loading / error / paused overlay
        if (isLoadingMedia) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(14.dp)
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp)
                )
            }
        } else if (loadError != null && cachedVideoFile == null && photoSlideBitmaps.isEmpty()) {
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = loadError ?: "Unable to play Reel",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        } else if (userPaused) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume Reel",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        // Bottom scrim gradient for crisp text & borderless icon contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.82f)
                        )
                    )
                )
        )

        // Right-side borderless floating interaction rail (Like, Comment, Share, Save, More)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReelBorderlessActionButton(
                icon = if (likedByMe) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                label = formatCompactViewCount(reel.likedByUserIds.size.toLong()),
                tint = if (likedByMe) SnapBlue else Color.White,
                contentDescription = if (likedByMe) "Unlike Reel" else "Like Reel",
                testTag = "reel_like_button_${reel.id}",
                onClick = onLikeClick
            )

            ReelBorderlessActionButton(
                icon = Icons.Outlined.ChatBubbleOutline,
                label = formatCompactViewCount(reel.commentCount.toLong()),
                tint = Color.White,
                contentDescription = "Comment on Reel",
                testTag = "reel_comment_button_${reel.id}",
                onClick = onCommentClick
            )

            ReelBorderlessActionButton(
                icon = Icons.AutoMirrored.Rounded.Reply,
                label = formatCompactViewCount(reel.shareCount.toLong()),
                tint = Color.White,
                contentDescription = "Share Reel",
                testTag = "reel_share_button_${reel.id}",
                mirrorHorizontally = true,
                onClick = onShareClick
            )

            ReelBorderlessActionButton(
                icon = if (savedByMe) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                label = formatCompactViewCount(reel.savedByUserIds.size.toLong()),
                tint = if (savedByMe) ModAmber else Color.White,
                contentDescription = if (savedByMe) "Unsave Reel" else "Save Reel",
                testTag = "reel_save_button_${reel.id}",
                onClick = onSaveClick
            )

            IconButton(
                onClick = onMoreOptionsClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("reel_more_options_button_${reel.id}")
            ) {
                ShadowedReelIcon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "More options for this Reel",
                    tint = Color.White,
                    size = 26.dp
                )
            }
        }

        // Bottom-left creator attribution, inline Follow pill, audio row & hashtag caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 72.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (topRank != null || isBoosted) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (topRank != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SnapBlue.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = "#$topRank TOP REEL",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (isBoosted) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ModAmber.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "PROMOTED · ${reel.boostRemainingLabel()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }

            // Creator Avatar + Handle/Name + Globe/Badge + Inline Outlined Follow Pill + Audio Line
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAuthorClick)
                ) {
                    SpeakingAvatarCircle(
                        displayName = reel.authorName,
                        colorHex = reel.authorColorHex,
                        speakingLevel = 0f,
                        micActive = false,
                        photoBase64 = reel.authorPhotoBase64,
                        size = 40.dp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable(onClick = onAuthorClick)
                        ) {
                            val tier = reel.authorTierEnum()
                            val displayLabel = reel.authorHandle.trim()
                                .takeIf { it.isNotBlank() && !tier.isAdmin() }
                                ?: reel.authorName.ifBlank { "Creator" }
                            Text(
                                text = displayLabel,
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    shadow = ReelTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            CompositionLocalProvider(LocalBadgeOnDarkSurface provides true) {
                                if (tier.isStaff() || authorIsPro) {
                                    StaffTierBadge(
                                        tier = tier,
                                        userId = reel.authorId,
                                        isProFallback = authorIsPro
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = "Public Reel",
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        if (!isMine) {
                            Surface(
                                onClick = onToggleFollow,
                                shape = RoundedCornerShape(8.dp),
                                color = if (isFollowingCreator) {
                                    Color.White.copy(alpha = 0.22f)
                                } else {
                                    Color.Black.copy(alpha = 0.24f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isFollowingCreator) {
                                        Color.White.copy(alpha = 0.52f)
                                    } else {
                                        Color.White.copy(alpha = 0.78f)
                                    }
                                ),
                                modifier = Modifier.testTag("reel_follow_button_${reel.id}")
                            ) {
                                Text(
                                    text = if (isFollowingCreator) "Following" else "Follow",
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        shadow = ReelTextShadow
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Audio / Media Subtitle Line (tap to mute/unmute on video reels)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !isPhotoReel, onClick = onToggleMute)
                    ) {
                        Icon(
                            imageVector = when {
                                isPhotoReel -> Icons.Rounded.PhotoLibrary
                                isMuted -> Icons.AutoMirrored.Rounded.VolumeOff
                                else -> Icons.Rounded.MusicNote
                            },
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(13.dp)
                        )
                        val audioLine = when {
                            isPhotoReel -> "Photo Reel  ·  ${reel.authorName}  ·  ${reel.formattedDuration()}"
                            isMuted -> "Muted  ·  Original audio  ·  ${reel.authorName}"
                            else -> "Original audio  ·  ${reel.authorName}"
                        }
                        Text(
                            text = audioLine,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.9f),
                                shadow = ReelTextShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Caption with bold hashtags (tap to expand/collapse)
            if (reel.caption.isNotBlank()) {
                Text(
                    text = formattedCaption,
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        lineHeight = 19.sp,
                        color = Color.White,
                        shadow = ReelTextShadow
                    ),
                    maxLines = if (captionExpanded) 8 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { captionExpanded = !captionExpanded }
                )
            }
        }
    }
}

private fun buildHashtagCaption(caption: String) = buildAnnotatedString {
    val words = caption.split(" ")
    words.forEachIndexed { index, word ->
        if (index > 0) append(" ")
        if (word.startsWith("#") && word.length > 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                append(word)
            }
        } else {
            append(word)
        }
    }
}

@Composable
private fun ShadowedReelIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    size: Dp,
    mirrorHorizontally: Boolean = false
) {
    val mirrorModifier = if (mirrorHorizontally) {
        Modifier.graphicsLayer { scaleX = -1f }
    } else {
        Modifier
    }
    Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.45f),
            modifier = Modifier
                .offset(x = 0.dp, y = 1.5.dp)
                .size(size)
                .then(mirrorModifier)
        )
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(size)
                .then(mirrorModifier)
        )
    }
}

@Composable
private fun ReelBorderlessActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    mirrorHorizontally: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        ShadowedReelIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            size = 30.dp,
            mirrorHorizontally = mirrorHorizontally
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                shadow = ReelTextShadow
            ),
            maxLines = 1
        )
    }
}

/**
 * Native TextureView + MediaPlayer wrapper that clips cleanly inside Compose VerticalPager,
 * loops seamlessly, and respects active-page playback, mute state, and playback speed.
 */
@Composable
private fun ReelTextureVideoPlayer(
    videoFile: File,
    shouldPlay: Boolean,
    isMuted: Boolean,
    playbackSpeed: Float = 1f,
    modifier: Modifier = Modifier
) {
    val playerHolder = remember(videoFile.absolutePath) {
        object {
            var mediaPlayer: MediaPlayer? = null
            var surface: Surface? = null
            var prepared: Boolean = false
            var desiredPlay: Boolean = shouldPlay
            var desiredMute: Boolean = isMuted
            var desiredSpeed: Float = playbackSpeed

            fun applyState() {
                val mp = mediaPlayer ?: return
                if (!prepared) return
                val vol = if (desiredMute) 0f else 1f
                runCatching { mp.setVolume(vol, vol) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    runCatching {
                        val safeSpeed = desiredSpeed.coerceIn(0.5f, 2f)
                        val params = mp.playbackParams
                        if (params.speed != safeSpeed) {
                            params.speed = safeSpeed
                            mp.playbackParams = params
                        }
                    }
                }
                if (desiredPlay) {
                    if (!runCatching { mp.isPlaying }.getOrDefault(false)) {
                        runCatching { mp.start() }
                    }
                } else {
                    if (runCatching { mp.isPlaying }.getOrDefault(false)) {
                        runCatching { mp.pause() }
                    }
                }
            }

            fun release() {
                prepared = false
                mediaPlayer?.let { mp ->
                    runCatching { if (mp.isPlaying) mp.stop() }
                    runCatching { mp.release() }
                }
                mediaPlayer = null
                surface?.let { runCatching { it.release() } }
                surface = null
            }
        }
    }

    LaunchedEffect(shouldPlay, isMuted, playbackSpeed) {
        playerHolder.desiredPlay = shouldPlay
        playerHolder.desiredMute = isMuted
        playerHolder.desiredSpeed = playbackSpeed
        playerHolder.applyState()
    }

    DisposableEffect(videoFile.absolutePath) {
        onDispose {
            playerHolder.release()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                keepScreenOn = shouldPlay
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        keepScreenOn = playerHolder.desiredPlay
                        playerHolder.release()
                        val surf = Surface(st)
                        playerHolder.surface = surf
                        val mp = MediaPlayer()
                        playerHolder.mediaPlayer = mp
                        runCatching {
                            mp.setDataSource(videoFile.absolutePath)
                            mp.setSurface(surf)
                            mp.isLooping = true
                            mp.setOnPreparedListener {
                                playerHolder.prepared = true
                                playerHolder.applyState()
                            }
                            mp.setOnErrorListener { _, _, _ -> true }
                            mp.prepareAsync()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        keepScreenOn = false
                        playerHolder.release()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        },
        update = { view ->
            view.keepScreenOn = shouldPlay
        },
        onRelease = { view ->
            view.keepScreenOn = false
        }
    )
}

@Composable
private fun ReelCommentsSheetContent(
    reel: Reel,
    currentUserId: String,
    staffCapabilities: StaffCapabilities,
    commentsFlow: Flow<List<ReelComment>>,
    onAddComment: (String, () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onClose: () -> Unit
) {
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var commentDraft by remember { mutableStateOf("") }
    val reelCommentVttKey = "${com.example.media.LivePttSessionManager.CUSTOM_VTT_KEY_PREFIX}reel_comment_${reel.id}"
    com.example.ui.components.EnableVolumeDownPttInDialog()
    com.example.ui.components.RegisterVolumeDownVttWindowTarget(
        targetKey = reelCommentVttKey,
        enabled = true,
        onTranscriptReady = { spoken ->
            val combined = if (commentDraft.isBlank()) {
                spoken.trim()
            } else {
                "${commentDraft.trim()} ${spoken.trim()}"
            }.take(400).trim()
            if (combined.isNotEmpty()) {
                onAddComment(combined) { commentDraft = "" }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Comments (${comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close comments")
            }
        }
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))

        if (comments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No comments yet. Start the conversation!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(comments, key = { it.id }) { comment ->
                    val canRemove = comment.authorId == currentUserId ||
                        reel.authorId == currentUserId ||
                        staffCapabilities.isStaff
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        SpeakingAvatarCircle(
                            displayName = comment.authorName,
                            colorHex = comment.authorColorHex,
                            speakingLevel = 0f,
                            micActive = false,
                            size = 34.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = comment.authorName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = usernameColor(
                                        tier = comment.authorTierEnum(),
                                        userId = comment.authorId
                                    )
                                )
                                Text(
                                    text = formatTimestampShort(comment.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = comment.text,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (canRemove) {
                            IconButton(
                                onClick = { onDeleteComment(comment.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete comment",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        com.example.ui.components.InlineVolumeDownVttListeningBar(
            targetKey = reelCommentVttKey,
            destinationLabel = "reel comment",
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = commentDraft,
                onValueChange = { if (it.length <= 400) commentDraft = it },
                placeholder = { Text("Add a comment…") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("reel_comment_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val trimmed = commentDraft.trim()
                    if (trimmed.isNotBlank()) {
                        onAddComment(trimmed) { commentDraft = "" }
                    }
                },
                enabled = commentDraft.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("reel_comment_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send comment",
                    tint = if (commentDraft.isNotBlank()) SnapBlue else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
