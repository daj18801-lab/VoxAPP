package com.example.ui.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DirectoryEntry
import com.example.data.ProfilePost
import com.example.data.Reel
import com.example.data.StaffTier
import com.example.data.SupportTicketStatus
import com.example.ui.components.DiscoveryPhotoPostDialog
import com.example.ui.components.DiscoveryPhotoPreviewDialog
import com.example.ui.components.EditProfilePostDialog
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.LocalDisguisedAdminUserIds
import com.example.ui.components.LocalEffectiveStaffTiersByUserId
import com.example.ui.components.PostCommentsDialog
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.PromoteOwnReelPickerDialog
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.QuickCreatePostSheet
import com.example.ui.components.ReactionUsersDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportContentTarget
import com.example.ui.components.SharePostDialog
import com.example.ui.components.resolveReactionReactors
import com.example.ui.theme.ModAmber

private fun isDiscoveryStaffPost(
    post: ProfilePost,
    directoryByUid: Map<String, DirectoryEntry>,
    effectiveStaffTiers: Map<String, StaffTier>,
    disguisedAdminIds: Set<String>
): Boolean {
    fun isExplicitStaffUid(uid: String): Boolean {
        if (uid.isBlank()) return false
        if (uid in disguisedAdminIds) return true
        val loadedEntry = directoryByUid[uid]
        if (loadedEntry != null) {
            val rawTier = StaffTier.fromRaw(loadedEntry.staffTier)
            val resolvedTier = loadedEntry.tierEnum()
            if (rawTier == StaffTier.ADMIN || rawTier == StaffTier.SUPPORT ||
                resolvedTier == StaffTier.ADMIN || resolvedTier == StaffTier.SUPPORT
            ) {
                return true
            }
        }
        val cachedTier = effectiveStaffTiers[uid]
        if (cachedTier == StaffTier.ADMIN || cachedTier == StaffTier.SUPPORT) return true
        return false
    }
    val rawPostTier = StaffTier.fromRaw(post.authorTier)
    if (rawPostTier == StaffTier.ADMIN || rawPostTier == StaffTier.SUPPORT) return true
    val resolvedPostTier = post.authorTierEnum()
    if (resolvedPostTier == StaffTier.ADMIN || resolvedPostTier == StaffTier.SUPPORT) return true
    if (isExplicitStaffUid(post.authorId)) return true
    if (post.sharedFromAuthorId.isNotBlank() && isExplicitStaffUid(post.sharedFromAuthorId)) return true
    return false
}

@Composable
internal fun DiscoverUsersDialogsHost(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    DiscoverPromotionAndWalletDialogs(data, actions, uiState, derived)
    DiscoverPostInteractionDialogs(data, actions, uiState, derived)
    DiscoverSupportDialogs(data, actions, uiState, derived)
    DiscoverPhotoStoryAndProfileDialogs(data, actions, uiState, derived)
}

