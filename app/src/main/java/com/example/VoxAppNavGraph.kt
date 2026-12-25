package com.example

import android.app.Activity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.data.AlertSeverity
import com.example.data.DirectChatFastCache
import com.example.data.DmAccessPass
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.ReportStatus
import com.example.data.RestrictableFeature
import com.example.data.StaffTier
import com.example.data.SuspensionRequestStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoxStageRepository
import com.example.auth.signOutFromVoxStage
import com.example.media.LivePttSessionManager
import com.example.media.UsageQuotaManager
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.PresenceCoordinator
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.VoxEmptyStateCard
import com.example.ui.components.showTopMessage
import com.example.ui.screens.ChatsHomeScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.DiscoverUsersActions
import com.example.ui.screens.DiscoverUsersData
import com.example.ui.screens.DiscoverUsersMediaActions
import com.example.ui.screens.DiscoverUsersScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.RoomScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.screens.UserProfileScreen
import com.example.viewmodel.DirectChatViewModel
import com.example.viewmodel.PendingDmVoiceCallStore
import com.example.viewmodel.RoomViewModel
import com.example.viewmodel.UserProfileViewModel
import kotlinx.coroutines.launch

@Composable
internal fun VoxAppNavHost(
    state: VoxAppState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        NavHost(
            navController = state.navController,
            startDestination = ROUTE_CHATS,
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            composable(ROUTE_CHATS) {
                ChatsRouteContent(state)
            }
            composable(ROUTE_REELS) {
                ReelsRouteContent(state)
            }
            composable(ROUTE_DISCOVER_USERS) {
                DiscoverUsersRouteContent(state)
            }
            composable(ROUTE_FRIENDS) {
                FriendsRouteContent(state)
            }
            composable(ROUTE_DISCOVER) {
                LobbyRouteContent(state)
            }
            composable(ROUTE_PROFILE) {
                ProfileRouteContent(state)
            }
            composable(ROUTE_SAFETY) {
                SafetyRouteContent(state)
            }
            composable(
                route = ROUTE_DM,
                arguments = listOf(
                    navArgument("threadId") { type = NavType.StringType },
                    navArgument("invisible") {
                        type = NavType.StringType
                        defaultValue = "false"
                        nullable = true
                    }
                )
            ) { backStack ->
                val threadId = backStack.arguments?.getString("threadId").orEmpty()
                val initialInvisible = backStack.arguments?.getString("invisible")
                    ?.equals("true", ignoreCase = true) == true
                DirectChatRouteContent(
                    state = state,
                    threadId = threadId,
                    initialInvisible = initialInvisible
                )
            }
            composable(ROUTE_ROOM) { backStack ->
                val roomId = backStack.arguments?.getString("roomId").orEmpty()
                RoomRouteContent(state = state, roomId = roomId)
            }
            composable(ROUTE_USER_PROFILE) { backStack ->
                val targetUid = backStack.arguments?.getString("userId").orEmpty()
                UserProfileRouteContent(state = state, targetUid = targetUid)
            }
        }
    }
}

