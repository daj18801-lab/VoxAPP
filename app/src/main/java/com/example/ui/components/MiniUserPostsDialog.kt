package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Target payload for opening the floating Mini User Posts window (last 10 posts)
 * from any user's mini profile sheet without navigating away from the active screen.
 */
data class MiniUserPostsTarget(
    val userId: String,
    val displayName: String,
    val colorHex: String = "#0088FF",
    val photoBase64: String = "",
    val tier: StaffTier = StaffTier.USER,
    val initialPosts: List<ProfilePost> = emptyList(),
    val initialSelectedPostId: String? = null
)

@Stable
fun interface MiniUserPostsController {
    fun openUserPosts(target: MiniUserPostsTarget)
}

val LocalMiniUserPostsController = compositionLocalOf<MiniUserPostsController?> { null }

/**
 * Compact floating mini window displaying a user's last 10 posts.
 * Clicking any post loads it right inside the same window with instant Like, Comment, and Share
 * actions so tasks can be completed rapidly without leaving the current screen.
 */
@Composable
fun MiniUserPostsDialog(
    target: MiniUserPostsTarget,
    livePostsPool: List<ProfilePost>,
    currentUserId: String,
    userProfile: UserProfile?,
    directoryEntries: List<DirectoryEntry>,
    staffCapabilities: StaffCapabilities,
    isProcessingWallet: Boolean,
    onLoadUserPosts: suspend (String) -> List<ProfilePost>,
    onFetchPostById: suspend (String) -> ProfilePost?,
    onOpenUserProfile: (String) -> Unit,
    onToggleLikePost: (ProfilePost) -> Unit,
    onTogglePostReaction: (ProfilePost, String) -> Unit,
    onObservePostComments: (String) -> Flow<List<PostComment>>,
    onAddPostComment: (ProfilePost, String, () -> Unit) -> Unit,
    onReplyPostComment: (ProfilePost, String, PostComment, () -> Unit) -> Unit,
    onTogglePostCommentReaction: (String, String, String) -> Unit,
    onEditPostComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    onDeletePostComment: (String, String) -> Unit,
    onEditPost: (ProfilePost, String, String?, () -> Unit) -> Unit,
    onDeletePost: (ProfilePost) -> Unit,
    onSharePostToFeed: (ProfilePost, String, () -> Unit) -> Unit,
    onExternalSharePost: (ProfilePost) -> Unit,
    onBoostPost: (ProfilePost, () -> Unit) -> Unit,
    onOpenBuyPoints: () -> Unit,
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
    val resolvedAuthorPhoto = remember(target.userId, target.photoBase64, userProfile?.photoBase64, directoryByUid, isDisguisedAdminTarget) {
        when {
            isDisguisedAdminTarget -> ""
            target.userId == currentUserId && userProfile != null -> userProfile.photoBase64
            !directoryByUid[target.userId]?.effectivePhotoBase64().isNullOrBlank() -> directoryByUid[target.userId]?.effectivePhotoBase64().orEmpty()
            else -> target.photoBase64
        }
    }

    var fetchedPosts by remember(target.userId, isDisguisedAdminTarget) {
        mutableStateOf(
            if (isDisguisedAdminTarget) {
                emptyList()
            } else {
                target.initialPosts
                    .filter { it.authorId == target.userId && !it.isStory() }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .take(10)
            }
        )
    }
    var isLoadingPosts by remember(target.userId, isDisguisedAdminTarget) { mutableStateOf(!isDisguisedAdminTarget) }
    var deletedPostIds by remember(target.userId) { mutableStateOf<Set<String>>(emptySet()) }
    var selectedPostId by remember(target.userId) { mutableStateOf(if (isDisguisedAdminTarget) null else target.initialSelectedPostId) }

    var showCommentsDialog by remember(selectedPostId) { mutableStateOf(false) }
    var sharePostTarget by remember(selectedPostId) { mutableStateOf<ProfilePost?>(null) }
    var editingPost by remember(selectedPostId) { mutableStateOf<ProfilePost?>(null) }
    var reactionUsersTarget by remember(selectedPostId) { mutableStateOf<Pair<String, List<String>>?>(null) }
    var reportTarget by remember(selectedPostId) { mutableStateOf<ReportContentTarget?>(null) }
    var showNeedPointsDialog by remember(selectedPostId) { mutableStateOf(false) }

    val profileViewRecorder = LocalProfileViewRecorder.current
    LaunchedEffect(target.userId, currentUserId, profileViewRecorder) {
        if (target.userId.isNotBlank() && target.userId != currentUserId) {
            profileViewRecorder?.recordProfileView(target.userId)
        }
    }

    LaunchedEffect(target.userId, isDisguisedAdminTarget) {
        if (isDisguisedAdminTarget) {
            fetchedPosts = emptyList()
            isLoadingPosts = false
            return@LaunchedEffect
        }
        isLoadingPosts = true
        val remote = runCatching { onLoadUserPosts(target.userId) }.getOrDefault(emptyList())
        if (remote.isNotEmpty()) {
            fetchedPosts = remote
                .filter { it.authorId == target.userId && !it.isStory() }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .take(10)
        }
        isLoadingPosts = false
    }

    // Merge fetched posts with live Firestore pool so likes/comments/shares reflect immediately
    val liveById = remember(livePostsPool) { livePostsPool.associateBy { it.id } }
    val displayPosts = remember(fetchedPosts, livePostsPool, deletedPostIds, target.userId, isDisguisedAdminTarget) {
        if (isDisguisedAdminTarget) return@remember emptyList()
        val mergedById = linkedMapOf<String, ProfilePost>()
        fetchedPosts.forEach { p ->
            if (p.id !in deletedPostIds) {
                mergedById[p.id] = liveById[p.id] ?: p
            }
        }
        livePostsPool
            .filter { it.authorId == target.userId && !it.isStory() && it.id !in deletedPostIds }
            .forEach { p ->
                mergedById[p.id] = p
            }
        mergedById.values
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(10)
    }

    val selectedIndex = remember(selectedPostId, displayPosts) {
        selectedPostId?.let { id -> displayPosts.indexOfFirst { it.id == id } } ?: -1
    }
    val selectedPost = if (selectedIndex in displayPosts.indices) displayPosts[selectedIndex] else null

    fun refreshSinglePostSoon(postId: String) {
        scope.launch {
            delay(350L)
            val refreshed = runCatching { onFetchPostById(postId) }.getOrNull() ?: return@launch
            fetchedPosts = if (fetchedPosts.any { it.id == refreshed.id }) {
                fetchedPosts.map { if (it.id == refreshed.id) refreshed else it }
            } else {
                (listOf(refreshed) + fetchedPosts)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .take(10)
            }
        }
    }

    fun handleFastLike(post: ProfilePost) {
        // Optimistic local update for instant heart feedback
        if (currentUserId.isNotBlank()) {
            val currentlyLiked = currentUserId in post.likedByUserIds
            val nextLikes = if (currentlyLiked) {
                post.likedByUserIds.filterNot { it == currentUserId }
            } else {
                post.likedByUserIds + currentUserId
            }
            val updated = post.copy(likedByUserIds = nextLikes)
            fetchedPosts = if (fetchedPosts.any { it.id == post.id }) {
                fetchedPosts.map { if (it.id == post.id) updated else it }
            } else {
                listOf(updated) + fetchedPosts
            }
        }
        onToggleLikePost(post)
        if (!liveById.containsKey(post.id)) {
            refreshSinglePostSoon(post.id)
        }
    }

    fun handleReaction(post: ProfilePost, emoji: String) {
        onTogglePostReaction(post, emoji)
        if (!liveById.containsKey(post.id)) {
            refreshSinglePostSoon(post.id)
        }
    }

    Dialog(
        onDismissRequest = {
            if (selectedPost != null) {
                selectedPostId = null
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        BackHandler(enabled = selectedPost != null) {
            selectedPostId = null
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
                .widthIn(max = 540.dp)
                .heightIn(max = 680.dp)
                .testTag("mini_user_posts_dialog")
        ) {
            VoxLayoutAccentFrame {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: either List Header or Selected Post Header with Back arrow
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = if (selectedPost != null) 6.dp else 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedPost != null) {
                        IconButton(
                            onClick = { selectedPostId = null },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mini_posts_back_to_list")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to ${target.displayName}'s posts",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        SpeakingAvatarCircle(
                            displayName = target.displayName,
                            colorHex = target.colorHex,
                            speakingLevel = 0f,
                            micActive = false,
                            size = 34.dp,
                            photoBase64 = resolvedAuthorPhoto,
                            userId = target.userId
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedPost != null) {
                                "${target.displayName}'s Post"
                            } else {
                                "${target.displayName}'s Posts"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (selectedPost != null) {
                                "Post ${selectedIndex + 1} of ${displayPosts.size} · Tap Back for list"
                            } else if (isLoadingPosts && displayPosts.isEmpty()) {
                                "Loading last 10 posts…"
                            } else {
                                "Last ${displayPosts.size} ${if (displayPosts.size == 1) "post" else "posts"} · Tap any post to open"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mini_posts_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close posts window",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (selectedPost == null) {
                    // VIEW 1: Scrollable list of the user's last 10 posts
                    when {
                        isLoadingPosts && displayPosts.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "Loading recent posts…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        displayPosts.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 38.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Article,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No posts yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${target.displayName} hasn't shared any posts yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(
                                    items = displayPosts,
                                    key = { _, post -> "mini_post_${post.id}" }
                                ) { idx, post ->
                                    MiniUserPostRowCard(
                                        post = post,
                                        index = idx,
                                        isLikedByMe = currentUserId in post.likedByUserIds,
                                        onClick = { selectedPostId = post.id }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // VIEW 2: Loaded post detail right inside the mini window + quick Like / Comment / Share bar
                    val isLikedByMe = currentUserId in selectedPost.likedByUserIds
                    val totalLikes = selectedPost.likedByUserIds.size
                    val commentCount = selectedPost.commentCount.toInt().coerceAtLeast(0)
                    val shareCount = selectedPost.shareCount.toInt().coerceAtLeast(0)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        ProfilePostCard(
                            post = selectedPost,
                            currentUserId = currentUserId,
                            canDelete = selectedPost.authorId == currentUserId || staffCapabilities.isAdmin,
                            latestAuthorPhotoBase64 = resolvedAuthorPhoto,
                            viewerIsAdultVerified = userProfile?.isAdult18Plus() == true,
                            isProcessingUnlock = isProcessingWallet,
                            onAuthorClick = if (selectedPost.authorId.isNotBlank()) {
                                {
                                    onDismiss()
                                    onOpenUserProfile(selectedPost.authorId)
                                }
                            } else null,
                            onOriginalAuthorClick = { uid ->
                                onDismiss()
                                onOpenUserProfile(uid)
                            },
                            onBoostPost = if (selectedPost.authorId == currentUserId) {
                                { onBoostPost(selectedPost) { showNeedPointsDialog = true } }
                            } else null,
                            onOpenComments = { showCommentsDialog = true },
                            onSharePost = { sharePostTarget = selectedPost },
                            onToggleReaction = { emoji -> handleReaction(selectedPost, emoji) },
                            onLongPressReaction = { emoji, uids -> reactionUsersTarget = emoji to uids },
                            isStaffFreePerks = staffCapabilities.isStaff,
                            onToggleLike = { handleFastLike(selectedPost) },
                            canEdit = selectedPost.authorId == currentUserId,
                            onEdit = { editingPost = selectedPost },
                            onDelete = {
                                deletedPostIds = deletedPostIds + selectedPost.id
                                onDeletePost(selectedPost)
                                selectedPostId = null
                            },
                            onReportPost = if (selectedPost.authorId != currentUserId) {
                                { reported ->
                                    reportTarget = ReportContentTarget(
                                        post = reported,
                                        contentTypeLabel = "Post"
                                    )
                                }
                            } else null,
                            onReportPhoto = if (selectedPost.authorId != currentUserId) {
                                { reported ->
                                    reportTarget = ReportContentTarget(
                                        post = reported,
                                        contentTypeLabel = "Photo"
                                    )
                                }
                            } else null
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Fast 1-Tap Bottom Bar: Like · Comment · Share
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniPostQuickActionButton(
                            icon = if (isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            label = if (totalLikes > 0) "Like · $totalLikes" else "Like",
                            tint = if (isLikedByMe) LiveCoral else MaterialTheme.colorScheme.onSurface,
                            containerColor = if (isLikedByMe) {
                                LiveCoral.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            borderColor = if (isLikedByMe) {
                                LiveCoral.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            },
                            testTag = "mini_post_detail_like_button",
                            onClick = { handleFastLike(selectedPost) },
                            modifier = Modifier.weight(1f)
                        )
                        MiniPostQuickActionButton(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            label = if (commentCount > 0) "Comment · $commentCount" else "Comment",
                            tint = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            testTag = "mini_post_detail_comment_button",
                            onClick = { showCommentsDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        MiniPostQuickActionButton(
                            icon = Icons.Rounded.Share,
                            label = if (shareCount > 0) "Share · $shareCount" else "Share",
                            tint = MaterialTheme.colorScheme.onSurface,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            testTag = "mini_post_detail_share_button",
                            onClick = { sharePostTarget = selectedPost },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            }
        }
    }

    if (showCommentsDialog && selectedPost != null) {
        val commentsFlow = remember(selectedPost.id) { onObservePostComments(selectedPost.id) }
        PostCommentsDialog(
            post = selectedPost,
            commentsFlow = commentsFlow,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onAuthorClick = { uid ->
                showCommentsDialog = false
                onDismiss()
                onOpenUserProfile(uid)
            },
            onAddComment = { text, onSent ->
                onAddPostComment(selectedPost, text) {
                    onSent()
                    refreshSinglePostSoon(selectedPost.id)
                }
            },
            onReplyComment = { text, replyTo, onSent ->
                onReplyPostComment(selectedPost, text, replyTo) {
                    onSent()
                    refreshSinglePostSoon(selectedPost.id)
                }
            },
            onToggleCommentReaction = { commentId, emoji ->
                onTogglePostCommentReaction(selectedPost.id, commentId, emoji)
            },
            onReportComment = { comment ->
                showCommentsDialog = false
                reportTarget = ReportContentTarget(
                    post = selectedPost,
                    contentTypeLabel = "Comment",
                    comment = comment
                )
            },
            onEditComment = onEditPostComment?.let { editHandler ->
                { comment, newText, onSaved ->
                    editHandler(selectedPost.id, comment, newText, onSaved)
                }
            },
            onDeleteComment = { commentId ->
                onDeletePostComment(selectedPost.id, commentId)
                refreshSinglePostSoon(selectedPost.id)
            },
            onDismiss = { showCommentsDialog = false }
        )
    }

    sharePostTarget?.let { targetSharePost ->
        SharePostDialog(
            post = targetSharePost,
            onRepostToFeed = { note, onShared ->
                onSharePostToFeed(targetSharePost, note) {
                    onShared()
                    refreshSinglePostSoon(targetSharePost.id)
                }
            },
            onRecordExternalShare = {
                onExternalSharePost(targetSharePost)
                refreshSinglePostSoon(targetSharePost.id)
            },
            onDismiss = { sharePostTarget = null }
        )
    }

    editingPost?.let { postToEdit ->
        EditProfilePostDialog(
            post = postToEdit,
            onSave = { newText, newImageBase64 ->
                onEditPost(postToEdit, newText, newImageBase64) {
                    editingPost = null
                    refreshSinglePostSoon(postToEdit.id)
                }
            },
            onDelete = {
                deletedPostIds = deletedPostIds + postToEdit.id
                onDeletePost(postToEdit)
                editingPost = null
                selectedPostId = null
            },
            onDismiss = { editingPost = null }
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

    if (showNeedPointsDialog) {
        AlertDialog(
            onDismissRequest = { showNeedPointsDialog = false },
            title = { Text("Need More Points") },
            text = { Text("You need 5 points to boost this post to the top of Discovery for 24 hours.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNeedPointsDialog = false
                        onDismiss()
                        onOpenBuyPoints()
                    }
                ) {
                    Text("Buy Points")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNeedPointsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MiniUserPostRowCard(
    post: ProfilePost,
    index: Int,
    isLikedByMe: Boolean,
    onClick: () -> Unit
) {
    val postDisplayText = remember(post.text) { post.postDisplayText() }
    val postBgColor = remember(post.text) { parsePostStyleColorOrNull(post.postBackgroundColorHex()) }
    val postTextColor = remember(post.text) { parsePostStyleColorOrNull(post.postTextColorHex()) }
    val postThumbBitmap = rememberBase64ImageBitmap(post.imageBase64)
    val totalEngagement = remember(post.likedByUserIds, post.reactionsByEmoji) {
        post.likedByUserIds.size + post.reactionsByEmoji.values.sumOf { it.size }
    }
    val primaryTextColor = if (postBgColor != null) {
        postTextColor ?: contrastTextColorForBg(postBgColor)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = if (postBgColor != null) {
        primaryTextColor.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = postBgColor ?: MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (postBgColor != null) {
                postBgColor.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("mini_post_row_${index}_${post.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (post.sharedFromAuthorName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = secondaryTextColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Shared from ${post.sharedFromAuthorName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = when {
                        postDisplayText.isNotBlank() -> postDisplayText
                        postThumbBitmap != null -> "Shared a photo post"
                        else -> "Post update"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (postBgColor != null) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = primaryTextColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatPostDateTime(post.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (totalEngagement > 0 || isLikedByMe) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isLikedByMe && postBgColor == null) LiveCoral else secondaryTextColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$totalEngagement",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor
                            )
                        }
                    }
                    if (post.commentCount > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = secondaryTextColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${post.commentCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor
                            )
                        }
                    }
                    if (post.shareCount > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = secondaryTextColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${post.shareCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor
                            )
                        }
                    }
                }
            }

            if (postThumbBitmap != null) {
                Image(
                    bitmap = postThumbBitmap,
                    contentDescription = "Post thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open post",
                tint = secondaryTextColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MiniPostQuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
