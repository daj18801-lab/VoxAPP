package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PostComment
import com.example.data.ProfilePost
import com.example.data.StaffTier
import com.example.ui.theme.LiveCoral
import kotlinx.coroutines.flow.Flow

fun launchSystemPostShare(context: Context, post: ProfilePost) {
    if (post.locked) return
    val body = buildString {
        if (post.authorTierEnum() == StaffTier.ADMIN) {
            append("${post.authorName} on VOX")
        } else {
            append("${post.authorName} (@${post.authorHandle}) on VOX")
        }
        val shareText = post.postDisplayText()
        if (shareText.isNotBlank()) {
            append(":\n\n")
            append(shareText)
        } else if (post.imageBase64.isNotBlank()) {
            append(" shared a photo on VOX!")
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Post by ${post.authorName} on VOX")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share post"))
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun PostCommentsDialog(
    post: ProfilePost,
    commentsFlow: Flow<List<PostComment>>,
    currentUserId: String,
    isStaff: Boolean,
    onAuthorClick: ((String) -> Unit)? = null,
    onAddComment: (text: String, onSent: () -> Unit) -> Unit,
    onReplyComment: ((text: String, replyTo: PostComment, onSent: () -> Unit) -> Unit)? = null,
    onToggleCommentReaction: ((commentId: String, emoji: String) -> Unit)? = null,
    onReportComment: ((PostComment) -> Unit)? = null,
    onEditComment: ((comment: PostComment, newText: String, onSaved: () -> Unit) -> Unit)? = null,
    onDeleteComment: (commentId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val comments by commentsFlow.collectAsState(initial = emptyList())
    var draftText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var replyingToComment by remember { mutableStateOf<PostComment?>(null) }
    var reactionPickerCommentId by remember { mutableStateOf<String?>(null) }
    var longPressCommentTarget by remember { mutableStateOf<PostComment?>(null) }
    var editingCommentTarget by remember { mutableStateOf<PostComment?>(null) }
    val inputFocusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current

    val handleDialogDismiss: () -> Unit = {
        when {
            editingCommentTarget != null -> editingCommentTarget = null
            longPressCommentTarget != null -> longPressCommentTarget = null
            reactionPickerCommentId != null -> reactionPickerCommentId = null
            replyingToComment != null -> replyingToComment = null
            else -> onDismiss()
        }
    }

    Dialog(
        onDismissRequest = handleDialogDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        val commentVttTargetKey = "${com.example.media.LivePttSessionManager.CUSTOM_VTT_KEY_PREFIX}post_comment_${post.id}"
        RegisterVolumeDownVttWindowTarget(
            targetKey = commentVttTargetKey,
            enabled = !isSending && editingCommentTarget == null,
            onTranscriptReady = { spoken ->
                val combined = if (draftText.isBlank()) {
                    spoken.trim()
                } else {
                    "${draftText.trim()} ${spoken.trim()}"
                }.take(500).trim()
                if (combined.isNotEmpty() && !isSending) {
                    isSending = true
                    val currentReply = replyingToComment
                    val onSentDone: () -> Unit = {
                        draftText = ""
                        replyingToComment = null
                        isSending = false
                    }
                    if (currentReply != null && onReplyComment != null) {
                        onReplyComment(combined, currentReply, onSentDone)
                    } else if (currentReply != null) {
                        onAddComment("@${currentReply.authorName} $combined", onSentDone)
                    } else {
                        onAddComment(combined, onSentDone)
                    }
                }
            }
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(min = 320.dp, max = 590.dp)
                .testTag("post_comments_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Comments (${comments.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val livePostAuthorName = resolveLiveDisplayName(post.authorId, post.authorName)
                        val sub = buildString {
                            append(if (post.isStory()) "Story" else "Post")
                            append(" by ")
                            append(livePostAuthorName)
                            if (comments.isNotEmpty()) {
                                append(" · Long-press comment for options")
                            }
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .then(
                                    if (onAuthorClick != null && post.authorId.isNotBlank()) {
                                        Modifier.clickable(
                                            onClickLabel = "View $livePostAuthorName's mini profile"
                                        ) {
                                            onDismiss()
                                            onAuthorClick(post.authorId)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("comments_post_author_${post.id}")
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_comments_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close comments",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))

                if (comments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No comments yet. Be the first to reply!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            val tier = comment.authorTierEnum()
                            val isOwnComment = comment.authorId == currentUserId
                            val canDeleteComment = isOwnComment ||
                                post.authorId == currentUserId ||
                                isStaff
                            val myReaction = comment.userReaction(currentUserId)
                            val reactionCounts = comment.reactionCounts()
                            val isPickerExpanded = reactionPickerCommentId == comment.id

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (replyingToComment?.id == comment.id) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = if (replyingToComment?.id == comment.id) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                } else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (isPickerExpanded) reactionPickerCommentId = null
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            longPressCommentTarget = comment
                                        }
                                    )
                                    .testTag("comment_item_${comment.id}")
                            ) {
                                val liveCommentAuthorName = resolveLiveDisplayName(comment.authorId, comment.authorName)
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        SpeakingAvatarCircle(
                                            displayName = liveCommentAuthorName,
                                            colorHex = comment.authorColorHex,
                                            speakingLevel = 0f,
                                            micActive = false,
                                            size = 34.dp,
                                            photoBase64 = comment.authorPhotoBase64,
                                            userId = comment.authorId,
                                            modifier = Modifier.then(
                                                if (onAuthorClick != null && comment.authorId.isNotBlank()) {
                                                    Modifier.clickable(
                                                        onClickLabel = "View $liveCommentAuthorName's mini profile"
                                                    ) {
                                                        onDismiss()
                                                        onAuthorClick(comment.authorId)
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    modifier = Modifier
                                                        .weight(1f, fill = false)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .then(
                                                            if (onAuthorClick != null && comment.authorId.isNotBlank()) {
                                                                Modifier.clickable(
                                                                    onClickLabel = "View $liveCommentAuthorName's mini profile"
                                                                ) {
                                                                    onDismiss()
                                                                    onAuthorClick(comment.authorId)
                                                                }
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .padding(vertical = 1.dp)
                                                        .testTag("comment_author_name_${comment.id}")
                                                ) {
                                                    Text(
                                                        text = liveCommentAuthorName,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = usernameColor(tier, userId = comment.authorId),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    StaffTierBadge(tier = tier, userId = comment.authorId)
                                                }
                                                Text(
                                                    text = formatPostDateTime(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                if (comment.edited) {
                                                    Text(
                                                        text = "· edited",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        modifier = Modifier.testTag("comment_edited_badge_${comment.id}")
                                                    )
                                                }
                                            }

                                            if (comment.hasReplyTarget()) {
                                                val liveReplyTargetName = resolveLiveDisplayName(
                                                    comment.replyToAuthorId,
                                                    comment.replyToAuthorName.ifBlank { "Member" }
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 4.dp, bottom = 4.dp)
                                                ) {
                                                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                                        Text(
                                                            text = "Replying to $liveReplyTargetName",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .then(
                                                                    if (onAuthorClick != null && comment.replyToAuthorId.isNotBlank()) {
                                                                        Modifier.clickable(
                                                                            onClickLabel = "View $liveReplyTargetName's mini profile"
                                                                        ) {
                                                                            onDismiss()
                                                                            onAuthorClick(comment.replyToAuthorId)
                                                                        }
                                                                    } else {
                                                                        Modifier
                                                                    }
                                                                )
                                                        )
                                                        if (comment.replyToText.isNotBlank()) {
                                                            Text(
                                                                text = comment.replyToText,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                        if (canDeleteComment) {
                                            IconButton(
                                                onClick = { onDeleteComment(comment.id) },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("delete_comment_${comment.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete comment",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Existing reaction chips (1 tap on any chip toggles that emoji)
                                    if (reactionCounts.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        FlowRow(
                                            modifier = Modifier.padding(start = 42.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            reactionCounts.forEach { (emoji, count) ->
                                                val isMine = myReaction == emoji
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isMine) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surface
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isMine) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable(enabled = onToggleCommentReaction != null) {
                                                            onToggleCommentReaction?.invoke(comment.id, emoji)
                                                        }
                                                        .testTag("comment_reaction_chip_${comment.id}_$emoji")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Text(
                                                            text = emoji,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                        Text(
                                                            text = "$count",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = if (isMine) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 1-Tap React + Emoji Picker + 1-Tap Reply Action Row
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 42.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (onToggleCommentReaction != null) {
                                            val quickEmoji = myReaction ?: "❤️"
                                            Surface(
                                                onClick = { onToggleCommentReaction(comment.id, quickEmoji) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (myReaction != null) {
                                                    LiveCoral.copy(alpha = 0.14f)
                                                } else {
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (myReaction != null) LiveCoral.copy(alpha = 0.55f)
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 30.dp)
                                                    .testTag("comment_quick_react_${comment.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (myReaction != null) {
                                                        Text(
                                                            text = myReaction,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                        Text(
                                                            text = "Reacted",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = LiveCoral
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.FavoriteBorder,
                                                            contentDescription = "React to comment",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "React",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            Surface(
                                                onClick = {
                                                    reactionPickerCommentId = if (isPickerExpanded) null else comment.id
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isPickerExpanded) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isPickerExpanded) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 30.dp)
                                                    .testTag("comment_more_reactions_${comment.id}")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AddReaction,
                                                        contentDescription = "Choose reaction emoji",
                                                        tint = if (isPickerExpanded) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Surface(
                                            onClick = {
                                                replyingToComment = comment
                                                reactionPickerCommentId = null
                                                runCatching { inputFocusRequester.requestFocus() }
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (replyingToComment?.id == comment.id) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (replyingToComment?.id == comment.id) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 30.dp)
                                                .testTag("comment_reply_button_${comment.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                                    contentDescription = "Reply to ${comment.authorName}",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Reply",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        if (!isOwnComment && onReportComment != null) {
                                            Spacer(modifier = Modifier.weight(1f))
                                            IconButton(
                                                onClick = { onReportComment(comment) },
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .testTag("report_comment_${comment.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Flag,
                                                    contentDescription = "Report comment",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (isPickerExpanded && onToggleCommentReaction != null) {
                                        var showAllCommentEmojis by remember(comment.id, isPickerExpanded) { mutableStateOf(false) }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = if (showAllCommentEmojis) RoundedCornerShape(16.dp) else RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .padding(start = 42.dp)
                                                .testTag("comment_reaction_picker_${comment.id}")
                                        ) {
                                            if (showAllCommentEmojis) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "React (${ProfilePost.ALLOWED_REACTIONS.size})",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        IconButton(
                                                            onClick = { showAllCommentEmojis = false },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Close,
                                                                contentDescription = "Collapse emojis",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    FlowRow(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(max = 170.dp)
                                                            .verticalScroll(rememberScrollState()),
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        ProfilePost.ALLOWED_REACTIONS.forEach { emoji ->
                                                            val isMine = myReaction == emoji
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = if (isMine) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                                modifier = Modifier
                                                                    .size(34.dp)
                                                                    .clip(CircleShape)
                                                                    .clickable {
                                                                        onToggleCommentReaction(comment.id, emoji)
                                                                        reactionPickerCommentId = null
                                                                    }
                                                                    .testTag("comment_picker_${comment.id}_$emoji")
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Text(
                                                                        text = emoji,
                                                                        style = MaterialTheme.typography.titleMedium
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ProfilePost.QUICK_REACTIONS.forEach { emoji ->
                                                        val isMine = myReaction == emoji
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = if (isMine) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(999.dp))
                                                                .clickable {
                                                                    onToggleCommentReaction(comment.id, emoji)
                                                                    reactionPickerCommentId = null
                                                                }
                                                                .testTag("comment_picker_${comment.id}_$emoji")
                                                        ) {
                                                            Text(
                                                                text = emoji,
                                                                style = MaterialTheme.typography.titleMedium,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .clickable { showAllCommentEmojis = true }
                                                            .testTag("comment_picker_more_${comment.id}")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Add,
                                                                contentDescription = "More reaction emojis",
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                androidx.compose.runtime.LaunchedEffect(isSending) {
                    if (isSending) {
                        kotlinx.coroutines.delay(5_000L)
                        isSending = false
                    }
                }

                replyingToComment?.let { replyTarget ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comment_replying_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Replying to ${replyTarget.authorName}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = replyTarget.text,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { replyingToComment = null },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("clear_reply_target_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancel reply",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                InlineVolumeDownVttListeningBar(
                    targetKey = commentVttTargetKey,
                    destinationLabel = replyingToComment?.let { "reply to ${it.authorName}" } ?: "comment",
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it.take(500) },
                        placeholder = {
                            Text(
                                text = replyingToComment?.let { "Reply to ${it.authorName}…" } ?: "Write a comment…"
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(inputFocusRequester)
                            .testTag("comment_input_field")
                    )
                    Button(
                        onClick = {
                            val clean = draftText.trim()
                            if (clean.isNotEmpty() && !isSending) {
                                isSending = true
                                val currentReply = replyingToComment
                                val onSentDone: () -> Unit = {
                                    draftText = ""
                                    replyingToComment = null
                                    isSending = false
                                }
                                if (currentReply != null && onReplyComment != null) {
                                    onReplyComment(clean, currentReply, onSentDone)
                                } else if (currentReply != null) {
                                    onAddComment("@${currentReply.authorName} $clean", onSentDone)
                                } else {
                                    onAddComment(clean, onSentDone)
                                }
                            }
                        },
                        enabled = draftText.isNotBlank() && !isSending,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("send_comment_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send comment",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    longPressCommentTarget?.let { targetComment ->
        val isOwnTarget = targetComment.authorId == currentUserId
        val canDeleteTarget = isOwnTarget || post.authorId == currentUserId || isStaff
        AlertDialog(
            onDismissRequest = { longPressCommentTarget = null },
            title = {
                Text(
                    text = "Comment Options",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${targetComment.authorName}: \"${targetComment.text.trim().take(100)}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(targetComment.text.trim()))
                            longPressCommentTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("comment_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy comment",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Copy",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    if (isOwnTarget && onEditComment != null) {
                        Button(
                            onClick = {
                                longPressCommentTarget = null
                                editingCommentTarget = targetComment
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("comment_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit comment",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    if (canDeleteTarget) {
                        Button(
                            onClick = {
                                longPressCommentTarget = null
                                onDeleteComment(targetComment.id)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveCoral.copy(alpha = 0.14f),
                                contentColor = LiveCoral
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("comment_delete_option_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete comment",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    if (onReportComment != null) {
                        Button(
                            onClick = {
                                longPressCommentTarget = null
                                onReportComment(targetComment)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("comment_report_option_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = "Report comment",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Report",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressCommentTarget = null }) {
                    Text("Close")
                }
            }
        )
    }

    editingCommentTarget?.let { targetComment ->
        var editDraft by remember(targetComment.id) { mutableStateOf(targetComment.text) }
        var isSaving by remember(targetComment.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isSaving) editingCommentTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Edit Comment",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it.take(500) },
                    label = { Text("Comment") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comment_edit_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSaving = true
                        onEditComment?.invoke(targetComment, editDraft) {
                            isSaving = false
                            editingCommentTarget = null
                        } ?: run {
                            isSaving = false
                            editingCommentTarget = null
                        }
                    },
                    enabled = editDraft.trim().isNotEmpty() && !isSaving,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("comment_save_edit_button")
                ) {
                    Text(if (isSaving) "Saving…" else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingCommentTarget = null },
                    enabled = !isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SharePostDialog(
    post: ProfilePost,
    onRepostToFeed: (note: String, onShared: () -> Unit) -> Unit,
    onRecordExternalShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var shareNote by remember { mutableStateOf("") }
    var isSharing by remember { mutableStateOf(false) }

    if (post.locked) {
        onDismiss()
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Share ${resolveLiveDisplayName(post.authorId, post.authorName)}'s Post",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Repost this update to your Profile & Discovery feed or share it to another app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = shareNote,
                    onValueChange = { shareNote = it.take(280) },
                    placeholder = { Text("Add an optional thought…") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_post_note_input")
                )
                Button(
                    onClick = {
                        if (!isSharing) {
                            isSharing = true
                            onRepostToFeed(shareNote) {
                                isSharing = false
                                onDismiss()
                            }
                        }
                    },
                    enabled = !isSharing,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_repost_to_feed_button")
                ) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share to My Profile & Discovery")
                }
                OutlinedButton(
                    onClick = {
                        onRecordExternalShare()
                        launchSystemPostShare(context, post)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_external_apps_button")
                ) {
                    Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Outside VOX")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