@Composable
private fun ChatsRouteContent(state: VoxAppState) {
    val mainViewModel = state.mainViewModel
    val context = state.context
    val staffCapabilities = state.staffCapabilities
    val openSafetyReports = remember(staffCapabilities.isStaff, state.safetyReportsState) {
        if (staffCapabilities.isStaff) {
            (state.safetyReportsState as? UiState.Success)?.data.orEmpty()
                .filter { it.statusEnum() == ReportStatus.OPEN && it.targetUserId.isNotBlank() }
        } else {
            emptyList()
        }
    }
    val pendingBanRequestUserIds = remember(state.suspensionRequests) {
        state.suspensionRequests
            .filter { it.statusEnum() == SuspensionRequestStatus.PENDING && it.isBanRequest() }
            .map { it.targetUserId }
            .toSet()
    }
    val suspendedUserIds = remember(state.allUsers, state.allModerationFiles, state.nowClockMs) {
        buildSet {
            state.allUsers.forEach { u ->
                if (u.currentlySuspended(state.nowClockMs) || u.globallyBanned) add(u.userId)
            }
            state.allModerationFiles.forEach { f ->
                if (f.isCurrentlySuspended(state.nowClockMs)) add(f.userId)
            }
        }
    }
    val followingUserIds = remember(state.myFollowing) {
        state.myFollowing.map { it.followingId }.toSet()
    }
    val incomingReferral by mainViewModel.incomingReferralState.collectAsStateWithLifecycle()

    ChatsHomeScreen(
        currentUserId = state.currentUserId,
        userProfile = state.userProfile,
        staffCapabilities = staffCapabilities,
        directThreadsState = state.directThreadsState,
        friendships = state.friendships,
        directoryEntries = state.visibleDirectoryEntries,
        liveRoomsCount = state.liveRoomsCount,
        isPublishingPost = state.isPublishingPost,
        viewerIsAdultVerified = state.viewerIsAdultVerified,
        onOpenThread = { threadId -> state.navigateForward(dmRoute(threadId, false)) },
        onStartChatWithUser = { otherUid, otherName, otherColor, otherTier ->
            mainViewModel.startPrivateChat(
                otherUserId = otherUid,
                otherName = otherName,
                otherColorHex = otherColor,
                otherTier = otherTier,
                onThreadReady = { threadId -> state.navigateForward(dmRoute(threadId, false)) }
            )
        },
        onCreateQuickPost = mainViewModel::createProfilePost,
        onRequestAgeVerification = { state.showAgeVerificationDialog = true },
        onOpenBuyPoints = state::openProfileBuyPoints,
        onOpenUserProfile = state::openUserProfile,
        onOpenFriendsTab = { state.navigateToTopTab(ROUTE_FRIENDS) },
        onSendFriendRequest = mainViewModel::sendFriendRequest,
        onSendFriendRequestByHandle = { handle -> mainViewModel.sendFriendRequestByHandle(handle) },
        onAcceptFriendRequest = state::handleAcceptFriendRequest,
        onDeclineOrRemoveFriendship = mainViewModel::removeOrDeclineFriendship,
        onOpenRoomsTab = { state.navigateToTopTab(ROUTE_DISCOVER) },
        onOpenProfileTab = { state.navigateToTopTab(ROUTE_PROFILE) },
        safetyBadgeCount = state.safetyBadgeCount,
        onOpenSafety = state::openSafetyCenter,
        canManageCompany = state.canManageCompany,
        isCompanySupervisor = state.isCompanySupervisor,
        pendingWorkOrdersCount = state.unackWorkOrdersCount,
        onOpenCompanyConsole = {},
        onToggleDnd = state::handleToggleDoNotDisturb,
        onAddUserToThread = { thread, candidate ->
            mainViewModel.addUserToPrivateChat(thread, candidate) { newTid ->
                state.navigateForward(dmRoute(newTid, false))
            }
        },
        onRemoveUserFromThread = { thread, targetUid, targetName ->
            mainViewModel.removeUserFromDirectThread(context, thread, targetUid, targetName)
        },
        onRemoveDirectThread = { thread -> mainViewModel.removeDirectThread(context, thread) },
        onConnectPttForThread = { thread -> mainViewModel.connectPttForDirectThread(context, thread) },
        onDisconnectPttForThread = { thread -> mainViewModel.disconnectPttForDirectThread(context, thread) },
        onStartVoiceCallForThread = { thread ->
            val voiceNotice = if (!state.realStaffCapabilities.isAdmin) {
                state.userProfile?.featureRestrictionNotice(RestrictableFeature.VOICE_CALLS, state.nowClockMs)
            } else {
                null
            }
            if (voiceNotice != null) {
                state.scope.launch { state.snackbarHostState.showTopMessage(voiceNotice) }
            } else {
                LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                PendingDmVoiceCallStore.request(thread.id)
                state.navigateForward(dmRoute(thread.id, false))
            }
        },
        onEndVoiceCall = { thread -> mainViewModel.endVoiceCallSignal(thread) },
        openSafetyReports = openSafetyReports,
        pendingBanRequestUserIds = pendingBanRequestUserIds,
        suspendedUserIds = suspendedUserIds,
        onObserveUserFileNotes = mainViewModel::observeUserFileNotes,
        onDeleteUserFileNote = mainViewModel::deleteUserFileNote,
        onSendDirectAlert = { targetUid, targetName, title, message, severity ->
            mainViewModel.sendDirectAlert(targetUid, targetName, title, message, severity)
        },
        onAskForAdminForReport = { targetUid, targetName, openCount, firstReportId, reason ->
            mainViewModel.requestAdminForReport(targetUid, targetName, openCount, firstReportId, reason)
        },
        onAddStaffNote = { targetUid, targetName, noteText, reportId ->
            mainViewModel.addStaffNoteToUserFile(targetUid, targetName, noteText, reportId)
        },
        onCloseReportsForUser = { reportIds, status, resolutionNote ->
            mainViewModel.resolveReportsForUser(reportIds, status, resolutionNote)
        },
        onMuteUserFromReport = { targetUid, targetName, minutes, reason, reportIds ->
            mainViewModel.staffMuteUserFromReport(targetUid, targetName, minutes, reason, reportIds)
        },
        onBanOrRequestBanFromReport = { targetUid, targetName, reason, reportIds ->
            mainViewModel.requestBanOrAdminBanFromReport(targetUid, targetName, reason, reportIds)
        },
        onSuspendUserFromReport = { targetUid, targetName, minutes, reason, reportIds ->
            mainViewModel.suspendUserFromReport(targetUid, targetName, minutes, reason, reportIds)
        },
        onLoadUserProfileForRestrictions = mainViewModel::fetchUserProfileOnce,
        supportTickets = state.supportTickets,
        onCreateSupportTicket = mainViewModel::createSupportTicket,
        onRespondToSupportTicket = mainViewModel::respondToSupportTicket,
        onEditSupportTicket = mainViewModel::editSupportTicket,
        onDeleteSupportTicket = mainViewModel::deleteSupportTicket,
        onCloseSupportTicket = mainViewModel::closeMySupportTicket,
        activeStories = state.activeStories,
        onCreateStory = mainViewModel::createStory,
        onReactToStory = mainViewModel::togglePostReaction,
        onLikeStory = mainViewModel::toggleLikePost,
        onObserveStoryComments = mainViewModel::observePostComments,
        onAddStoryComment = mainViewModel::addPostComment,
        onEditStoryComment = mainViewModel::editPostComment,
        onDeleteStoryComment = mainViewModel::deletePostComment,
        onEditStory = { story, encodedText -> mainViewModel.updateProfilePost(story, encodedText) },
        onDeleteStory = mainViewModel::deleteProfilePost,
        onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
        onQuickReplyToThread = { thread, replyText -> mainViewModel.sendQuickReplyToThread(thread, replyText) },
        onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
            mainViewModel.sendQuickStoryReplyToAuthor(
                authorUserId = authorId,
                authorName = authorName,
                authorColorHex = authorColor,
                authorTier = authorTier,
                storyCaptionSnippet = snippet,
                replyText = replyText,
                onResult = cb
            )
        },
        onRestrictPrivilegesFromReport = { targetUid, targetName, disabledFeatures, featureSuspensions, reason, reportIds ->
            mainViewModel.updateUserFeatureRestrictions(
                targetUserId = targetUid,
                targetName = targetName,
                disabledFeatures = disabledFeatures,
                featureSuspensions = featureSuspensions,
                reason = reason,
                onSaved = {
                    if (reportIds.isNotEmpty()) {
                        mainViewModel.resolveReportsForUser(
                            reportIds = reportIds,
                            status = ReportStatus.RESOLVED,
                            resolutionNote = "Privileges restricted by staff: ${reason.ifBlank { "Restricted features" }}"
                        )
                    }
                }
            )
        },
        onReplyStoryComment = { post, text, replyTo, onSent ->
            mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
        },
        onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
        onReportContent = mainViewModel::reportProfileContent,
        onOpenPostActivityNotification = { event ->
            val postId = event.postId.trim()
            val targetThreadId = event.targetThreadId.trim()
            val targetRoomId = event.targetRoomId.trim()
            when {
                targetThreadId.isNotBlank() -> state.navigateForward(dmRoute(targetThreadId, false))
                targetRoomId.isNotBlank() -> state.navigateForward("room/$targetRoomId", replaceRoom = true)
                (event.id.startsWith("reel_like_") || event.id.startsWith("reel_comment_")) && postId.isNotBlank() -> {
                    state.pendingOpenReelId = postId
                    state.navigateToTopTab(ROUTE_REELS)
                }
                (event.isFollower || event.id.startsWith("new_follower_")) && event.actorId.isNotBlank() -> {
                    state.navigateForward("user/${event.actorId}")
                }
                postId.isBlank() -> {
                    when {
                        event.id.startsWith("owner_prot_") || event.id.startsWith("admin_esc_") -> state.openSafetyCenter()
                        event.id.startsWith("friend_add_") -> state.navigateToTopTab(ROUTE_DISCOVER)
                        else -> state.navigateToTopTab(ROUTE_PROFILE)
                    }
                }
                else -> {
                    state.scope.launch {
                        val resolved = mainViewModel.fetchProfilePostById(postId)
                        if (resolved == null) {
                            val targetNoun = when {
                                event.isStory -> "story"
                                event.isPicture -> "picture"
                                else -> "post"
                            }
                            state.snackbarHostState.showTopMessage("That $targetNoun is no longer available.")
                        } else {
                            val openComments = event.isComment || event.id.startsWith("post_comment_")
                            if (event.isStory || resolved.isStory()) {
                                state.openStoryViewer(resolved, openComments)
                            } else {
                                state.openPostViewer(resolved, openComments)
                            }
                        }
                    }
                }
            }
        },
        followingUserIds = followingUserIds,
        onFollowBackUser = { targetUid, targetName -> mainViewModel.followUser(targetUid, targetName) },
        onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
        onOpenPost = { post -> state.openPostViewer(post, openComments = false) },
        canNavigateBackTab = state.topTabHistory.isNotEmpty(),
        onNavigateBackTab = { state.stepBackTopTab() },
        suppressAutoWelcomeGuide = state.showNewUserPermissionsSetup,
        deviceTrialAlreadyClaimed = state.hasDeviceClaimedInviteTrial,
        incomingReferral = incomingReferral,
        onRedeemReferralCode = { code ->
            mainViewModel.redeemReferralCode(code, state.referralDeviceId)
        }
    )
}

@Composable
private fun ReelsRouteContent(state: VoxAppState) {
    val mainViewModel = state.mainViewModel
    val reelsState by mainViewModel.reelsState.collectAsStateWithLifecycle()
    val followingUserIds = remember(state.myFollowing) {
        state.myFollowing.map { it.followingId }.toSet()
    }

    ReelsScreen(
        reelsState = reelsState,
        currentUserId = state.currentUserId,
        myProfile = state.userProfile ?: UserProfile(userId = state.currentUserId),
        staffCapabilities = state.staffCapabilities,
        isUploadingReel = state.isUploadingReel,
        initialReelId = state.pendingOpenReelId,
        onConsumedInitialReelId = { state.pendingOpenReelId = null },
        blockedUserIds = state.userProfile?.blockedUserIds.orEmpty().toSet(),
        followingUserIds = followingUserIds,
        onToggleFollowUser = { targetUid, currentlyFollowing, targetName ->
            mainViewModel.toggleFollowUser(targetUid, currentlyFollowing, targetName)
        },
        onNavigateBack = { state.stepBackTopTab() },
        onOpenCreateReel = { state.openGlobalCreateHub(QuickCreateMode.REEL) },
        onLoadReelChunks = mainViewModel::loadReelChunks,
        onToggleLikeReel = mainViewModel::toggleLikeReel,
        onToggleSaveReel = mainViewModel::toggleSaveReel,
        onUpdateReel = mainViewModel::updateReel,
        onBoostReel = { reel, onInsufficient ->
            if (state.requireAge13ForPurchase()) {
                mainViewModel.boostReelToTop(reel, onInsufficient)
            }
        },
        onDeleteReel = mainViewModel::deleteReel,
        onObserveReelComments = mainViewModel::observeReelComments,
        onAddReelComment = mainViewModel::addReelComment,
        onDeleteReelComment = mainViewModel::deleteReelComment,
        onIncrementReelShareCount = mainViewModel::incrementReelShareCount,
        onOpenUserProfile = state::openUserProfile,
        onOpenBuyPoints = state::openProfileBuyPoints,
        onReportReel = mainViewModel::reportReel,
        safetyBadgeCount = state.safetyBadgeCount,
        onOpenSafety = state::openSafetyCenter
    )
}