@Composable
private fun DiscoverPromotionAndWalletDialogs(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    if (uiState.showPromoteReelPicker && derived.myDiscoverReels.isNotEmpty()) {
        PromoteOwnReelPickerDialog(
            myReels = derived.myDiscoverReels,
            pointsBalance = data.myPointsBalance,
            isStaff = data.staffCapabilities.isStaff,
            onSelectReelToPromote = { selected ->
                uiState.showPromoteReelPicker = false
                uiState.confirmPromoteReel = selected
            },
            onDismiss = { uiState.showPromoteReelPicker = false }
        )
    }

    val promoteTarget = uiState.confirmPromoteReel
    if (promoteTarget != null) {
        AlertDialog(
            onDismissRequest = { uiState.confirmPromoteReel = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = ModAmber,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = { Text("Promote Reel to Top 10") },
            text = {
                Text(
                    if (data.staffCapabilities.isStaff) {
                        "Feature your Reel in Discovery's Top 10 Reels for 24 hours? (Free Staff Perk)"
                    } else {
                        "Spend 5 points (\$5) to feature your Reel in Discovery's Top 10 Reels for 24 hours?\n\nYour current balance: ${data.myPointsBalance} pts."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = promoteTarget
                        uiState.confirmPromoteReel = null
                        actions.media.onBoostReel(target) {
                            uiState.buyPointsNeededCount = Reel.BOOST_PRICE_POINTS.toInt()
                            uiState.showBuyPointsDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModAmber, contentColor = Color.Black),
                    modifier = Modifier.testTag("discover_confirm_promote_reel_btn")
                ) {
                    Text(if (data.staffCapabilities.isStaff) "Promote Free" else "Promote (5 pts)")
                }
            },
            dismissButton = {
                TextButton(onClick = { uiState.confirmPromoteReel = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (uiState.showBuyPointsDialog) {
        AlertDialog(
            onDismissRequest = { uiState.showBuyPointsDialog = false },
            title = { Text("Need More Points") },
            text = {
                Text(
                    "You currently have ${data.myPointsBalance} pts. Boosting a post to the top of Discovery costs 5 points (\$5) for 24 hours. Buy points in Profile Settings."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        uiState.showBuyPointsDialog = false
                        actions.onOpenBuyPoints()
                    },
                    modifier = Modifier.testTag("discover_dialog_buy_points")
                ) {
                    Text("Buy Points")
                }
            },
            dismissButton = {
                TextButton(onClick = { uiState.showBuyPointsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DiscoverPostInteractionDialogs(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    val effectiveStaffTiers = LocalEffectiveStaffTiersByUserId.current
    val disguisedAdminIds = LocalDisguisedAdminUserIds.current
    uiState.activeCommentsPost?.let { post ->
        if (isDiscoveryStaffPost(post, derived.directoryByUid, effectiveStaffTiers, disguisedAdminIds)) {
            uiState.activeCommentsPost = null
            return@let
        }
        val commentsFlow = remember(post.id) { actions.onObservePostComments(post.id) }
        PostCommentsDialog(
            post = post,
            commentsFlow = commentsFlow,
            currentUserId = data.currentUserId,
            isStaff = data.staffCapabilities.isStaff,
            onAuthorClick = { uid ->
                uiState.activeCommentsPost = null
                uiState.profilePeekUserId = uid
            },
            onAddComment = { text, onSent ->
                actions.onAddPostComment(post, text, onSent)
            },
            onReplyComment = actions.onReplyPostComment?.let { replyHandler ->
                { text, targetComment, onSent ->
                    replyHandler(post, text, targetComment, onSent)
                }
            },
            onToggleCommentReaction = actions.onTogglePostCommentReaction?.let { reactionHandler ->
                { commentId, emoji ->
                    reactionHandler(post.id, commentId, emoji)
                }
            },
            onReportComment = actions.onReportContent?.let {
                { comment ->
                    uiState.activeCommentsPost = null
                    uiState.reportTarget = ReportContentTarget(
                        post = post,
                        contentTypeLabel = "Comment",
                        comment = comment
                    )
                }
            },
            onEditComment = actions.onEditPostComment?.let { editHandler ->
                { comment, newText, onSaved ->
                    editHandler(post.id, comment, newText, onSaved)
                }
            },
            onDeleteComment = { commentId ->
                actions.onDeletePostComment(post.id, commentId)
            },
            onDismiss = { uiState.activeCommentsPost = null }
        )
    }

    uiState.reactionUsersTarget?.let { (emoji, uids) ->
        val reactors = remember(emoji, uids, derived.directoryByUid, data.myUserProfile) {
            resolveReactionReactors(
                userIds = uids,
                currentUserId = data.currentUserId,
                myProfile = data.myUserProfile,
                directoryByUid = derived.directoryByUid
            )
        }
        ReactionUsersDialog(
            emoji = emoji,
            reactors = reactors,
            currentUserId = data.currentUserId,
            onDismiss = { uiState.reactionUsersTarget = null },
            onOpenUserProfile = { uid ->
                uiState.reactionUsersTarget = null
                uiState.profilePeekUserId = uid
            }
        )
    }

    uiState.activeSharePost?.let { post ->
        if (isDiscoveryStaffPost(post, derived.directoryByUid, effectiveStaffTiers, disguisedAdminIds)) {
            uiState.activeSharePost = null
            return@let
        }
        SharePostDialog(
            post = post,
            onRepostToFeed = { note, onShared ->
                actions.onSharePostToFeed(post, note, onShared)
            },
            onRecordExternalShare = {
                actions.onExternalSharePost(post)
            },
            onDismiss = { uiState.activeSharePost = null }
        )
    }

    uiState.editingPost?.let { postToEdit ->
        EditProfilePostDialog(
            post = postToEdit,
            onSave = { newText, newImageBase64 ->
                actions.onEditPost(postToEdit, newText, newImageBase64) {
                    uiState.editingPost = null
                }
            },
            onDelete = { actions.onDeletePost(postToEdit) },
            onDismiss = { uiState.editingPost = null }
        )
    }

    uiState.reportTarget?.let { target ->
        ReportContentDialog(
            contentTypeLabel = target.contentTypeLabel,
            targetAuthorName = target.targetAuthorName,
            contentPreview = target.contentPreview,
            onDismiss = { uiState.reportTarget = null },
            onSubmit = { category, details ->
                actions.onReportContent?.invoke(
                    target.post,
                    target.contentTypeLabel,
                    category,
                    details,
                    target.comment
                ) {
                    uiState.reportTarget = null
                }
            }
        )
    }
}

@Composable
private fun DiscoverSupportDialogs(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    if (uiState.showCreateTicketDialog) {
        CreateSupportTicketDialog(
            initialStaffMember = uiState.ticketTargetStaff,
            onDismiss = {
                uiState.showCreateTicketDialog = false
                uiState.ticketTargetStaff = null
            },
            onSubmit = { category, subject, details, assignedStaffId, assignedStaffName ->
                actions.media.onCreateSupportTicket(
                    category,
                    subject,
                    details,
                    assignedStaffId,
                    assignedStaffName
                ) {
                    uiState.showCreateTicketDialog = false
                    uiState.ticketTargetStaff = null
                }
            }
        )
    }

    uiState.ticketBeingReplied?.let { ticket ->
        RespondSupportTicketDialog(
            ticket = ticket,
            onDismiss = { uiState.ticketBeingReplied = null },
            onSubmit = { status: SupportTicketStatus, response: String, photoBytes: ByteArray?, onCompleted: (Boolean) -> Unit ->
                actions.media.onRespondToSupportTicket(ticket.id, status, response, photoBytes) { success: Boolean ->
                    onCompleted(success)
                    if (success) {
                        uiState.ticketBeingReplied = null
                    }
                }
            }
        )
    }

    uiState.longPressedTicket?.let { ticket ->
        val requesterEntry = derived.directoryByUid[ticket.requesterId]
        val requesterName = ticket.requesterName.ifBlank { requesterEntry?.displayName ?: "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        SupportTicketLongPressMenuDialog(
            ticket = ticket,
            currentUserId = data.currentUserId,
            isStaff = data.staffCapabilities.isStaff,
            requesterEntry = requesterEntry,
            onViewTicket = { uiState.viewingTicket = ticket },
            onReplyTicket = { uiState.ticketBeingReplied = ticket },
            onEditTicket = { uiState.editingTicket = ticket },
            onViewUserProfile = { actions.onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                actions.onMessageUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDeleteTicket = { uiState.deletingTicket = ticket },
            onQuickUpdateStatus = { newStatus: SupportTicketStatus ->
                actions.media.onRespondToSupportTicket(ticket.id, newStatus, "", null) { _: Boolean -> }
            },
            onDismiss = { uiState.longPressedTicket = null }
        )
    }

    uiState.viewingTicket?.let { ticket ->
        val requesterEntry = derived.directoryByUid[ticket.requesterId]
        val requesterName = ticket.requesterName.ifBlank { requesterEntry?.displayName ?: "Member" }
        val requesterColor = requesterEntry?.avatarColorHex ?: "#0088FF"
        val requesterTier = requesterEntry?.tierEnum() ?: StaffTier.fromRaw(ticket.requesterTier)
        ViewSupportTicketDialog(
            ticket = ticket,
            currentUserId = data.currentUserId,
            isStaff = data.staffCapabilities.isStaff,
            onReply = { uiState.ticketBeingReplied = ticket },
            onEdit = { uiState.editingTicket = ticket },
            onViewUserProfile = { actions.onOpenUserProfile(ticket.requesterId) },
            onDmUser = {
                actions.onMessageUser(ticket.requesterId, requesterName, requesterColor, requesterTier)
            },
            onDismiss = { uiState.viewingTicket = null }
        )
    }

    uiState.editingTicket?.let { ticket ->
        EditSupportTicketDialog(
            ticket = ticket,
            onDismiss = { uiState.editingTicket = null },
            onSubmit = { category, subject, details ->
                actions.media.onEditSupportTicket(ticket.id, category, subject, details) {
                    uiState.editingTicket = null
                }
            }
        )
    }

    uiState.deletingTicket?.let { ticket ->
        ConfirmDeleteSupportTicketDialog(
            ticket = ticket,
            isStaff = data.staffCapabilities.isStaff,
            onConfirm = {
                actions.media.onDeleteSupportTicket(ticket) {
                    uiState.deletingTicket = null
                }
            },
            onDismiss = { uiState.deletingTicket = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscoverPhotoStoryAndProfileDialogs(
    data: DiscoverUsersData,
    actions: DiscoverUsersActions,
    uiState: DiscoverUsersUiState,
    derived: DiscoverUsersDerived
) {
    if (uiState.showPostDiscoveryPhotoDialog) {
        DiscoveryPhotoPostDialog(
            myUserProfile = data.myUserProfile,
            myStaffTier = data.staffCapabilities.tier,
            viewerIsAdultVerified = data.viewerIsAdultVerified,
            isPublishingPost = data.isPublishingPost,
            onRequestAgeVerification = actions.onRequestAgeVerification,
            onOpenBuyPoints = actions.onOpenBuyPoints,
            onSubmitPhotoPost = { caption, imageBase64, _, onDone ->
                actions.media.onCreateDiscoveryPhotoPost(
                    caption,
                    imageBase64,
                    false,
                    false,
                    {
                        uiState.buyPointsNeededCount = 5
                        uiState.showBuyPointsDialog = true
                    },
                    onDone
                )
            },
            onDismiss = { uiState.showPostDiscoveryPhotoDialog = false }
        )
    }

    val effectiveStaffTiers = LocalEffectiveStaffTiersByUserId.current
    val disguisedAdminIds = LocalDisguisedAdminUserIds.current
    val previewPost = remember(uiState.previewPhotoPostId, derived.allRecentPosts, effectiveStaffTiers, disguisedAdminIds) {
        uiState.previewPhotoPostId
            ?.let { id -> derived.allRecentPosts.firstOrNull { it.id == id } }
            ?.takeUnless { isDiscoveryStaffPost(it, derived.directoryByUid, effectiveStaffTiers, disguisedAdminIds) }
    }
    if (previewPost != null) {
        val unlocked = previewPost.isUnlockedFor(
            uid = data.currentUserId,
            subscribedCreatorIds = data.subscribedCreatorIds,
            viewerIsAdultVerified = data.viewerIsAdultVerified
        )
        DiscoveryPhotoPreviewDialog(
            post = previewPost,
            currentUserId = data.currentUserId,
            canDelete = previewPost.authorId == data.currentUserId || data.staffCapabilities.isStaff,
            latestAuthorPhotoBase64 = derived.directoryByUid[previewPost.authorId]?.photoBase64,
            isUnlocked = unlocked,
            viewerIsAdultVerified = data.viewerIsAdultVerified,
            isProcessingUnlock = data.isProcessingWallet,
            onAuthorClick = {
                uiState.previewPhotoPostId = null
                uiState.profilePeekUserId = previewPost.authorId
            },
            onOriginalAuthorClick = { uid ->
                uiState.previewPhotoPostId = null
                uiState.profilePeekUserId = uid
            },
            onRequestAgeVerification = actions.onRequestAgeVerification,
            onUnlockPost = {
                if (!data.viewerIsAdultVerified) {
                    actions.onRequestAgeVerification()
                } else {
                    actions.onUnlockPost(previewPost) {
                        uiState.buyPointsNeededCount = 2
                        uiState.showBuyPointsDialog = true
                    }
                }
            },
            onSubscribeCreator = {
                if (!data.viewerIsAdultVerified) {
                    actions.onRequestAgeVerification()
                } else {
                    actions.onSubscribeCreator(previewPost.authorId, previewPost.authorName)
                }
            },
            onBoostPost = if (previewPost.authorId == data.currentUserId) {
                {
                    actions.onBoostPost(previewPost) {
                        uiState.buyPointsNeededCount = 5
                        uiState.showBuyPointsDialog = true
                    }
                }
            } else null,
            onOpenComments = { uiState.activeCommentsPost = previewPost },
            onSharePost = { uiState.activeSharePost = previewPost },
            onToggleReaction = { emoji -> actions.onTogglePostReaction(previewPost, emoji) },
            onLongPressReaction = { emoji, uids ->
                uiState.previewPhotoPostId = null
                uiState.reactionUsersTarget = emoji to uids
            },
            onToggleLike = { actions.onToggleLikePost(previewPost) },
            canEdit = previewPost.authorId == data.currentUserId,
            onEdit = { uiState.editingPost = previewPost },
            onDelete = { actions.onDeletePost(previewPost) },
            onReportPost = if (previewPost.authorId != data.currentUserId && actions.onReportContent != null) {
                { reportedPost ->
                    uiState.reportTarget = ReportContentTarget(
                        post = reportedPost,
                        contentTypeLabel = "Post"
                    )
                }
            } else null,
            onReportPhoto = if (previewPost.authorId != data.currentUserId && actions.onReportContent != null) {
                { reportedPost ->
                    uiState.reportTarget = ReportContentTarget(
                        post = reportedPost,
                        contentTypeLabel = "Picture"
                    )
                }
            } else null,
            onDismiss = { uiState.previewPhotoPostId = null }
        )
    }

    if (uiState.showAddStorySheet) {
        val addStorySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val vox = com.example.ui.theme.VoxTheme.colors
        val popup = com.example.ui.theme.VoxTheme.popupStyle
        ModalBottomSheet(
            onDismissRequest = { uiState.showAddStorySheet = false },
            sheetState = addStorySheetState,
            shape = popup.sheetShape,
            containerColor = popup.surfaceColor(vox),
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            QuickCreatePostSheet(
                isPublishingPost = data.isPublishingPost,
                viewerIsAdultVerified = data.viewerIsAdultVerified,
                onRequestAgeVerification = actions.onRequestAgeVerification,
                onCreatePost = actions.media.onCreateDiscoveryPhotoPost,
                onInsufficientPointsForBoost = {
                    uiState.buyPointsNeededCount = 5
                    uiState.showBuyPointsDialog = true
                },
                onDismiss = { uiState.showAddStorySheet = false },
                initialMode = QuickCreateMode.STORY,
                userProfile = data.myUserProfile,
                staffTier = data.staffCapabilities.tier,
                onCreateStory = actions.media.onCreateStory
            )
        }
    }

    uiState.viewingStoryGroupIndex?.let { initialIdx ->
        if (derived.discoveryStoryGroups.isNotEmpty()) {
            FullScreenStoryViewerDialog(
                storyGroups = derived.discoveryStoryGroups,
                initialGroupIndex = initialIdx.coerceIn(0, derived.discoveryStoryGroups.lastIndex),
                initialStoryIndex = uiState.viewingStoryInitialSlideIndex,
                sourceScreen = "discover",
                currentUserId = data.currentUserId,
                isAdmin = data.staffCapabilities.isAdmin,
                onReactToStory = actions.onTogglePostReaction,
                onDeleteStory = actions.onDeletePost,
                onMessageAuthor = { authorId, authorName, authorColor, authorTier ->
                    actions.onMessageUser(authorId, authorName, authorColor, authorTier)
                },
                onOpenAuthorProfile = { uid ->
                    uiState.viewingStoryGroupIndex = null
                    uiState.viewingStoryInitialSlideIndex = 0
                    uiState.profilePeekUserId = uid
                },
                onDismiss = {
                    uiState.viewingStoryGroupIndex = null
                    uiState.viewingStoryInitialSlideIndex = 0
                },
                onLoadStoryVideoChunks = actions.media.onLoadStoryVideoChunks,
                onEditStory = { story, encodedText ->
                    actions.onEditPost(story, encodedText, null) {}
                },
                onLikeStory = actions.onToggleLikePost,
                onObserveStoryComments = actions.onObservePostComments,
                onAddStoryComment = actions.onAddPostComment,
                onReplyStoryComment = actions.onReplyPostComment,
                onToggleStoryCommentReaction = actions.onTogglePostCommentReaction,
                onEditStoryComment = actions.onEditPostComment,
                onDeleteStoryComment = actions.onDeletePostComment,
                onQuickReplyToStory = actions.media.onQuickReplyToStoryAuthor,
                onReportContent = actions.onReportContent
            )
        } else {
            uiState.viewingStoryGroupIndex = null
            uiState.viewingStoryInitialSlideIndex = 0
        }
    }

    uiState.profilePeekUserId?.let { peekUid ->
        val peekEntry = derived.directoryByUid[peekUid]
        val peekFriendship = derived.friendshipByOtherUid[peekUid]
        val peekPostFallback = remember(peekUid, derived.allRecentPosts) {
            derived.allRecentPosts.firstOrNull { it.authorId == peekUid }
        }
        val peekStoryFallback = remember(peekUid, derived.discoveryStoryGroups) {
            derived.discoveryStoryGroups.firstOrNull { it.authorId == peekUid }
        }
        val isPeekingSelf = peekUid == data.currentUserId
        val fallbackName = peekEntry?.effectiveDisplayName()?.ifBlank { null }
            ?: (if (isPeekingSelf) data.myUserProfile?.effectiveDisplayName()?.ifBlank { null } else null)
            ?: peekFriendship?.otherName(data.currentUserId)?.ifBlank { null }
            ?: peekPostFallback?.authorName?.ifBlank { null }
            ?: peekStoryFallback?.authorName?.ifBlank { null }
            ?: "Member"
        val fallbackColor = peekEntry?.avatarColorHex?.ifBlank { null }
            ?: (if (isPeekingSelf) data.myUserProfile?.avatarColorHex?.ifBlank { null } else null)
            ?: peekFriendship?.otherColorHex(data.currentUserId)?.ifBlank { null }
            ?: peekPostFallback?.authorColorHex?.ifBlank { null }
            ?: peekStoryFallback?.authorColorHex?.ifBlank { null }
            ?: "#0088FF"
        val fallbackPhoto = peekEntry?.photoBase64?.ifBlank { null }
            ?: (if (isPeekingSelf) data.myUserProfile?.photoBase64?.ifBlank { null } else null)
            ?: peekPostFallback?.authorPhotoBase64?.ifBlank { null }
            ?: peekStoryFallback?.authorPhotoBase64?.ifBlank { null }
            ?: ""
        val fallbackTier = peekEntry?.tierEnum()
            ?: (if (isPeekingSelf) data.staffCapabilities.tier else null)
            ?: peekFriendship?.otherTier(data.currentUserId)
            ?: peekPostFallback?.authorTierEnum()
            ?: peekStoryFallback?.authorTier
            ?: StaffTier.USER
        ProfilePeekBottomSheet(
            targetUserId = peekUid,
            directoryEntry = peekEntry,
            fallbackDisplayName = fallbackName,
            fallbackColorHex = fallbackColor,
            fallbackPhotoBase64 = fallbackPhoto,
            fallbackTier = fallbackTier,
            currentUserId = data.currentUserId,
            isViewerStaff = data.staffCapabilities.isStaff,
            friendship = peekFriendship,
            activeStories = data.activeStories,
            recentPosts = derived.allRecentPosts,
            onLoadRecentPosts = actions.onLoadUserRecentPosts?.let { loader ->
                { uid ->
                    loader(uid).filterNot {
                        isDiscoveryStaffPost(it, derived.directoryByUid, effectiveStaffTiers, disguisedAdminIds)
                    }
                }
            },
            onOpenPost = actions.onOpenPost?.let { openPost ->
                { post ->
                    if (!isDiscoveryStaffPost(post, derived.directoryByUid, effectiveStaffTiers, disguisedAdminIds)) {
                        openPost(post)
                    }
                }
            },
            showMessageButton = !isPeekingSelf,
            onWatchStory = { group ->
                uiState.profilePeekUserId = null
                val groupIdx = derived.discoveryStoryGroups.indexOfFirst { it.authorId == group.authorId }
                if (groupIdx >= 0) {
                    uiState.viewingStoryInitialSlideIndex = 0
                    uiState.viewingStoryGroupIndex = groupIdx
                } else {
                    actions.onOpenUserProfile(peekUid)
                }
            },
            onAddFriend = { entry -> actions.onSendFriendRequest(entry) },
            onAcceptFriendRequest = { f -> actions.onAcceptFriendRequest(f) },
            onMessageUser = {
                actions.onMessageUser(peekUid, fallbackName, fallbackColor, fallbackTier)
            },
            onOpenFullProfile = { actions.onOpenUserProfile(peekUid) },
            onDismiss = { uiState.profilePeekUserId = null }
        )
    }
}
