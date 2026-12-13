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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.media.ReelVideoHelper
import com.example.ui.components.LocalBadgeOnDarkSurface
import com.example.ui.components.LocalProUserIds
import com.example.ui.components.ProMemberBadge
import com.example.ui.components.ReelCreativeOverlays
import com.example.ui.components.ReelFilterAndBrightnessOverlay
import com.example.ui.components.ReelStudioEditorDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.TopBarSafetyShieldButton
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.reelFilterColorMatrix
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File

private enum class ReelsFeedFilter(val label: String) {
    FOR_YOU("For You"),
    TOP_10("Top 10"),
    SAVED("Saved"),
    MINE("My Reels")
}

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
    var commentsReel by remember { mutableStateOf<Reel?>(null) }
    var editingReel by remember { mutableStateOf<Reel?>(null) }
    var editingReelPhotoFrames by remember { mutableStateOf<List<String>>(emptyList()) }
    var isSavingReelEdit by remember { mutableStateOf(false) }
    var confirmBoostReel by remember { mutableStateOf<Reel?>(null) }
    var confirmDeleteReel by remember { mutableStateOf<Reel?>(null) }
    var reportingReel by remember { mutableStateOf<Reel?>(null) }
    var isMuted by remember { mutableStateOf(false) }

    val dailyLimit = myProfile.dailyReelPostLimit(staffCapabilities.tier)
    val tierLabel = myProfile.reelTierLabel(staffCapabilities.tier)

    LaunchedEffect(initialReelId) {
        if (!initialReelId.isNullOrBlank()) {
            activeFilter = ReelsFeedFilter.FOR_YOU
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (reelsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SnapBlue)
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
                val nowMs = System.currentTimeMillis()
                val visibleAllReels = remember(reelsState.data, blockedUserIds, currentUserId) {
                    reelsState.data.filter { reel ->
                        reel.authorId == currentUserId || reel.authorId !in blockedUserIds
                    }
                }
                val filteredReels = remember(visibleAllReels, activeFilter, currentUserId, nowMs) {
                    when (activeFilter) {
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
                }

                if (filteredReels.isEmpty()) {
                    EmptyReelsPlaceholder(
                        activeFilter = activeFilter,
                        tierLabel = tierLabel,
                        dailyLimit = dailyLimit,
                        onCreateClick = onOpenCreateReel,
                        onShowAllClick = { activeFilter = ReelsFeedFilter.FOR_YOU }
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { filteredReels.size })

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
                        ReelMediaPage(
                            reel = reel,
                            topRank = topRank,
                            isCurrentPage = isCurrentPage,
                            isMuted = isMuted,
                            currentUserId = currentUserId,
                            staffCapabilities = staffCapabilities,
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
                            onEditClick = { editingReel = reel },
                            onBoostClick = { confirmBoostReel = reel },
                            onDeleteClick = { confirmDeleteReel = reel },
                            onReportClick = if (reel.authorId != currentUserId && onReportReel != null) {
                                { reportingReel = reel }
                            } else {
                                null
                            },
                            onAuthorClick = { onOpenUserProfile(reel.authorId) }
                        )
                    }
                }
            }
        }

        // Floating Top Bar overlay with Feed Filter Chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.78f),
                            Color.Black.copy(alpha = 0.36f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Reels",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Swipe up/down · Max 30s · $tierLabel ($dailyLimit/day)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val vox = VoxTheme.colors
                    if (isUploadingReel) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vox.signatureGradientStart.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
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
                    TopBarSafetyShieldButton(
                        badgeCount = safetyBadgeCount,
                        onDarkBackground = true,
                        onClick = onOpenSafety
                    )
                }
            }

            val voxFilter = VoxTheme.colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReelsFeedFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    Surface(
                        onClick = { activeFilter = filter },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) {
                            when (filter) {
                                ReelsFeedFilter.TOP_10 -> ModAmber
                                ReelsFeedFilter.SAVED -> SafetyEmerald
                                else -> voxFilter.signatureGradientStart
                            }
                        } else {
                            Color.Black.copy(alpha = 0.48f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) Color.Transparent else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.testTag("reels_filter_${filter.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (filter == ReelsFeedFilter.TOP_10) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (selected) Color.Black else ModAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (selected && filter == ReelsFeedFilter.TOP_10) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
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
        val vox = com.example.ui.theme.VoxTheme.colors
        val popup = com.example.ui.theme.VoxTheme.popupStyle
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
    tierLabel: String,
    dailyLimit: Int,
    onCreateClick: () -> Unit,
    onShowAllClick: () -> Unit
) {
    val title = when (activeFilter) {
        ReelsFeedFilter.SAVED -> "No Saved Reels Yet"
        ReelsFeedFilter.MINE -> "You Haven't Posted a Reel Yet"
        ReelsFeedFilter.TOP_10 -> "No Top Reels Yet"
        ReelsFeedFilter.FOR_YOU -> "No Reels Yet"
    }
    val subtitle = when (activeFilter) {
        ReelsFeedFilter.SAVED -> "Tap the Bookmark button on any Reel to save it here for quick viewing."
        ReelsFeedFilter.MINE -> "Tap the + button below to record a 30s video, upload a clip, or create a Picture Reel with text & filters. ($tierLabel: $dailyLimit/day)"
        ReelsFeedFilter.TOP_10 -> "Post a Reel or promote your Reel to appear in the Top 10 Reels!"
        ReelsFeedFilter.FOR_YOU -> "Be the first to share a 30-second vertical Reel or Picture Reel! Add text, pictures & filters, or promote to Top 10 Reels."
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
                        imageVector = when (activeFilter) {
                            ReelsFeedFilter.SAVED -> Icons.Rounded.Bookmark
                            ReelsFeedFilter.TOP_10 -> Icons.Rounded.LocalFireDepartment
                            else -> Icons.Rounded.VideoLibrary
                        },
                        contentDescription = null,
                        tint = if (activeFilter == ReelsFeedFilter.TOP_10) ModAmber else SnapBlue,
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
            if (activeFilter == ReelsFeedFilter.SAVED) {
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
    staffCapabilities: StaffCapabilities,
    onToggleMute: () -> Unit,
    onLoadReelChunks: suspend (String) -> Result<List<ReelChunk>>,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onBoostClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: (() -> Unit)? = null,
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
    val canDelete = isMine || staffCapabilities.isStaff
    val isBoosted = reel.isCurrentlyBoosted()
    val proIds = LocalProUserIds.current
    val authorIsPro = reel.authorId in proIds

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
                    .padding(top = 104.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                photoSlideBitmaps.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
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

        // Bottom scrim gradient for crisp contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // Right-side vertical interaction rail (Views, Like, Comment, Save, Share, Sound, Report, Staff Delete)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.testTag("reel_views_count_${reel.id}")
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "${com.example.data.formatCompactViewCount(reel.viewCount)} views",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Text(
                    text = com.example.data.formatCompactViewCount(reel.viewCount),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            ReelActionCircleButton(
                icon = if (likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                label = reel.likedByUserIds.size.toString(),
                tint = if (likedByMe) LiveCoral else Color.White,
                contentDescription = if (likedByMe) "Unlike Reel" else "Like Reel",
                testTag = "reel_like_button_${reel.id}",
                onClick = onLikeClick
            )

            ReelActionCircleButton(
                icon = Icons.Outlined.ChatBubbleOutline,
                label = reel.commentCount.toString(),
                tint = Color.White,
                contentDescription = "Comment on Reel",
                testTag = "reel_comment_button_${reel.id}",
                onClick = onCommentClick
            )

            ReelActionCircleButton(
                icon = if (savedByMe) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                label = if (savedByMe) "Saved" else reel.savedByUserIds.size.toString(),
                tint = if (savedByMe) ModAmber else Color.White,
                contentDescription = if (savedByMe) "Unsave Reel" else "Save Reel",
                testTag = "reel_save_button_${reel.id}",
                onClick = onSaveClick
            )

            ReelActionCircleButton(
                icon = Icons.Rounded.Share,
                label = reel.shareCount.toString(),
                tint = Color.White,
                contentDescription = "Share Reel",
                testTag = "reel_share_button_${reel.id}",
                onClick = onShareClick
            )

            if (!isPhotoReel) {
                ReelActionCircleButton(
                    icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    label = if (isMuted) "Muted" else "Sound",
                    tint = Color.White,
                    contentDescription = if (isMuted) "Unmute Reel" else "Mute Reel",
                    testTag = "reel_mute_button_${reel.id}",
                    onClick = onToggleMute
                )
            }

            if (onReportClick != null && !isMine) {
                ReelActionCircleButton(
                    icon = Icons.Rounded.OutlinedFlag,
                    label = "Report",
                    tint = LiveCoral,
                    contentDescription = "Report Reel",
                    testTag = "reel_report_button_${reel.id}",
                    onClick = onReportClick
                )
            }

            if (canDelete && !isMine) {
                ReelActionCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete",
                    tint = LiveCoral,
                    contentDescription = "Delete Reel",
                    testTag = "reel_delete_button_${reel.id}",
                    onClick = onDeleteClick
                )
            }
        }

        // Bottom-left author, owner controls & caption overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 84.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (topRank != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SnapBlue
                    ) {
                        Text(
                            text = "#$topRank TOP REEL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isBoosted) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ModAmber.copy(alpha = 0.94f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "TOP 10 PROMOTED · ${reel.boostRemainingLabel()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.Black
                            )
                        }
                    }
                }
            }

            // Easy 1-tap owner controls bar (Edit, Promote, Delete)
            if (isMine) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("reel_edit_button_${reel.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Reel",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        onClick = onBoostClick,
                        shape = RoundedCornerShape(999.dp),
                        color = ModAmber.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.8f)),
                        modifier = Modifier.testTag("reel_boost_button_${reel.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Promote Reel to Top 10",
                                tint = ModAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isBoosted) "Promoted" else "Promote",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ModAmber
                            )
                        }
                    }

                    Surface(
                        onClick = onDeleteClick,
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("reel_delete_button_${reel.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Reel",
                                tint = LiveCoral,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onAuthorClick)
                    .padding(vertical = 2.dp)
            ) {
                SpeakingAvatarCircle(
                    displayName = reel.authorName,
                    colorHex = reel.authorColorHex,
                    speakingLevel = 0f,
                    micActive = false,
                    photoBase64 = reel.authorPhotoBase64,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    CompositionLocalProvider(LocalBadgeOnDarkSurface provides true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val tier = reel.authorTierEnum()
                            Text(
                                text = reel.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = usernameColor(
                                    tier = tier,
                                    isPro = authorIsPro,
                                    userId = reel.authorId
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StaffTierBadge(
                                tier = tier,
                                userId = reel.authorId,
                                isProFallback = authorIsPro
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!reel.authorTierEnum().isAdmin()) {
                            Text(
                                text = "@${reel.authorHandle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.White.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (isPhotoReel) {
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
                }
            }

            if (reel.caption.isNotBlank()) {
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReelActionCircleButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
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