@Composable
private fun DiscoverUsersRouteContent(state: VoxAppState) {
    val mainViewModel = state.mainViewModel
    val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()
    val followerCountsByUserId by mainViewModel.followerCountsByUserId.collectAsStateWithLifecycle()
    val mySubscriptions by mainViewModel.mySubscriptionsState.collectAsStateWithLifecycle()
    val reelsState by mainViewModel.reelsState.collectAsStateWithLifecycle()
    val liveUsageQuota by UsageQuotaManager.snapshot.collectAsStateWithLifecycle()

    val subscribedCreatorIds = remember(mySubscriptions) {
        mySubscriptions.filter { it.isCurrentlyActive() }.map { it.creatorId }.toSet()
    }
    val pttUsedSecondsByUserId = remember(state.allUsers, state.userProfile, liveUsageQuota, state.currentUserId) {
        buildMap<String, Long> {
            state.allUsers.forEach { u ->
                val pttSec = u.usageQuota["pttMonthSec"] ?: 0L
                put(u.userId, pttSec.coerceAtLeast(0L))
            }
            if (state.currentUserId.isNotBlank()) {
                val selfProfilePtt = state.userProfile?.usageQuota?.get("pttMonthSec") ?: 0L
                val selfLivePtt = if (liveUsageQuota.userId == state.currentUserId || liveUsageQuota.userId.isBlank()) {
                    liveUsageQuota.pttMonthSec
                } else 0L
                put(state.currentUserId, maxOf(selfProfilePtt, selfLivePtt).coerceAtLeast(0L))
            }
        }
    }
    val joinedAtMillisByUserId = remember(state.allUsers, state.userProfile, state.currentUserId) {
        buildMap<String, Long> {
            state.allUsers.forEach { u ->
                val joinedMs = u.createdAt?.toDate()?.time ?: 0L
                if (joinedMs > 0L) put(u.userId, joinedMs)
            }
            if (state.currentUserId.isNotBlank()) {
                val selfJoinedMs = state.userProfile?.createdAt?.toDate()?.time ?: 0L
                if (selfJoinedMs > 0L) put(state.currentUserId, selfJoinedMs)
            }
        }
    }

    DiscoverUsersScreen(
        data = DiscoverUsersData(
            currentUserId = state.currentUserId,
            staffCapabilities = state.staffCapabilities,
            directoryEntries = state.visibleDirectoryEntries,
            friendships = state.friendships,
            recentPostsState = recentPostsState,
            myPointsBalance = state.userProfile?.pointsBalance ?: 0L,
            subscribedCreatorIds = subscribedCreatorIds,
            viewerIsAdultVerified = state.viewerIsAdultVerified,
            isProcessingWallet = state.isWalletBusy,
            blockedUserIds = state.userProfile?.blockedUserIds.orEmpty().toSet(),
            supportTickets = state.supportTickets,
            myUserProfile = state.userProfile,
            isPublishingPost = state.isPublishingPost,
            followerCountsByUserId = followerCountsByUserId,
            pttUsedSecondsByUserId = pttUsedSecondsByUserId,
            joinedAtMillisByUserId = joinedAtMillisByUserId,
            safetyBadgeCount = state.safetyBadgeCount,
            resetToPostsToken = state.discoverPostsResetToken,
            activeStories = state.activeStories,
            reelsState = reelsState,
            canNavigateBackTab = state.topTabHistory.isNotEmpty() || (state.currentRoute != null && state.currentRoute != ROUTE_CHATS),
            friendshipsLoadedFromServer = state.friendshipsLoadedFromServer
        ),
        actions = DiscoverUsersActions(
            onRequestAgeVerification = { state.showAgeVerificationDialog = true },
            onOpenUserProfile = state::openUserProfile,
            onSendFriendRequest = mainViewModel::sendFriendRequest,
            onAcceptFriendRequest = state::handleAcceptFriendRequest,
            onRemoveOrDeclineFriendship = mainViewModel::removeOrDeclineFriendship,
            onMessageUser = { otherUid, otherName, otherColor, otherTier ->
                mainViewModel.startPrivateChat(
                    otherUserId = otherUid,
                    otherName = otherName,
                    otherColorHex = otherColor,
                    otherTier = otherTier,
                    onThreadReady = { threadId -> state.navigateForward(dmRoute(threadId, false)) }
                )
            },
            onToggleLikePost = mainViewModel::toggleLikePost,
            onTogglePostReaction = mainViewModel::togglePostReaction,
            onDeletePost = mainViewModel::deleteProfilePost,
            onUnlockPost = mainViewModel::unlockProfilePost,
            onBoostPost = mainViewModel::boostProfilePost,
            onObservePostComments = mainViewModel::observePostComments,
            onAddPostComment = mainViewModel::addPostComment,
            onEditPostComment = mainViewModel::editPostComment,
            onDeletePostComment = mainViewModel::deletePostComment,
            onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
            onExternalSharePost = mainViewModel::recordExternalPostShare,
            onSubscribeCreator = mainViewModel::subscribeToCreator,
            onOpenBuyPoints = state::openProfileBuyPoints,
            onEditPost = mainViewModel::updateProfilePost,
            onReplyPostComment = { post, text, replyTo, onSent ->
                mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
            },
            onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
            onReportContent = mainViewModel::reportProfileContent,
            onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
            onOpenPost = { post ->
                state.openPostViewer(post, openComments = false)
            },
            onOpenSafety = state::openSafetyCenter,
            onNavigateBackTab = { state.stepBackTopTab() },
            onRefreshFriendships = { mainViewModel.refreshFriendships() },
            media = DiscoverUsersMediaActions(
                onCreateSupportTicket = mainViewModel::createSupportTicket,
                onRespondToSupportTicket = mainViewModel::respondToSupportTicket,
                onEditSupportTicket = mainViewModel::editSupportTicket,
                onDeleteSupportTicket = mainViewModel::deleteSupportTicket,
                onCloseSupportTicket = mainViewModel::closeMySupportTicket,
                onCreateDiscoveryPhotoPost = { text, imageBase64, locked, boostToTop, onInsufficientPoints, onPosted ->
                    mainViewModel.createProfilePost(
                        text,
                        imageBase64,
                        locked,
                        boostToTop,
                        onInsufficientPoints,
                        onPosted
                    )
                },
                onCreateStory = mainViewModel::createStory,
                onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
                onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
                    mainViewModel.sendQuickStoryReplyToAuthor(
                        authorUserId = authorId,
                        authorName = authorName,
                        authorColorHex = authorColor,
                        authorTier = authorTier,
                        storyCaptionSnippet = snippet,
                        replyText = replyText,
                        onResult = cb
                    )
                },
                onOpenReelInFeed = { reelId ->
                    state.pendingOpenReelId = reelId
                    state.navigateToTopTab(ROUTE_REELS)
                },
                onToggleLikeReel = mainViewModel::toggleLikeReel,
                onToggleSaveReel = mainViewModel::toggleSaveReel,
                onBoostReel = { reel, onInsufficient ->
                    if (state.requireAge13ForPurchase()) {
                        mainViewModel.boostReelToTop(reel, onInsufficient)
                    }
                },
                onOpenCreateReel = { state.openGlobalCreateHub(QuickCreateMode.REEL) }
            )
        )
    )
}

