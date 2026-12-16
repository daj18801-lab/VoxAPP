package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.data.UserProfile
import com.example.ui.theme.VoxTheme
import kotlinx.coroutines.flow.Flow

@Composable
fun NotificationPostViewerDialog(
    post: ProfilePost,
    currentUserId: String,
    userProfile: UserProfile?,
    directoryEntries: List<DirectoryEntry>,
    staffCapabilities: StaffCapabilities,
    isProcessingWallet: Boolean,
    initialOpenComments: Boolean,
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
    var showCommentsDialog by remember(post.id) { mutableStateOf(false) }
    var editingPost by remember(post.id) { mutableStateOf<ProfilePost?>(null) }
    var sharePostTarget by remember(post.id) { mutableStateOf<ProfilePost?>(null) }
    var reactionUsersTarget by remember(post.id) { mutableStateOf<Pair<String, List<String>>?>(null) }
    var reportTarget by remember(post.id) { mutableStateOf<ReportContentTarget?>(null) }
    var showNeedPointsDialog by remember(post.id) { mutableStateOf(false) }

    LaunchedEffect(post.id, initialOpenComments) {
        if (initialOpenComments) {
            showCommentsDialog = true
        }
    }

    val directoryByUid = remember(directoryEntries) {
        directoryEntries.associateBy { it.userId }
    }
    val authorEntry = remember(post.authorId, directoryByUid) {
        if (post.authorId.isNotBlank()) directoryByUid[post.authorId] else null
    }
    val resolvedPost = remember(post, authorEntry, userProfile, currentUserId) {
        val ownProfile = if (post.authorId == currentUserId) userProfile else null
        val resolvedName = post.authorName.ifBlank {
            authorEntry?.effectiveDisplayName()?.ifBlank { authorEntry.displayName }
                ?: ownProfile?.effectiveDisplayName()?.ifBlank { ownProfile.displayName }
                ?: "Member"
        }
        val resolvedHandle = post.authorHandle.ifBlank {
            authorEntry?.effectiveHandle()?.ifBlank { authorEntry.handle }
                ?: ownProfile?.handle
                ?: ""
        }
        val resolvedColor = post.authorColorHex.ifBlank {
            authorEntry?.avatarColorHex?.ifBlank { "#0088FF" }
                ?: ownProfile?.avatarColorHex?.ifBlank { "#0088FF" }
                ?: "#0088FF"
        }
        val resolvedPhoto = post.authorPhotoBase64.ifBlank {
            ownProfile?.photoBase64
                ?: authorEntry?.photoBase64
                ?: ""
        }
        post.copy(
            authorName = resolvedName,
            authorHandle = resolvedHandle,
            authorColorHex = resolvedColor,
            authorPhotoBase64 = resolvedPhoto
        )
    }
    val latestAuthorPhoto = remember(resolvedPost.authorId, userProfile?.photoBase64, authorEntry) {
        if (resolvedPost.authorId == currentUserId && userProfile != null) {
            userProfile.photoBase64.ifBlank { resolvedPost.authorPhotoBase64 }
        } else {
            authorEntry?.photoBase64?.ifBlank { resolvedPost.authorPhotoBase64 } ?: resolvedPost.authorPhotoBase64
        }
    }
    val isPicturePost = resolvedPost.imageBase64.isNotBlank()
    val headerTitle = when {
        initialOpenComments && isPicturePost -> "Comment on Picture"
        initialOpenComments -> "Comment on Post"
        isPicturePost -> "Picture"
        else -> "Post"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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
                .heightIn(max = 720.dp)
                .testTag("notification_post_viewer_dialog")
        ) {
            VoxLayoutAccentFrame {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isPicturePost) {
                                "Tap the picture to view full screen"
                            } else {
                                "Tap Comment or Heart to reply"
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
                            .testTag("close_notification_post_viewer")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close post viewer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    ProfilePostCard(
                        post = resolvedPost,
                        currentUserId = currentUserId,
                        canDelete = resolvedPost.authorId == currentUserId || staffCapabilities.isStaff,
                        latestAuthorPhotoBase64 = latestAuthorPhoto,
                        isUnlocked = true,
                        viewerIsAdultVerified = userProfile?.isAdult18Plus() == true,
                        isProcessingUnlock = isProcessingWallet,
                        onAuthorClick = if (resolvedPost.authorId.isNotBlank()) {
                            {
                                onDismiss()
                                onOpenUserProfile(resolvedPost.authorId)
                            }
                        } else null,
                        onOriginalAuthorClick = { uid ->
                            if (uid.isNotBlank()) {
                                onDismiss()
                                onOpenUserProfile(uid)
                            }
                        },
                        onBoostPost = if (resolvedPost.authorId == currentUserId) {
                            { onBoostPost(resolvedPost) { showNeedPointsDialog = true } }
                        } else null,
                        onOpenComments = { showCommentsDialog = true },
                        onSharePost = { sharePostTarget = resolvedPost },
                        onToggleReaction = { emoji -> onTogglePostReaction(resolvedPost, emoji) },
                        onLongPressReaction = { emoji, uids -> reactionUsersTarget = emoji to uids },
                        isStaffFreePerks = staffCapabilities.isStaff,
                        onToggleLike = { onToggleLikePost(resolvedPost) },
                        canEdit = resolvedPost.authorId == currentUserId,
                        onEdit = { editingPost = resolvedPost },
                        onDelete = {
                            onDeletePost(resolvedPost)
                            onDismiss()
                        },
                        onReportPost = { target ->
                            reportTarget = ReportContentTarget(
                                post = target,
                                contentTypeLabel = "Post"
                            )
                        },
                        onReportPhoto = { target ->
                            reportTarget = ReportContentTarget(
                                post = target,
                                contentTypeLabel = "Photo"
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            }
        }
    }

    if (showCommentsDialog) {
        val commentsFlow = remember(resolvedPost.id) { onObservePostComments(resolvedPost.id) }
        PostCommentsDialog(
            post = resolvedPost,
            commentsFlow = commentsFlow,
            currentUserId = currentUserId,
            isStaff = staffCapabilities.isStaff,
            onAuthorClick = { uid ->
                showCommentsDialog = false
                onDismiss()
                onOpenUserProfile(uid)
            },
            onAddComment = { text, onSent ->
                onAddPostComment(post, text, onSent)
            },
            onReplyComment = { text, replyTo, onSent ->
                onReplyPostComment(post, text, replyTo, onSent)
            },
            onToggleCommentReaction = { commentId, emoji ->
                onTogglePostCommentReaction(post.id, commentId, emoji)
            },
            onReportComment = { comment ->
                showCommentsDialog = false
                reportTarget = ReportContentTarget(
                    post = post,
                    contentTypeLabel = "Comment",
                    comment = comment
                )
            },
            onEditComment = onEditPostComment?.let { editHandler ->
                { comment, newText, onSaved ->
                    editHandler(post.id, comment, newText, onSaved)
                }
            },
            onDeleteComment = { commentId ->
                onDeletePostComment(post.id, commentId)
            },
            onDismiss = { showCommentsDialog = false }
        )
    }

    editingPost?.let { postToEdit ->
        EditProfilePostDialog(
            post = postToEdit,
            onSave = { newText, newImageBase64 ->
                onEditPost(postToEdit, newText, newImageBase64) {
                    editingPost = null
                }
            },
            onDelete = {
                editingPost = null
                onDeletePost(postToEdit)
                onDismiss()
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

    sharePostTarget?.let { target ->
        SharePostDialog(
            post = target,
            onRepostToFeed = { note, onShared ->
                onSharePostToFeed(target, note, onShared)
            },
            onRecordExternalShare = {
                onExternalSharePost(target)
            },
            onDismiss = { sharePostTarget = null }
        )
    }

    reportTarget?.let { target ->
        ReportContentDialog(
            contentTypeLabel = target.contentTypeLabel,
            targetAuthorName = target.targetAuthorName,
            contentPreview = target.contentPreview,
            onDismiss = { reportTarget = null },
            onSubmit = { category, details ->
                onReportContent(
                    target.post,
                    target.contentTypeLabel,
                    category,
                    details,
                    target.comment
                ) {
                    reportTarget = null
                }
            }
        )
    }

    if (showNeedPointsDialog) {
        AlertDialog(
            onDismissRequest = { showNeedPointsDialog = false },
            title = { Text("Need Points to Boost") },
            text = { Text("Boosting a post to the top of Discovery costs 5 points. Open Buy Points to top up?") },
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