@Composable
private fun FriendsRouteContent(state: VoxAppState) {
    val mainViewModel = state.mainViewModel
    androidx.compose.runtime.LaunchedEffect(Unit) {
        mainViewModel.refreshFriendships()
    }

    FriendsScreen(
        currentUserId = state.currentUserId,
        friendships = state.friendships,
        directoryEntries = state.visibleDirectoryEntries,
        viewerIsStaff = state.staffCapabilities.isStaff,
        viewerIsAdult18Plus = state.viewerIsAdult18Plus,
        onSendFriendRequest = mainViewModel::sendFriendRequest,
        onSendFriendRequestByHandle = { handle -> mainViewModel.sendFriendRequestByHandle(handle) },
        onAcceptFriendRequest = state::handleAcceptFriendRequest,
        onRemoveOrDeclineFriendship = mainViewModel::removeOrDeclineFriendship,
        onMessageUser = { otherUid, otherName, otherColor, otherTier ->
            mainViewModel.startPrivateChat(
                otherUserId = otherUid,
                otherName = otherName,
                otherColorHex = otherColor,
                otherTier = otherTier,
                onThreadReady = { threadId -> state.navigateForward(dmRoute(threadId, false)) }
            )
        },
        onOpenUserProfile = state::openUserProfile,
        userProfile = state.userProfile,
        companyThread = null,
        onOpenCompanyDm = {},
        onStartTeamOneOnOneDm = { otherUid, otherName, otherColor, otherTier ->
            mainViewModel.startPrivateChat(
                otherUserId = otherUid,
                otherName = otherName,
                otherColorHex = otherColor,
                otherTier = otherTier,
                onThreadReady = { threadId -> state.navigateForward(dmRoute(threadId, false)) }
            )
        },
        canNavigateBackTab = state.topTabHistory.isNotEmpty() || (state.currentRoute != null && state.currentRoute != ROUTE_CHATS),
        onNavigateBackTab = { state.stepBackTopTab() }
    )
}

@Composable
private fun LobbyRouteContent(state: VoxAppState) {
    val mainViewModel = state.mainViewModel
    val roomSearchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedRoomCategory by mainViewModel.selectedCategory.collectAsStateWithLifecycle()
    val showOnlyMyRooms by mainViewModel.showOnlyMyRooms.collectAsStateWithLifecycle()
    val isCreatingRoom by mainViewModel.isCreatingRoom.collectAsStateWithLifecycle()
    val isClearingStuckRoomUsers by mainViewModel.isClearingStuckRoomUsers.collectAsStateWithLifecycle()
    val myRoomsState by mainViewModel.myRoomsState.collectAsStateWithLifecycle()

    LobbyScreen(
        publicRoomsState = state.publicRoomsState,
        myRoomsState = myRoomsState,
        userProfile = state.userProfile,
        staffCapabilities = state.staffCapabilities,
        searchQuery = roomSearchQuery,
        selectedCategory = selectedRoomCategory,
        showOnlyMyRooms = showOnlyMyRooms,
        isCreatingRoom = isCreatingRoom,
        isClearingStuckUsers = isClearingStuckRoomUsers,
        currentUserId = state.currentUserId,
        onSearchChange = mainViewModel::updateSearchQuery,
        onCategorySelected = mainViewModel::selectCategory,
        onToggleMyRooms = mainViewModel::setShowOnlyMyRooms,
        onToggleInvisiblePreference = mainViewModel::toggleInvisiblePreference,
        onOpenRoom = { room ->
            if (room.id.isNotBlank() && mainViewModel.canEnterRoomOrNotify(room)) {
                state.navigateForward("room/${room.id}")
            }
        },
        onRoomPinVerified = mainViewModel::setVerifiedPinForRoom,
        onEditRoom = mainViewModel::editRoomDetails,
        onCloseRoom = mainViewModel::closeRoomFromLobby,
        onCreateRoom = { title, topic, category, coverKey, visibility, videoEnabled, autoModEnabled, autoModBlockMode, linksBlocked, slowModeSeconds, maxSpeakers, pinLocked, roomPinCode ->
            mainViewModel.createRoom(
                title = title,
                topic = topic,
                category = category,
                coverKey = coverKey,
                visibility = visibility,
                videoEnabled = videoEnabled,
                autoModEnabled = autoModEnabled,
                autoModBlockMode = autoModBlockMode,
                linksBlocked = linksBlocked,
                slowModeSeconds = slowModeSeconds,
                maxSpeakers = maxSpeakers,
                pinLocked = pinLocked,
                roomPinCode = roomPinCode,
                onCreated = { newRoomId -> state.navigateForward("room/$newRoomId") }
            )
        },
        safetyBadgeCount = state.safetyBadgeCount,
        onOpenSafety = state::openSafetyCenter,
        onClearStuckUsers = { mainViewModel.clearStuckUsersInAllRooms() },
        canNavigateBackTab = state.topTabHistory.isNotEmpty() || (state.currentRoute != null && state.currentRoute != ROUTE_CHATS),
        onNavigateBackTab = { state.stepBackTopTab() }
    )
}

@Composable
private fun ProfileRouteContent(state: VoxAppState) {
    val mainViewModel = state.mainViewModel
    val context = state.context
    val myFollowers by mainViewModel.myFollowersState.collectAsStateWithLifecycle()
    val myPostsState by mainViewModel.myPostsState.collectAsStateWithLifecycle()
    val mySubscriptions by mainViewModel.mySubscriptionsState.collectAsStateWithLifecycle()
    val myTransactions by mainViewModel.myTransactionsState.collectAsStateWithLifecycle()
    val allTransactions by mainViewModel.allTransactionsState.collectAsStateWithLifecycle()
    val profileViews by mainViewModel.profileViewsState.collectAsStateWithLifecycle()
    val incomingReferral by mainViewModel.incomingReferralState.collectAsStateWithLifecycle()
    val invitedReferrals by mainViewModel.invitedReferralsState.collectAsStateWithLifecycle()

    var isUpdatingPhoto by remember { mutableStateOf(false) }
    var isProcessingWallet by remember { mutableStateOf(false) }
    val acceptedFriendships = remember(state.friendships) {
        state.friendships.filter { it.isAccepted() }
    }
    val liveRoomHostIds = remember(state.publicRoomsState) {
        (state.publicRoomsState as? UiState.Success)?.data
            .orEmpty()
            .mapNotNull { it.hostId.takeIf { id -> id.isNotBlank() } }
            .toSet()
    }

    ProfileScreen(
        currentUserId = state.currentUserId,
        userProfile = state.userProfile,
        userEmail = state.initialEmail,
        staffCapabilities = state.staffCapabilities,
        friendsCount = state.acceptedFriendIds.size,
        followersCount = myFollowers.size,
        followingCount = state.myFollowing.size,
        myFollowers = myFollowers,
        myFollowing = state.myFollowing,
        acceptedFriendships = acceptedFriendships,
        myPostsState = myPostsState,
        mySubscriptions = mySubscriptions,
        myTransactions = myTransactions,
        allTransactionsForAdmin = allTransactions,
        paidDmMembersForMe = emptyList<DmAccessPass>(),
        isPublishingPost = state.isPublishingPost,
        isUpdatingPhoto = state.isUpdatingProfilePhoto || isUpdatingPhoto,
        isProcessingWallet = isProcessingWallet || state.isWalletBusy,
        initialTabIndex = state.profileInitialTab,
        onUpdateProfilePhoto = mainViewModel::updateProfilePhoto,
        onCreatePost = { text, imageBase64, locked, boostToTop, onInsufficientPoints, onPosted ->
            mainViewModel.createProfilePost(
                text,
                imageBase64,
                locked,
                boostToTop,
                onInsufficientPoints,
                onPosted
            )
        },
        onBoostPost = mainViewModel::boostProfilePost,
        onObservePostComments = mainViewModel::observePostComments,
        onAddPostComment = mainViewModel::addPostComment,
        onEditPostComment = mainViewModel::editPostComment,
        onDeletePostComment = mainViewModel::deletePostComment,
        onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
        onExternalSharePost = mainViewModel::recordExternalPostShare,
        onOpenUserProfile = state::openUserProfile,
        onPeekUserProfile = { uid ->
            if (uid.isNotBlank()) state.globalProfilePeekUserId = uid
        },
        onToggleLikePost = mainViewModel::toggleLikePost,
        onTogglePostReaction = mainViewModel::togglePostReaction,
        onEditPost = mainViewModel::updateProfilePost,
        onDeletePost = mainViewModel::deleteProfilePost,
        onBuyPoints = { pts ->
            val hostActivity = context as? Activity
            if (hostActivity != null) {
                isProcessingWallet = true
                state.playBillingManager.launchPointsPurchase(hostActivity, pts)
                isProcessingWallet = false
            }
        },
        onBuyMinutePackPoints = { pack, onInsufficient ->
            mainViewModel.purchaseMinutePack(pack = pack, onInsufficientPoints = onInsufficient)
        },
        onBuyMinutePackPlay = { pack ->
            val purchaseNotice = state.userProfile?.minutePackPurchaseRestrictionNotice(
                pack = pack,
                isAdmin = state.realStaffCapabilities.isAdmin,
                nowMs = state.nowClockMs
            )
            if (purchaseNotice != null) {
                state.scope.launch { state.snackbarHostState.showTopMessage(purchaseNotice) }
            } else {
                val hostActivity = context as? Activity
                if (hostActivity != null) {
                    state.playBillingManager.launchMinutePackPurchase(hostActivity, pack)
                }
            }
        },
        onOpenGiftMinutePack = { pack ->
            val giftNotice = if (!state.realStaffCapabilities.isAdmin) {
                state.userProfile?.featureRestrictionNotice(RestrictableFeature.GIFTING, state.nowClockMs)
            } else {
                null
            }
            if (giftNotice != null) {
                state.scope.launch { state.snackbarHostState.showTopMessage(giftNotice) }
            } else {
                state.giftMinutePackTarget = null
                state.giftMinutePackInitialPack = pack
                state.showGiftMinutePackDialog = true
            }
        },
        onUpgradeToProPlay = {
            val hostActivity = context as? Activity
            if (hostActivity != null) {
                state.playBillingManager.launchSubscription(hostActivity, ProTier.PRO)
            }
        },
        onUpgradeToVipProPlay = {
            val hostActivity = context as? Activity
            if (hostActivity != null) {
                state.playBillingManager.launchSubscription(hostActivity, ProTier.VIP_PRO)
            }
        },
        onActivateProWithPoints = {
            mainViewModel.activateProMembership(paidWithPoints = true, targetTier = ProTier.PRO)
        },
        onActivateVipProWithPoints = {
            mainViewModel.activateProMembership(paidWithPoints = true, targetTier = ProTier.VIP_PRO)
        },
        onCancelOwnMembership = { reason, onDone ->
            mainViewModel.cancelOwnMembershipAndRefund(reason = reason, onCompleted = onDone)
        },
        onBoostMyProfile = mainViewModel::boostMyProfile,
        onSelectOrBuyPttTheme = { theme, onInsufficientPoints ->
            mainViewModel.purchaseOrSelectPttTheme(
                theme = theme,
                onInsufficientPoints = onInsufficientPoints,
                onEquipped = {
                    com.example.ui.theme.AppThemePreferences.setPttAccentOverrideEnabled(context, true)
                }
            )
        },
        onSelectOrBuyPttChirp = mainViewModel::purchaseOrSelectPttChirp,
        onBuySpotlightFrame = mainViewModel::buySpotlightFrame,
        profileViews = profileViews,
        onUnlockProfileViewers = mainViewModel::unlockProfileViewers,
        onSetPriorityChirpOptIn = mainViewModel::setPriorityChirpOptIn,
        incomingReferral = incomingReferral,
        invitedReferrals = invitedReferrals,
        deviceTrialAlreadyClaimed = state.hasDeviceClaimedInviteTrial,
        onRedeemReferralCode = { code ->
            mainViewModel.redeemReferralCode(code, state.referralDeviceId)
        },
        onClaimReferralProMilestone = mainViewModel::claimReferralProMilestone,
        onRequestAgeVerification = { state.showAgeVerificationDialog = true },
        onSetDmPolicy = mainViewModel::setDmPolicy,
        onSetStoryFriendsOnly = mainViewModel::setStoryFriendsOnly,
        onSetHiddenFromDiscovery = mainViewModel::setHiddenFromDiscovery,
        vipHiddenNavTabs = state.userHiddenNavTabs,
        appConfigHiddenTabs = state.appConfig.hiddenTabs.toSet(),
        onToggleVipProHiddenTab = { tabKey: String, hidden: Boolean ->
            val updatedTabs = com.example.ui.theme.AppLayoutPreferences.setTabHidden(
                context = context,
                userId = state.currentUserId,
                tabKey = tabKey,
                hidden = hidden
            )
            mainViewModel.setVipProHiddenNavTabs(updatedTabs)
            val tabLabel = when (tabKey) {
                com.example.data.AppConfig.TAB_REELS -> "Reels"
                com.example.data.AppConfig.TAB_DISCOVER -> "Discovery"
                com.example.data.AppConfig.TAB_ROOMS -> "Rooms"
                else -> "Tab"
            }
            android.widget.Toast.makeText(
                context,
                if (hidden) "$tabLabel tab hidden" else "$tabLabel tab shown",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        },
        onKickPaidDmMember = mainViewModel::kickPaidDmMember,
        onSaveProfile = mainViewModel::updateProfile,
        onSelectVipProNameColor = mainViewModel::setVipProNameColor,
        onSaveBio = mainViewModel::updateBio,
        onChangeAppearanceStatus = { status ->
            PresenceCoordinator.onManualAppearanceStatusChanged(
                context = context,
                uid = state.currentUserId,
                status = status
            )
            val manualIdleSince = if (status == PresenceStatus.IDLE) {
                DirectMessageNotificationPrefs.getManualIdleSinceMillis(context, state.currentUserId)
            } else {
                0L
            }
            mainViewModel.setAppearanceStatus(status = status, idleSinceMillis = manualIdleSince)
        },
        onSignOut = {
            signOutFromVoxStage(
                credentialManager = state.credentialManager,
                scope = state.scope,
                onBeforeSignOut = {
                    com.example.media.AppConnectionShutdownManager.disconnectAllBeforeSignOut(context)
                }
            )
        },
        safetyBadgeCount = state.safetyBadgeCount,
        onOpenSafety = state::openSafetyCenter,
        realStaffCapabilities = state.realStaffCapabilities,
        realUserProfile = state.realUserProfile,
        adminPreviewMode = state.adminPreviewMode,
        onSelectAdminPreviewMode = mainViewModel::setAdminPreviewMode,
        onSaveAdminCustomIdentity = mainViewModel::setAdminCustomIdentity,
        canManageCompany = state.canManageCompany,
        isCompanySupervisor = state.isCompanySupervisor,
        onOpenCompanyConsole = {},
        onJoinCompanySubAccount = { subName, accessCode ->
            mainViewModel.claimCompanySubAccount(
                subNameInput = subName,
                accessCodeInput = accessCode,
                myEmail = state.initialEmail
            )
        },
        playBillingManager = state.playBillingManager,
        userEmailVerified = state.initialEmailVerified,
        directoryEntries = state.visibleDirectoryEntries,
        acceptedFriendIds = state.acceptedFriendIds,
        liveRoomHostIds = liveRoomHostIds,
        onGiftProPass = { targetUid, targetName, giftNote, onInsufficient, onGifted ->
            mainViewModel.giftProPassToUser(
                targetUserId = targetUid,
                targetName = targetName,
                giftNote = giftNote,
                onInsufficientPoints = onInsufficient,
                onGifted = onGifted
            )
        },
        onDeleteAccount = { onCompleted, onError ->
            val activeTid = LivePttSessionManager.activeThreadId.value
            if (!activeTid.isNullOrBlank()) {
                LivePttSessionManager.endPttSessionAndDisableInThread(context, activeTid)
            }
            mainViewModel.deleteOwnAccount(
                deviceHash = state.deviceHash,
                onCompleted = { hadReports ->
                    onCompleted(hadReports)
                    state.onRequestAdminRelogin()
                },
                onError = onError
            )
        },
        isRoomsTabHidden = state.appConfig.isRoomsTabHidden(),
        onReplyPostComment = { post, text, replyTo, onSent ->
            mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
        },
        onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
        onReportContent = mainViewModel::reportProfileContent,
        canNavigateBackTab = state.topTabHistory.isNotEmpty() || (state.currentRoute != null && state.currentRoute != ROUTE_CHATS),
        onNavigateBackTab = { state.stepBackTopTab() }
    )
}

@Composable
private fun SafetyRouteContent(state: VoxAppState) {
    val mainViewModel = state.mainViewModel
    val context = state.context
    val allAlerts by mainViewModel.allAlertsState.collectAsStateWithLifecycle()
    val staffInvites by mainViewModel.staffInvitesState.collectAsStateWithLifecycle()
    val massVoxMessages by mainViewModel.massVoxMessagesState.collectAsStateWithLifecycle()
    val refundReports by mainViewModel.refundReportsState.collectAsStateWithLifecycle()
    val perkGrants by mainViewModel.perkGrantsState.collectAsStateWithLifecycle()
    val allTransactions by mainViewModel.allTransactionsState.collectAsStateWithLifecycle()
    val allCreatorSubscriptions by mainViewModel.allCreatorSubscriptionsState.collectAsStateWithLifecycle()
    val officialVoxChatRoom by mainViewModel.officialVoxChatRoomState.collectAsStateWithLifecycle()
    val usageLimitHits by mainViewModel.usageLimitHitsState.collectAsStateWithLifecycle()
    val staffActionLogs by mainViewModel.staffActionLogsState.collectAsStateWithLifecycle()
    val isClearingStuckRoomUsers by mainViewModel.isClearingStuckRoomUsers.collectAsStateWithLifecycle()
    val playPendingOrFailedMinutePackCount by state.playBillingManager
        .pendingOrFailedMinutePackReceiptsCount
        .collectAsStateWithLifecycle()

    val liveRoomsList = (state.publicRoomsState as? UiState.Success)?.data.orEmpty()
    val resolvedVoxRoom = officialVoxChatRoom ?: liveRoomsList.firstOrNull { it.isOfficialVoxChatRoom() }

    SafetyScreen(
        reportsState = state.safetyReportsState,
        userProfile = state.userProfile,
        currentUserId = state.currentUserId,
        staffCapabilities = state.staffCapabilities,
        staffRoles = state.staffRoles,
        staffInvites = staffInvites,
        allUsers = state.allUsers,
        allAlerts = if (state.staffCapabilities.isAdmin) allAlerts else state.unreadAlerts,
        appConfig = state.appConfig,
        liveRooms = liveRoomsList,
        onResolveReport = { reportId, status, note, onFinished ->
            mainViewModel.resolveReport(
                reportId = reportId,
                status = status,
                note = note,
                onFinished = onFinished
            )
        },
        onUnblockUser = mainViewModel::unblockUser,
        onAddStaffInvite = mainViewModel::addStaffInvite,
        onToggleSupportInviteInvisible = mainViewModel::toggleSupportInviteInvisible,
        onRemoveSupportInvite = mainViewModel::removeSupportInvite,
        onToggleSupportRoleInvisible = mainViewModel::toggleSupportRoleInvisible,
        onSetUserStaffTier = mainViewModel::setUserStaffTier,
        onAdminEditUser = mainViewModel::adminEditUser,
        onToggleUserMessagingDisabled = mainViewModel::setUserMessagingDisabled,
        onSuspendUser = mainViewModel::suspendUser,
        onSendDirectAlert = mainViewModel::sendDirectAlert,
        onAdminEditAlert = mainViewModel::adminEditAlert,
        onAdminDeleteAlert = mainViewModel::adminDeleteAlert,
        onUpdateAppConfig = mainViewModel::updateAppConfig,
        onGrantGlobalVipPro = mainViewModel::grantGlobalVipProToAllUsers,
        onEndGlobalVipPro = mainViewModel::endGlobalVipProForAllUsers,
        onSendUserToRoom = mainViewModel::sendUserToRoom,
        directoryEntries = state.directoryEntries,
        onSendUserToSupportChat = mainViewModel::sendUserToSupportChat,
        appBroadcasts = state.appBroadcasts,
        onSendAppBroadcast = mainViewModel::sendAppBroadcastToAllUsers,
        massVoxMessages = massVoxMessages,
        onSendMassVoxDm = mainViewModel::sendMassVoxPrivateMessage,
        onEditMassVoxMessage = mainViewModel::editMassVoxMessage,
        onDeleteMassVoxMessage = mainViewModel::deleteMassVoxMessage,
        onClearMassVoxHistory = mainViewModel::clearMassVoxMessageHistory,
        onDeleteAppBroadcast = mainViewModel::deleteAppBroadcast,
        onBack = { state.stepBackOneScreen() },
        moderationFiles = state.allModerationFiles,
        onObserveUserFileNotes = mainViewModel::observeUserFileNotes,
        onAddStaffNoteToUserFile = { uid, name, text, onSaved ->
            mainViewModel.addStaffNoteToUserFile(
                targetUserId = uid,
                targetName = name,
                noteText = text,
                onSaved = onSaved
            )
        },
        onUpdateUserFileNote = mainViewModel::updateUserFileNote,
        onDeleteUserFileNote = mainViewModel::deleteUserFileNote,
        onResolveInvestigation = mainViewModel::resolveUserInvestigation,
        suspensionRequests = state.suspensionRequests,
        onSubmitSuspensionRequest = { uid, name, reason, onSubmitted ->
            mainViewModel.submitSupportSuspensionRequest(
                targetUserId = uid,
                targetName = name,
                reason = reason,
                onSubmitted = onSubmitted
            )
        },
        onAdminReviewSuspensionRequest = mainViewModel::adminReviewSuspensionRequest,
        refundReports = refundReports,
        perkGrants = perkGrants,
        adminNotifications = state.visibleAdminNotifications,
        allTransactions = allTransactions,
        allCreatorSubscriptions = allCreatorSubscriptions,
        onIssueRefund = { uid, name, refundType, itemLabel, amountCents, txId, subId, reason, onIssued ->
            mainViewModel.issueRefund(
                targetUserId = uid,
                targetName = name,
                refundType = refundType,
                itemLabel = itemLabel,
                amountCents = amountCents,
                transactionId = txId,
                subscriptionId = subId,
                reason = reason,
                onIssued = onIssued
            )
        },
        onReverseUserGift = { tx, mode, reason, onFinished ->
            mainViewModel.reverseUserGiftToSender(
                transaction = tx,
                returnMode = mode,
                reason = reason,
                onFinished = onFinished
            )
        },
        onProcessPlayChargeback = { uid, name, orderId, amountCents, pointsToClaw, reason, onFinished ->
            mainViewModel.processGooglePlayRefundOrChargeback(
                targetUserId = uid,
                targetName = name,
                playOrderId = orderId,
                refundedAmountCents = amountCents,
                pointsToClawBack = pointsToClaw,
                reason = reason,
                onFinished = onFinished
            )
        },
        onResolveRefundAbuseFlag = { uid, restorePts ->
            mainViewModel.resolveRefundAbuseFlag(
                targetUserId = uid,
                restoreFrozenPoints = restorePts
            )
        },
        onAcknowledgeRefundReport = mainViewModel::acknowledgeRefundReport,
        onMarkAdminNotificationRead = mainViewModel::markAdminNotificationRead,
        onResolveDmHelpNotification = mainViewModel::resolveDmHelpNotification,
        onAcknowledgePersonalAlert = mainViewModel::acknowledgeAlert,
        isAppOwner = state.isAppOwner,
        onReportOwnerTamperAttempt = mainViewModel::reportAppOwnerProtectionAttempt,
        onGrantAppPerk = mainViewModel::grantAppPerk,
        realStaffCapabilities = state.realStaffCapabilities,
        realUserProfile = state.realUserProfile,
        adminPreviewMode = state.adminPreviewMode,
        onSelectAdminPreviewMode = mainViewModel::setAdminPreviewMode,
        onSaveAdminCustomIdentity = mainViewModel::setAdminCustomIdentity,
        businessHelpThreads = state.businessHelpThreads,
        onEnterBusinessHelpDm = { thread, invisible ->
            val cleanId = thread.id.trim()
            if (cleanId.isNotBlank()) {
                DirectChatFastCache.putThread(state.currentUserId, thread)
                state.navigateForward(dmRoute(cleanId, invisible))
            }
        },
        onEnterReportedGroupDmById = { threadId, invisible ->
            val cleanId = threadId.trim()
            if (cleanId.isNotBlank()) {
                val liveMatch = state.businessHelpThreads.firstOrNull { it.id == cleanId }
                if (liveMatch != null) {
                    DirectChatFastCache.putThread(state.currentUserId, liveMatch)
                } else if (DirectChatFastCache.getThread(state.currentUserId, cleanId)?.hasStaffAccessOpen() == false) {
                    DirectChatFastCache.removeThread(state.currentUserId, cleanId)
                }
                state.navigateForward(dmRoute(cleanId, invisible))
            }
        },
        onEndBusinessHelp = mainViewModel::endBusinessStaffHelp,
        onLoadUserProfileForRestrictions = mainViewModel::fetchUserProfileOnce,
        onUpdateUserFeatureRestrictions = mainViewModel::updateUserFeatureRestrictions,
        onRemoveUserFromBusinessAccount = { ownerId, uid, name, reportId ->
            mainViewModel.staffRemoveUserFromBusinessAccount(
                businessOwnerId = ownerId,
                targetUserId = uid,
                targetName = name,
                reason = "Removed from Business Account following safety review",
                reportId = reportId
            )
        },
        onAdminBanReportedDevice = mainViewModel::adminBanReportedUserDevice,
        onSubmitBusinessApprovalRequest = { uid, name, action, reason, onSubmitted ->
            mainViewModel.submitSupportSuspensionRequest(
                targetUserId = uid,
                targetName = name,
                reason = reason,
                requestType = action.requestType,
                isBusinessAccount = true,
                onSubmitted = onSubmitted
            )
        },
        onAdminRevokeBusinessAccount = mainViewModel::adminRevokeBusinessAccount,
        officialVoxChatRoom = resolvedVoxRoom,
        onUpdateOfficialVoxChat = mainViewModel::updateOfficialVoxChatControls,
        onOpenOfficialVoxChat = {
            if (resolvedVoxRoom != null) {
                state.navigateForward("room/${resolvedVoxRoom.id}")
            }
        },
        supportTickets = state.supportTickets,
        onCreateSupportTicket = mainViewModel::createSupportTicket,
        onReplyToSupportTicket = mainViewModel::respondToSupportTicket,
        onEditSupportTicket = mainViewModel::editSupportTicket,
        onDeleteSupportTicket = mainViewModel::deleteSupportTicket,
        onCloseSupportTicket = mainViewModel::closeMySupportTicket,
        onStartChatWithUser = { otherUid, otherName, otherColor, otherTier ->
            mainViewModel.startPrivateChat(
                otherUserId = otherUid,
                otherName = otherName,
                otherColorHex = otherColor,
                otherTier = otherTier,
                onThreadReady = { threadId -> state.navigateForward(dmRoute(threadId, false)) }
            )
        },
        onAdminRemoveUserSuspension = { targetUid, targetName ->
            mainViewModel.adminRemoveUserSuspension(targetUserId = targetUid, targetName = targetName)
        },
        deviceRecords = state.allDeviceRecords,
        onAdminResolveDeletedFile = mainViewModel::adminResolveDeletedAccountFile,
        onStaffGrantFlaggedDeviceAccess = { devHash, returningName ->
            mainViewModel.staffGrantFlaggedDeviceAccess(deviceHash = devHash, returningUserName = returningName)
        },
        onStaffMarkFlaggedDeviceRestricted = mainViewModel::staffMarkFlaggedDeviceRestricted,
        onStaffBanFlaggedReturningUser = mainViewModel::staffBanFlaggedReturningUser,
        onStaffLiftDeviceSuspension = { devHash, targetUid, targetName ->
            mainViewModel.staffLiftDeviceSuspension(
                deviceHash = devHash,
                targetUserId = targetUid,
                targetName = targetName
            )
        },
        usageLimitHits = usageLimitHits,
        onDeleteUsageLimitHit = mainViewModel::deleteUsageLimitHit,
        staffActionLogs = staffActionLogs,
        globalChatNotice = state.globalChatNotice,
        onPublishGlobalChatNotice = mainViewModel::publishGlobalChatNotice,
        onClearGlobalChatNotice = { mainViewModel.clearGlobalChatNotice() },
        onOpenUserProfile = state::openUserProfile,
        onLoadUserCurrentSessions = mainViewModel::loadUserCurrentSessions,
        onStartOwnerInvisiblePttListenIn = { threadId, title ->
            mainViewModel.startOwnerInvisiblePttListenIn(context = context, threadId = threadId, title = title)
        },
        onLoadUserDirectThreadsInvisible = mainViewModel::loadUserDirectThreadsInvisible,
        onLoadDirectThreadMessagesInvisible = mainViewModel::loadDirectThreadMessagesInvisible,
        playPendingOrFailedMinutePackCount = playPendingOrFailedMinutePackCount,
        activeStories = state.activeStories,
        allDirectThreads = state.allDirectThreads,
        onOpenLiveRoom = { roomId ->
            if (roomId.isNotBlank()) {
                state.navigateForward("room/$roomId")
            }
        },
        isClearingStuckRoomUsers = isClearingStuckRoomUsers,
        onClearStuckRoomUsers = {
            mainViewModel.clearStuckUsersInAllRooms(
                extraRooms = listOfNotNull(resolvedVoxRoom)
            )
        },
        onRunOwnerGreenLightCheck = {
            com.example.ui.components.OwnerGreenLightChecker.runAllChecks(
                context = context,
                playBillingManager = state.playBillingManager
            )
        },
        onReconnectPlayBilling = {
            state.playBillingManager.startConnection()
        }
    )
}

@Composable
private fun DirectChatRouteContent(
    state: VoxAppState,
    threadId: String,
    initialInvisible: Boolean
) {
    val mainViewModel = state.mainViewModel
    val context = state.context
    val isViewingDmsBlockedHere = !state.realStaffCapabilities.isAdmin &&
        state.userProfile?.isFeatureRestricted(RestrictableFeature.VIEW_DMS, state.nowClockMs) == true
    if (isViewingDmsBlockedHere) {
        val dmRestrictNotice = state.userProfile?.featureRestrictionNotice(
            RestrictableFeature.VIEW_DMS,
            state.nowClockMs
        ) ?: "Viewing Direct Messages has been restricted by an App Admin."
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            VoxEmptyStateCard(
                icon = Icons.Rounded.Lock,
                title = "Direct Messages Restricted",
                subtitle = dmRestrictNotice,
                actionLabel = "Go Back",
                actionTestTag = "dm_restricted_go_back_button",
                onActionClick = { state.stepBackOneScreen() },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("dm_view_restricted_screen")
            )
        }
        return
    }
    if (threadId.isBlank() || state.currentUserId.isBlank()) return

    val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()
    val dmViewModel: DirectChatViewModel = viewModel(
        key = "dm_${state.currentUserId}_$threadId",
        factory = viewModelFactory {
            initializer {
                val db = runCatching {
                    resolveFirestoreInstance(context, state.firestoreDatabaseId)
                }.getOrElse {
                    resolveFirestoreInstance(context, "(default)")
                }
                DirectChatViewModel(
                    context = context,
                    repository = VoxStageRepository(db),
                    currentUserId = state.currentUserId,
                    threadId = threadId,
                    initialInvisibleOwnerMode = initialInvisible
                )
            }
        }
    )
    val activeProfile = state.userProfile ?: UserProfile(
        userId = state.currentUserId,
        displayName = state.initialDisplayName.ifBlank { "Studio Host" }
    )
    val myAllDirectThreads = state.allDirectThreads
    val matchedDmThread = myAllDirectThreads.firstOrNull { it.id == threadId }
    val initialOtherPhotoBase64 = if (
        matchedDmThread != null &&
        !matchedDmThread.isGroup &&
        !matchedDmThread.voxOfficial
    ) {
        state.directoryPhotoByUid[matchedDmThread.otherUserId(state.currentUserId)].orEmpty()
    } else {
        ""
    }

    DirectChatScreen(
        viewModel = dmViewModel,
        userProfile = activeProfile,
        myStaffTier = state.staffCapabilities.tier,
        otherPhotoBase64 = initialOtherPhotoBase64,
        directoryEntries = state.directoryEntries,
        friendships = state.friendships,
        allDirectThreads = myAllDirectThreads,
        onAddUserToChat = { targetThread, addedUser ->
            mainViewModel.addUserToPrivateChat(
                currentThread = targetThread,
                addedUser = addedUser,
                onOpenThread = { nextThreadId -> state.navigateForward(dmRoute(nextThreadId, false)) }
            )
        },
        onBlockContact = { targetUid, targetName -> mainViewModel.blockContact(targetUid, targetName) },
        onUnblockContact = mainViewModel::unblockUser,
        onSendFriendRequest = mainViewModel::sendFriendRequest,
        onAcceptFriendRequest = state::handleAcceptFriendRequest,
        onOpenPrivateMessage = { otherUid, otherName, otherColor, otherTier ->
            mainViewModel.startPrivateChat(
                otherUserId = otherUid,
                otherName = otherName,
                otherColorHex = otherColor,
                otherTier = otherTier,
                onThreadReady = { nextThreadId -> state.navigateForward(dmRoute(nextThreadId, false)) }
            )
        },
        onOpenUserProfile = state::openUserProfile,
        onOpenBuyPoints = state::openProfileBuyPoints,
        onToggleDnd = state::handleToggleDoNotDisturb,
        myCompanySubAccount = null,
        onSendWarning = { targetUid, targetName, warningMsg ->
            mainViewModel.sendDirectAlert(
                targetUserId = targetUid,
                targetName = targetName,
                title = "Official Staff Warning",
                message = warningMsg,
                severity = AlertSeverity.WARNING
            )
        },
        initialInvisibleOwnerMode = initialInvisible,
        activeStories = state.activeStories,
        recentPosts = (recentPostsState as? UiState.Success)?.data.orEmpty(),
        onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
        onOpenPost = { post -> state.openPostViewer(post, openComments = false) },
        onReactToStory = mainViewModel::togglePostReaction,
        onLikeStory = mainViewModel::toggleLikePost,
        onDeleteStory = mainViewModel::deleteProfilePost,
        onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
        onObserveStoryComments = mainViewModel::observePostComments,
        onAddStoryComment = mainViewModel::addPostComment,
        onReplyStoryComment = { post, text, replyTo, onSent ->
            mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
        },
        onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
        onEditStoryComment = mainViewModel::editPostComment,
        onDeleteStoryComment = mainViewModel::deletePostComment,
        onReportStoryContent = mainViewModel::reportProfileContent,
        onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
            mainViewModel.sendQuickStoryReplyToAuthor(
                authorUserId = authorId,
                authorName = authorName,
                authorColorHex = authorColor,
                authorTier = authorTier,
                storyCaptionSnippet = snippet,
                replyText = replyText,
                onResult = cb
            )
        },
        onBack = { state.stepBackOneScreen() }
    )
}

@Composable
private fun RoomRouteContent(
    state: VoxAppState,
    roomId: String
) {
    if (roomId.isBlank()) return
    val mainViewModel = state.mainViewModel
    val context = state.context
    val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()

    val roomViewModel: RoomViewModel = viewModel(
        key = "room_${state.currentUserId}_$roomId",
        factory = viewModelFactory {
            initializer {
                val db = resolveFirestoreInstance(context, state.firestoreDatabaseId)
                RoomViewModel(
                    context = context,
                    repository = VoxStageRepository(db),
                    currentUserId = state.currentUserId,
                    roomId = roomId,
                    initialStaffCapabilities = state.staffCapabilities
                )
            }
        }
    )
    val activeProfile = state.userProfile ?: UserProfile(
        userId = state.currentUserId,
        displayName = state.initialDisplayName.ifBlank { "Studio Host" }
    )
    val liveRoomsList = (state.publicRoomsState as? UiState.Success)?.data.orEmpty()

    RoomScreen(
        viewModel = roomViewModel,
        userProfile = activeProfile,
        staffCapabilities = state.staffCapabilities,
        availableRooms = liveRoomsList,
        directoryEntries = state.directoryEntries,
        friendships = state.friendships,
        onSendFriendRequest = mainViewModel::sendFriendRequest,
        onAcceptFriendRequest = state::handleAcceptFriendRequest,
        onOpenPrivateMessage = { otherUid, otherName, otherColor, otherTier ->
            mainViewModel.startPrivateChat(
                otherUserId = otherUid,
                otherName = otherName,
                otherColorHex = otherColor,
                otherTier = otherTier,
                onThreadReady = { nextThreadId -> state.navigateForward(dmRoute(nextThreadId, false)) }
            )
        },
        onOpenUserProfile = state::openUserProfile,
        activeStories = state.activeStories,
        recentPosts = (recentPostsState as? UiState.Success)?.data.orEmpty(),
        onLoadUserRecentPosts = mainViewModel::fetchRecentPostsForUser,
        onOpenPost = { post -> state.openPostViewer(post, openComments = false) },
        onReactToStory = mainViewModel::togglePostReaction,
        onLikeStory = mainViewModel::toggleLikePost,
        onDeleteStory = mainViewModel::deleteProfilePost,
        onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
        onObserveStoryComments = mainViewModel::observePostComments,
        onAddStoryComment = mainViewModel::addPostComment,
        onReplyStoryComment = { post, text, replyTo, onSent ->
            mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
        },
        onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
        onEditStoryComment = mainViewModel::editPostComment,
        onDeleteStoryComment = mainViewModel::deletePostComment,
        onReportStoryContent = mainViewModel::reportProfileContent,
        onQuickReplyToStoryAuthor = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
            mainViewModel.sendQuickStoryReplyToAuthor(
                authorUserId = authorId,
                authorName = authorName,
                authorColorHex = authorColor,
                authorTier = authorTier,
                storyCaptionSnippet = snippet,
                replyText = replyText,
                onResult = cb
            )
        },
        onExitRoom = { state.stepBackOneScreen() }
    )
}

@Composable
private fun UserProfileRouteContent(
    state: VoxAppState,
    targetUid: String
) {
    if (targetUid.isBlank()) return
    val mainViewModel = state.mainViewModel
    val context = state.context
    val mySubscriptions by mainViewModel.mySubscriptionsState.collectAsStateWithLifecycle()

    val userProfileViewModel: UserProfileViewModel = viewModel(
        key = "user_${state.currentUserId}_$targetUid",
        factory = viewModelFactory {
            initializer {
                val db = resolveFirestoreInstance(context, state.firestoreDatabaseId)
                UserProfileViewModel(
                    repository = VoxStageRepository(db),
                    currentUserId = state.currentUserId,
                    targetUserId = targetUid
                )
            }
        }
    )
    val targetFriendship = state.friendships.firstOrNull {
        it.otherUserId(state.currentUserId) == targetUid
    }
    val targetSub = mySubscriptions.firstOrNull {
        it.creatorId == targetUid && it.isCurrentlyActive()
    }

    UserProfileScreen(
        viewModel = userProfileViewModel,
        staffCapabilities = state.staffCapabilities,
        friendship = targetFriendship,
        myPointsBalance = state.userProfile?.pointsBalance ?: 0L,
        activeSubscription = targetSub,
        viewerIsAdultVerified = state.viewerIsAdultVerified,
        isProcessingWallet = state.isWalletBusy,
        onRequestAgeVerification = { state.showAgeVerificationDialog = true },
        onBack = { state.stepBackOneScreen() },
        onOpenUserProfile = state::openUserProfile,
        onMessageUser = { otherUid, otherName, otherColor, otherTier ->
            mainViewModel.startPrivateChat(
                otherUserId = otherUid,
                otherName = otherName,
                otherColorHex = otherColor,
                otherTier = otherTier,
                onThreadReady = { threadId -> state.navigateForward(dmRoute(threadId, false)) }
            )
        },
        onSendFriendRequest = mainViewModel::sendFriendRequest,
        onAcceptFriendRequest = state::handleAcceptFriendRequest,
        onRemoveOrDeclineFriendship = mainViewModel::removeOrDeclineFriendship,
        onUnlockPost = mainViewModel::unlockProfilePost,
        onBoostPost = mainViewModel::boostProfilePost,
        onObservePostComments = mainViewModel::observePostComments,
        onAddPostComment = mainViewModel::addPostComment,
        onEditPostComment = mainViewModel::editPostComment,
        onDeletePostComment = mainViewModel::deletePostComment,
        onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
        onExternalSharePost = mainViewModel::recordExternalPostShare,
        onSubscribeCreator = mainViewModel::subscribeToCreator,
        onOpenBuyPoints = state::openProfileBuyPoints,
        supportStaffMembers = state.directoryEntries.filter { it.tierEnum().isStaff() },
        directoryEntries = state.directoryEntries,
        viewerProfile = state.userProfile,
        onGiftProPass = { targetUserId, targetName, giftNote, onInsufficient, onGifted ->
            mainViewModel.giftProPassToUser(
                targetUserId = targetUserId,
                targetName = targetName,
                giftNote = giftNote,
                onInsufficientPoints = onInsufficient,
                onGifted = onGifted
            )
        },
        onReplyPostComment = { post, text, replyTo, onSent ->
            mainViewModel.addPostCommentReply(post, text, replyTo, onSent)
        },
        onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
        onReportContent = mainViewModel::reportProfileContent
    )
}
