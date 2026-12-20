package com.example

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhonelinkRing
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AlertSeverity
import com.example.data.DirectThread
import com.example.data.LiveDisplayNameRegistry
import com.example.data.Reel
import com.example.data.RestrictableFeature
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserSex
import com.example.data.VoxStageRepository
import com.example.media.ActiveRoomSessionManager
import com.example.media.CallRingtoneEngine
import com.example.media.FloatingVideoSourceType
import com.example.media.GlobalFloatingVideoManager
import com.example.media.LivePttSessionManager
import com.example.media.LockScreenPttActivity
import com.example.media.PreparedReelVideo
import com.example.media.PrivateVoiceCallSessionManager
import com.example.media.PttReplayPrefs
import com.example.media.ReelVideoHelper
import com.example.media.RemoteVideoStream
import com.example.media.UsageQuotaManager
import com.example.media.VoiceNotePlayer
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.FriendCustomizationPrefs
import com.example.notifications.VolVttIncomingDmBannerEvent
import com.example.security.MessageSpamTracker
import com.example.security.PriorityChirpRateLimiter
import com.example.ui.components.ActiveSessionPillKind
import com.example.ui.components.AddUserToDirectThreadDialog
import com.example.ui.components.AgeVerificationDialog
import com.example.ui.components.DndMissedSummaryDialog
import com.example.ui.components.FloatingPttOverlayBubble
import com.example.ui.components.FloatingResizableMultiCameraWindow
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.GiftMinutePackDialog
import com.example.ui.components.LegalPolicyConfig
import com.example.ui.components.LimitHitUpgradeDialog
import com.example.ui.components.MandatoryPolicyAgreementDialog
import com.example.ui.components.MiniUserPhotosDialog
import com.example.ui.components.MiniUserPostsDialog
import com.example.ui.components.NewUserPermissionsSetupDialog
import com.example.ui.components.NotificationPostViewerDialog
import com.example.ui.components.OwnerInvisiblePttListenBar
import com.example.ui.components.PersistentActiveSessionPill
import com.example.ui.components.PersistentSessionPillState
import com.example.ui.components.PipFullBleedFloatingVideoOverlay
import com.example.ui.components.PolicyAcceptancePrefs
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.QuickCreateMode
import com.example.ui.components.QuickCreatePostSheet
import com.example.ui.components.QuickCreateReelConfig
import com.example.ui.components.ReconnectingAudioPill
import com.example.ui.components.ReelCameraRecorderDialog
import com.example.ui.components.ReelStudioEditorDialog
import com.example.ui.components.ReturningReportedDeviceLockOverlay
import com.example.ui.components.RoomVideoStreamEntry
import com.example.ui.components.StaffUserQuickController
import com.example.ui.components.StaffUserQuickControlsDialogHost
import com.example.ui.components.SuspendedAccountLoginPopup
import com.example.ui.components.ThemedInAppNotificationDialog
import com.example.ui.components.TopSnackbarOverlay
import com.example.ui.components.UserStoryGroup
import com.example.ui.components.VolVttIncomingMessageBanner
import com.example.ui.components.VolumeDownVoiceNoteTargetPill
import com.example.ui.components.VoxCompactDialog
import com.example.ui.components.VoxCompactDialogFooter
import com.example.ui.components.VoxCompactDialogHeader
import com.example.ui.components.VoxLayoutTopAccentStrip
import com.example.ui.components.VoxQuickStartPrefs
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.showTopMessage
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.LocalAppLayout
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxTheme
import com.example.viewmodel.DmVideoJoinMode
import com.example.viewmodel.PendingDmVideoJoinStore
import com.google.firebase.auth.FirebaseAuth
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.RemoteVideoTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@Composable
internal fun BoxScope.VoxAppGlobalOverlays(
    state: VoxAppState,
    showCreateReelNavButton: Boolean,
    staffUserQuickController: StaffUserQuickController,
    disguisedAdminUserIds: Set<String>,
    effectiveStaffTiersByUserId: Map<String, StaffTier>
) {
    val isAnyPrivateVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val activePrivateCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()

    val incomingVoiceCallThread = remember(
        state.allDirectThreads,
        state.currentUserId,
        state.nowClockMs,
        state.isSuspendedNow,
        state.isCompanySubAccountLockedOut,
        state.isClearingOnLogin,
        state.isDndActive,
        isAnyPrivateVoiceCallActive,
        activePrivateCallThreadId
    ) {
        if (state.isClearingOnLogin || state.isSuspendedNow || state.isCompanySubAccountLockedOut || state.isDndActive) {
            null
        } else {
            state.allDirectThreads.firstOrNull { thread ->
                !(isAnyPrivateVoiceCallActive && activePrivateCallThreadId == thread.id) &&
                    thread.isIncomingVoiceCallRingingFor(state.currentUserId, state.nowClockMs)
            }
        }
    }

    LaunchedEffect(incomingVoiceCallThread?.voiceCallId) {
        val callId = incomingVoiceCallThread?.voiceCallId
        val callerId = incomingVoiceCallThread?.voiceCallCallerId.orEmpty()
        if (!callId.isNullOrBlank()) {
            CallRingtoneEngine.startIncomingRing(state.context, callId, callerUserId = callerId)
        } else {
            CallRingtoneEngine.stopIncomingRing()
        }
    }

    VoxAppQuickCreateOverlays(state = state, showCreateReelNavButton = showCreateReelNavButton)
    VoxAppAlertAndBroadcastDialogs(state = state)
    VoxAppSuspendedAndLockOverlays(state = state)
    VoxAppLiveSessionPillsAndBanners(
        state = state,
        incomingVoiceCallThread = incomingVoiceCallThread
    )
    VoxAppFloatingVideoOverlay(state = state)
    VoxAppPttAndCallConfirmDialogs(state = state)
    val pttIsConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val pttActiveThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val incomingLivePttInviteThread = remember(
        state.allDirectThreads,
        state.currentUserId,
        state.nowClockMs,
        state.isSuspendedNow,
        state.isCompanySubAccountLockedOut,
        state.isClearingOnLogin,
        state.isDndActive,
        pttIsConnected,
        pttActiveThreadId,
        incomingVoiceCallThread
    ) {
        if (state.isClearingOnLogin ||
            state.isSuspendedNow ||
            state.isCompanySubAccountLockedOut ||
            state.isDndActive ||
            incomingVoiceCallThread != null
        ) {
            null
        } else {
            state.allDirectThreads.firstOrNull { thread ->
                !(pttIsConnected && pttActiveThreadId == thread.id) &&
                    thread.isIncomingLivePttInviteFor(state.currentUserId, state.nowClockMs)
            }
        }
    }

    val incomingPttInvitesV2 by com.example.media.LivePttInviteCoordinator.incomingInvites.collectAsStateWithLifecycle()
    val activeIncomingPttInviteV2 = remember(
        incomingPttInvitesV2,
        state.currentUserId,
        state.isClearingOnLogin,
        state.isSuspendedNow,
        state.isCompanySubAccountLockedOut,
        state.isDndActive,
        pttIsConnected,
        pttActiveThreadId,
        incomingVoiceCallThread
    ) {
        if (state.isClearingOnLogin ||
            state.isSuspendedNow ||
            state.isCompanySubAccountLockedOut ||
            state.isDndActive ||
            incomingVoiceCallThread != null
        ) {
            null
        } else {
            incomingPttInvitesV2.firstOrNull { inv ->
                !(pttIsConnected && pttActiveThreadId == inv.dmId) &&
                    inv.isPendingForRecipient(state.currentUserId)
            }
        }
    }

    VoxAppIncomingCallOverlay(
        state = state,
        ringingThread = incomingVoiceCallThread
    )
    VoxAppIncomingLivePttInviteOverlay(
        state = state,
        inviteThread = if (activeIncomingPttInviteV2 == null) incomingLivePttInviteThread else null,
        effectiveStaffTiersByUserId = effectiveStaffTiersByUserId
    )
    if (activeIncomingPttInviteV2 != null) {
        val inviteActionBusyState = remember(activeIncomingPttInviteV2.id) {
            androidx.compose.runtime.mutableStateOf(false)
        }
        val myDisplayNameForInvite = state.userProfile?.effectiveDisplayName()?.ifBlank { null }
            ?: state.initialDisplayName.ifBlank { "Member" }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .widthIn(max = 520.dp)
        ) {
            com.example.ui.components.LivePttIncomingInviteCard(
                invite = activeIncomingPttInviteV2,
                isBusy = inviteActionBusyState.value,
                onAccept = {
                    inviteActionBusyState.value = true
                    state.scope.launch {
                        com.example.media.LivePttInviteCoordinator.respondToInvite(
                            context = state.context,
                            inviteId = activeIncomingPttInviteV2.id,
                            response = com.example.data.PttInvite.RESPONSE_ACCEPTED,
                            myUid = state.currentUserId,
                            myDisplayName = myDisplayNameForInvite
                        ).onSuccess {
                            if (state.currentViewedDmThreadId != activeIncomingPttInviteV2.dmId) {
                                state.navigateForward(dmRoute(activeIncomingPttInviteV2.dmId))
                            }
                            state.snackbarHostState.showTopMessage(
                                "Joined Live PTT with ${activeIncomingPttInviteV2.displayTitle()}"
                            )
                        }.onFailure { err ->
                            inviteActionBusyState.value = false
                            state.snackbarHostState.showTopMessage(
                                err.message ?: "Could not accept Live PTT request."
                            )
                        }
                    }
                },
                onReject = {
                    inviteActionBusyState.value = true
                    state.scope.launch {
                        com.example.media.LivePttInviteCoordinator.respondToInvite(
                            context = state.context,
                            inviteId = activeIncomingPttInviteV2.id,
                            response = com.example.data.PttInvite.RESPONSE_REJECTED,
                            myUid = state.currentUserId,
                            myDisplayName = myDisplayNameForInvite
                        )
                        state.snackbarHostState.showTopMessage("Declined Live PTT request.")
                    }
                },
                onLeaveVoiceNote = {
                    inviteActionBusyState.value = true
                    state.scope.launch {
                        com.example.media.LivePttInviteCoordinator.respondToInvite(
                            context = state.context,
                            inviteId = activeIncomingPttInviteV2.id,
                            response = com.example.data.PttInvite.RESPONSE_VOICE_NOTE,
                            myUid = state.currentUserId,
                            myDisplayName = myDisplayNameForInvite
                        )
                        // Open quick voice-note recorder directly for this DM thread.
                        if (state.currentViewedDmThreadId == activeIncomingPttInviteV2.dmId) {
                            com.example.media.LivePttInviteCoordinator.requestInAppQuickVoiceNote(
                                activeIncomingPttInviteV2.dmId
                            )
                        } else {
                            state.context.startActivity(
                                com.example.media.QuickVoiceNoteReplyActivity.createIntent(
                                    context = state.context,
                                    dmId = activeIncomingPttInviteV2.dmId,
                                    inviteId = activeIncomingPttInviteV2.id,
                                    recipientLabel = activeIncomingPttInviteV2.displayTitle(),
                                    responseAlreadyRecorded = true
                                )
                            )
                        }
                    }
                }
            )
        }
    }
    VoxAppIncomingLiveVideoOverlay(
        state = state,
        incomingVoiceCallThread = incomingVoiceCallThread
    )
    VoxAppGlobalDialogsAndViewers(
        state = state,
        staffUserQuickController = staffUserQuickController,
        disguisedAdminUserIds = disguisedAdminUserIds,
        effectiveStaffTiersByUserId = effectiveStaffTiersByUserId
    )

    TopSnackbarOverlay(
        hostState = state.snackbarHostState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
}

@Composable
private fun VoxAppQuickCreateOverlays(
    state: VoxAppState,
    showCreateReelNavButton: Boolean
) {
    BackHandler(
        enabled = state.showGlobalQuickCreateSheet ||
            state.showReelCameraRecorder ||
            state.pendingCreateReelMedia != null
    ) {
        when {
            state.pendingCreateReelMedia != null && !state.isUploadingReel -> state.pendingCreateReelMedia = null
            state.showReelCameraRecorder -> state.showReelCameraRecorder = false
            state.showGlobalQuickCreateSheet && !state.isPreparingReelMedia -> state.showGlobalQuickCreateSheet = false
        }
    }

    if (state.showGlobalQuickCreateSheet && showCreateReelNavButton) {
        val reelsState by state.mainViewModel.reelsState.collectAsStateWithLifecycle()
        val myReelsPostedTodayCount = remember(reelsState, state.currentUserId) {
            val loaded = (reelsState as? UiState.Success)?.data.orEmpty()
            val sinceMs = System.currentTimeMillis() - 86_400_000L
            loaded.count { reel ->
                reel.authorId == state.currentUserId && (reel.createdAt?.toDate()?.time ?: 0L) >= sinceMs
            }
        }
        val reelProfile = state.userProfile ?: UserProfile(userId = state.currentUserId)
        GlobalQuickCreateSheetHost(
            initialMode = state.globalQuickCreateMode,
            isPublishingPost = state.isPublishingPost,
            viewerIsAdultVerified = state.viewerIsAdultVerified,
            userProfile = state.userProfile,
            staffTier = state.staffCapabilities.tier,
            onRequestAgeVerification = { state.showAgeVerificationDialog = true },
            onCreatePost = state.mainViewModel::createProfilePost,
            onInsufficientPointsForBoost = state::openProfileBuyPoints,
            onCreateStory = state.mainViewModel::createStory,
            reelCreateConfig = QuickCreateReelConfig(
                postedTodayCount = myReelsPostedTodayCount,
                dailyLimit = reelProfile.dailyReelPostLimit(state.staffCapabilities.tier),
                tierLabel = reelProfile.reelTierLabel(state.staffCapabilities.tier),
                isPreparingMedia = state.isPreparingReelMedia,
                onRecordReel = {
                    state.showGlobalQuickCreateSheet = false
                    state.showReelCameraRecorder = true
                },
                onUploadVideoReel = { state.launchReelVideoPicker?.invoke() },
                onCreatePhotoReel = { state.launchReelPhotosPicker?.invoke() },
                onOpenUpgrade = {
                    state.showGlobalQuickCreateSheet = false
                    state.openProfileBuyPoints()
                }
            ),
            onDismiss = {
                if (!state.isPreparingReelMedia) state.showGlobalQuickCreateSheet = false
            }
        )
    }

    if (state.showReelCameraRecorder && showCreateReelNavButton) {
        ReelCameraRecorderDialog(
            onDismiss = { state.showReelCameraRecorder = false },
            onVideoRecorded = { recordedFile ->
                state.showReelCameraRecorder = false
                state.isPreparingReelMedia = true
                state.scope.launch {
                    val result = ReelVideoHelper.prepareRecordedVideoFileForUpload(state.context, recordedFile)
                    state.isPreparingReelMedia = false
                    result.onSuccess { prepared ->
                        state.pendingCreateReelMedia = prepared
                    }.onFailure { err ->
                        state.snackbarHostState.showTopMessage(err.message ?: "Could not prepare recorded Reel.")
                    }
                }
            }
        )
    }

    val createReelMedia = state.pendingCreateReelMedia
    if (createReelMedia != null && showCreateReelNavButton) {
        ReelStudioEditorDialog(
            isEditMode = false,
            mediaType = createReelMedia.mediaType,
            durationSec = createReelMedia.durationSec,
            previewThumbnailBase64 = createReelMedia.thumbnailBase64,
            photoSlideFramesBase64 = if (createReelMedia.mediaType.equals(Reel.MEDIA_TYPE_PHOTO, ignoreCase = true)) {
                createReelMedia.chunksBase64
            } else {
                emptyList()
            },
            pointsBalance = (state.userProfile?.pointsBalance ?: 0L).toInt(),
            isStaff = state.staffCapabilities.isStaff,
            isSubmitting = state.isUploadingReel,
            onDismiss = {
                if (!state.isUploadingReel) state.pendingCreateReelMedia = null
            },
            onSubmit = { editOptions, boostNow ->
                if (boostNow && !state.requireAge13ForPurchase()) return@ReelStudioEditorDialog
                state.mainViewModel.uploadReel(
                    preparedVideo = createReelMedia,
                    caption = editOptions.caption,
                    boostToTop = boostNow,
                    editOptions = editOptions,
                    onUploaded = {
                        state.pendingCreateReelMedia = null
                        state.navigateToTopTab(ROUTE_REELS)
                    }
                )
            }
        )
    }

    if (state.isPreparingReelMedia && !state.showGlobalQuickCreateSheet) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text(
                        text = "Preparing your Reel...",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun VoxAppAlertAndBroadcastDialogs(state: VoxAppState) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel
    val spamWarningMessage by MessageSpamTracker.spamWarningDialogMessage.collectAsStateWithLifecycle()
    val priorityChirpWarning by PriorityChirpRateLimiter.warningNotice.collectAsStateWithLifecycle()

    if (state.showAge13PurchaseGate) {
        AlertDialog(
            onDismissRequest = { state.showAge13PurchaseGate = false },
            title = { Text("13+ Required for Purchases") },
            text = { Text("You must be at least 13 years old to buy points or memberships.") },
            confirmButton = {
                TextButton(onClick = { state.showAge13PurchaseGate = false }) { Text("OK") }
            }
        )
    }

    state.activeBuzzAlert?.let { buzzAlert ->
        ThemedInAppNotificationDialog(
            title = "Urgent Buzz from ${buzzAlert.first}",
            subtitle = formatTimestampShort(null),
            message = buzzAlert.second,
            icon = Icons.Rounded.PhonelinkRing,
            primaryButtonLabel = "Acknowledge",
            onPrimaryClick = { state.activeBuzzAlert = null },
            onDismiss = { state.activeBuzzAlert = null }
        )
    }

    state.activePopupAlert?.let { popupAlert ->
        val isUrgent = popupAlert.severityEnum() == AlertSeverity.URGENT
        val dismissAndAcknowledgeAlert: () -> Unit = {
            val key = "${popupAlert.id}_${popupAlert.updatedAt?.seconds ?: 0L}"
            DirectMessageNotificationPrefs.markNonUrgentAlertDismissed(context, currentUserId, key)
            state.dismissedNonUrgentAlertKeys = state.dismissedNonUrgentAlertKeys + key
            if (popupAlert.id.isNotBlank()) mainViewModel.acknowledgeAlert(popupAlert.id)
            state.activePopupAlert = null
        }
        ThemedInAppNotificationDialog(
            title = popupAlert.title.ifBlank { "Account Notice" },
            subtitle = if (isUrgent) "Priority Notice" else "In-App Notification",
            message = popupAlert.message,
            icon = Icons.Rounded.NotificationsActive,
            accentColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            onAccentColor = if (isUrgent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
            primaryButtonLabel = "Got It",
            onPrimaryClick = dismissAndAcknowledgeAlert,
            onDismiss = { if (!isUrgent) dismissAndAcknowledgeAlert() }
        )
    }

    state.activePopupBroadcast?.let { popupBroadcast ->
        val isUrgent = popupBroadcast.severityEnum() == AlertSeverity.URGENT
        val dismissBroadcast: () -> Unit = {
            if (popupBroadcast.id.isNotBlank()) {
                DirectMessageNotificationPrefs.markBroadcastDismissed(context, currentUserId, popupBroadcast.id)
                state.dismissedBroadcastIds = state.dismissedBroadcastIds + popupBroadcast.id
            }
            state.activePopupBroadcast = null
        }
        ThemedInAppNotificationDialog(
            title = popupBroadcast.title.ifBlank { "VOX Announcement" },
            subtitle = "Official Update",
            message = popupBroadcast.message,
            icon = Icons.Rounded.Campaign,
            accentColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            onAccentColor = if (isUrgent) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
            primaryButtonLabel = "Close",
            onPrimaryClick = dismissBroadcast,
            onDismiss = { if (!isUrgent) dismissBroadcast() }
        )
    }

    if (!spamWarningMessage.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { MessageSpamTracker.dismissSpamWarning() },
            icon = { Icon(imageVector = Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(26.dp)) },
            title = { Text("Slow Down Messages") },
            text = { Text(spamWarningMessage.orEmpty()) },
            confirmButton = { TextButton(onClick = { MessageSpamTracker.dismissSpamWarning() }) { Text("OK") } }
        )
    }

    priorityChirpWarning?.let { chirpWarning ->
        val remainingCooldownMs = (chirpWarning.cooldownUntilMillis - state.nowClockMs).coerceAtLeast(0L)
        VoxCompactDialog(
            onDismissRequest = { PriorityChirpRateLimiter.dismissWarning() },
            maxWidth = 336.dp,
            accentBorderColor = LiveCoral
        ) {
            VoxCompactDialogHeader(
                title = chirpWarning.title,
                subtitle = if (remainingCooldownMs > 0L) {
                    "Cooldown: ${PriorityChirpRateLimiter.formatDurationShort(remainingCooldownMs)} remaining"
                } else {
                    "3 Priority Chirps per hour limit"
                },
                icon = Icons.Rounded.Warning,
                accentColor = LiveCoral,
                onDismiss = { PriorityChirpRateLimiter.dismissWarning() }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = chirpWarning.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = LiveCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (remainingCooldownMs > 0L) {
                            "Wait ${PriorityChirpRateLimiter.formatDurationShort(remainingCooldownMs)} before trying again — continuing will result in a 15-minute suspension."
                        } else {
                            "Continuing to spam Priority Chirps will result in a 15-minute suspension."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            VoxCompactDialogFooter(
                dismissLabel = null,
                onDismiss = null,
                confirmLabel = "I Understand",
                confirmContainerColor = LiveCoral,
                confirmContentColor = Color.White,
                confirmTestTag = "priority_chirp_warning_ok_button",
                onConfirm = { PriorityChirpRateLimiter.dismissWarning() }
            )
        }
    }

    state.pendingFamilyFriendAccept?.let { familyReq ->
        val requesterName = familyReq.otherName(currentUserId).ifBlank { "This member" }
        AlertDialog(
            onDismissRequest = {
                state.pendingFamilyFriendAccept = null
                state.familyFriendAgreementChecked = false
            },
            title = { Text("Confirm Relative or Family Friend") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$requesterName has an 18+ account and wants to add you as a relative or family friend so you can communicate.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { state.familyFriendAgreementChecked = !state.familyFriendAgreementChecked },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.familyFriendAgreementChecked,
                            onCheckedChange = { state.familyFriendAgreementChecked = it },
                            modifier = Modifier.testTag("family_friend_confirm_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "I agree that $requesterName is my relative or trusted family friend and I want to communicate with them.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        mainViewModel.acceptFriendRequest(friendship = familyReq, familyFriendConfirmed = true)
                        state.pendingFamilyFriendAccept = null
                        state.familyFriendAgreementChecked = false
                    },
                    enabled = state.familyFriendAgreementChecked,
                    modifier = Modifier.testTag("family_friend_confirm_accept_button")
                ) {
                    Text("Agree & Accept")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        state.pendingFamilyFriendAccept = null
                        state.familyFriendAgreementChecked = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    val alertThread = state.incomingGroupUrgentAlertThread ?: state.incomingFriendAlertThread
    if (alertThread != null) {
        val dismissAlertAndMarkRead: () -> Unit = {
            val msgKey = DirectMessageNotificationPrefs.buildMessageKey(alertThread)
            DirectMessageNotificationPrefs.markPopupMessageDismissed(
                context = context,
                uid = currentUserId,
                threadId = alertThread.id,
                key = msgKey
            )
            DirectMessageNotificationHelper.cancelThreadNotification(context, alertThread.id)
            if (DirectMessageNotificationHelper.recentDmForLockScreen.value?.threadId == alertThread.id) {
                DirectMessageNotificationHelper.clearRecentDm(context)
            }
            mainViewModel.markDirectThreadRead(
                thread = alertThread,
                sendReadReceipt = DirectMessageNotificationPrefs.isReadReceiptsEnabled(context)
            )
            state.incomingFriendAlertThread = null
            state.incomingGroupUrgentAlertThread = null
        }

        ThemedInAppNotificationDialog(
            title = alertThread.displayTitle(currentUserId),
            subtitle = if (alertThread.isGroup) "New Group Message" else "New Private Message",
            message = alertThread.lastMessageText.ifBlank { "New message alert" },
            icon = Icons.Rounded.NotificationsActive,
            primaryButtonLabel = "Open Chat",
            primaryButtonTestTag = "quick_reply_confirm_button",
            onPrimaryClick = {
                val tid = alertThread.id
                val msgKey = DirectMessageNotificationPrefs.buildMessageKey(alertThread)
                DirectMessageNotificationPrefs.markPopupMessageDismissed(
                    context = context,
                    uid = currentUserId,
                    threadId = tid,
                    key = msgKey
                )
                DirectMessageNotificationHelper.cancelThreadNotification(context, tid)
                state.incomingFriendAlertThread = null
                state.incomingGroupUrgentAlertThread = null
                if (tid.isNotBlank()) state.navigateForward("dm/$tid")
            },
            secondaryButtonLabel = "Dismiss",
            secondaryButtonTestTag = "quick_reply_dismiss_button",
            onSecondaryClick = dismissAlertAndMarkRead,
            onDismiss = dismissAlertAndMarkRead
        )
    }

    state.incomingUrgentBannerAlert?.let { urgentBanner ->
        val dismissUrgentBanner: () -> Unit = {
            DirectMessageNotificationHelper.cancelThreadNotification(context, urgentBanner.threadId)
            state.incomingUrgentBannerAlert = null
        }
        ThemedInAppNotificationDialog(
            title = "🚨 Urgent Banner · ${urgentBanner.threadTitle.ifBlank { if (urgentBanner.isGroup) "Group DM" else "Direct Message" }}",
            subtitle = urgentBanner.dateTimeLine(),
            message = urgentBanner.authorMessageLine(),
            icon = Icons.Rounded.Campaign,
            primaryButtonLabel = "Open Chat",
            primaryButtonTestTag = "urgent_banner_popup_open_chat_button",
            onPrimaryClick = {
                val tid = urgentBanner.threadId
                DirectMessageNotificationHelper.cancelThreadNotification(context, tid)
                state.incomingUrgentBannerAlert = null
                if (tid.isNotBlank()) state.navigateForward("dm/$tid")
            },
            secondaryButtonLabel = "Dismiss",
            secondaryButtonTestTag = "urgent_banner_popup_dismiss_button",
            onSecondaryClick = dismissUrgentBanner,
            onDismiss = dismissUrgentBanner
        )
    }

    state.incomingInvitePopup?.let { invite ->
        val dismissInvite: () -> Unit = {
            DirectMessageNotificationHelper.cancelInviteNotification(context, invite.id)
            if (invite.consumesRoomTransfer) mainViewModel.consumeRoomTransfer()
            state.incomingInvitePopup = null
        }
        ThemedInAppNotificationDialog(
            title = invite.title.ifBlank { if (invite.isRoomInvite) "Chat Room" else "Direct Message" },
            subtitle = invite.subtitle.ifBlank { if (invite.isRoomInvite) "Room Invite" else "DM Invite" },
            message = invite.body,
            icon = Icons.Rounded.NotificationsActive,
            primaryButtonLabel = if (invite.isRoomInvite) "Join Room" else "Open DM",
            primaryButtonTestTag = "incoming_invite_accept_button",
            onPrimaryClick = {
                DirectMessageNotificationHelper.cancelInviteNotification(context, invite.id)
                if (invite.consumesRoomTransfer) mainViewModel.consumeRoomTransfer()
                state.incomingInvitePopup = null
                if (invite.isRoomInvite && invite.targetRoomId.isNotBlank()) {
                    state.navigateForward("room/${invite.targetRoomId}", replaceRoom = true)
                } else if (invite.targetThreadId.isNotBlank()) {
                    DirectMessageNotificationHelper.cancelThreadNotification(context, invite.targetThreadId)
                    state.navigateForward("dm/${invite.targetThreadId}")
                }
            },
            secondaryButtonLabel = "Dismiss",
            secondaryButtonTestTag = "incoming_invite_dismiss_button",
            onSecondaryClick = dismissInvite,
            onDismiss = dismissInvite
        )
    }
}

@Composable
private fun VoxAppSuspendedAndLockOverlays(state: VoxAppState) {
    if (state.isSuspendedNow) {
        val effectiveSuspensionReason = remember(
            state.userProfile?.suspensionReason,
            state.userProfile?.globallyBanned,
            state.myModerationFile?.suspensionReason,
            state.isDeviceBannedNow,
            state.isDeviceTimedSuspendedNow,
            state.bannedDevice?.reason,
            state.effectiveDeviceBanReason,
            state.isLoginFeatureRestricted
        ) {
            listOfNotNull(
                state.bannedDevice?.reason?.trim()?.takeIf { state.isDeviceTimedSuspendedNow && it.isNotBlank() },
                state.userProfile?.suspensionReason?.trim()?.takeIf { it.isNotBlank() },
                state.myModerationFile?.suspensionReason?.trim()?.takeIf { it.isNotBlank() },
                state.effectiveDeviceBanReason.trim().takeIf { state.isDeviceBannedNow && it.isNotBlank() },
                if (state.isLoginFeatureRestricted) "Login access is currently suspended by Staff/Admin." else null,
                if (state.userProfile?.globallyBanned == true) "Your account has been globally banned by an Administrator." else null
            ).firstOrNull() ?: "Your account is currently suspended."
        }
        val remainingSuspensionText = remember(
            state.userProfile?.suspendedUntilMillis,
            state.myModerationFile?.suspendedUntilMillis,
            state.bannedDevice?.suspendedUntilMillis,
            state.nowClockMs
        ) {
            val untilMs = maxOf(
                state.userProfile?.suspendedUntilMillis ?: 0L,
                state.myModerationFile?.suspendedUntilMillis ?: 0L,
                state.bannedDevice?.suspendedUntilMillis ?: 0L
            )
            if (untilMs > state.nowClockMs) {
                val remMin = ((untilMs - state.nowClockMs) / 60_000L).coerceAtLeast(1L)
                when {
                    remMin >= 1440L -> "${remMin / 1440L}d ${(remMin % 1440L) / 60L}h"
                    remMin >= 60L -> "${remMin / 60L}h ${remMin % 60L}m"
                    else -> "${remMin}m"
                }
            } else if (state.myModerationFile?.suspendedUntilInvestigationResolved == true) {
                "Pending Staff/Admin Review"
            } else {
                null
            }
        }
        val activeSuspensionKey = remember(
            state.userProfile?.suspendedUntilMillis,
            state.userProfile?.globallyBanned,
            state.myModerationFile?.suspendedUntilMillis,
            state.bannedDevice?.suspendedUntilMillis,
            state.isDeviceBannedNow,
            state.nowClockMs
        ) {
            val untilMs = maxOf(
                state.userProfile?.suspendedUntilMillis ?: 0L,
                state.myModerationFile?.suspendedUntilMillis ?: 0L,
                state.bannedDevice?.suspendedUntilMillis ?: 0L
            )
            when {
                untilMs > state.nowClockMs -> untilMs.toString()
                state.userProfile?.globallyBanned == true || state.isDeviceBannedNow -> "permanent"
                else -> "active"
            }
        }
        val expectedAppealDocId = remember(state.currentUserId, activeSuspensionKey) {
            val safeKey = activeSuspensionKey.filter { it.isLetterOrDigit() || it == '_' }.take(32).ifBlank { "active" }
            "susp_appeal_${state.currentUserId}_$safeKey".take(120)
        }
        val matchingSuspensionAppeal = remember(state.supportTickets, expectedAppealDocId, state.currentUserId) {
            state.supportTickets.firstOrNull { it.id == expectedAppealDocId }
                ?: state.supportTickets.firstOrNull {
                    it.requesterId == state.currentUserId && it.isSuspensionAppeal()
                }
        }
        SuspendedAccountLoginPopup(
            suspensionReason = effectiveSuspensionReason,
            remainingTimeLabel = remainingSuspensionText,
            existingAppeal = matchingSuspensionAppeal,
            onSubmitReviewMessage = { reviewMsg, onFinished ->
                state.mainViewModel.submitSuspensionReviewAppeal(
                    suspensionKey = activeSuspensionKey,
                    suspensionReason = effectiveSuspensionReason,
                    reviewMessage = reviewMsg,
                    onFinished = onFinished
                )
            },
            onSignOut = state.onRequestAdminRelogin
        )
    } else if (state.isReturningDeviceFlagged) {
        state.bannedDevice?.let { flaggedRecord ->
            ReturningReportedDeviceLockOverlay(
                deviceRecord = flaggedRecord,
                onSignOut = state.onRequestAdminRelogin
            )
        }
    }
}

@Composable
private fun BoxScope.VoxAppLiveSessionPillsAndBanners(
    state: VoxAppState,
    incomingVoiceCallThread: DirectThread?
) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel

    val isLockScreenOpen by LivePttSessionManager.isLockScreenOpen.collectAsStateWithLifecycle()
    val activePrivateCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val activePrivateCallPeerName by PrivateVoiceCallSessionManager.activePeerName.collectAsStateWithLifecycle()
    val activePrivateCallMicOn by PrivateVoiceCallSessionManager.isMicActive.collectAsStateWithLifecycle()
    val activePrivateCallSpeakerMuted by PrivateVoiceCallSessionManager.isSpeakerMuted.collectAsStateWithLifecycle()
    val activePrivateCallRemoteSpeaker by PrivateVoiceCallSessionManager.remoteActiveSpeakerName.collectAsStateWithLifecycle()
    val isAnyPrivateVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val isAnyPrivateCamActive by PrivateVoiceCallSessionManager.isCamActive.collectAsStateWithLifecycle()
    val isAnyPrivateSessionConnected by PrivateVoiceCallSessionManager.isConnected.collectAsStateWithLifecycle()
    val activeSessionStartedAtMillis by PrivateVoiceCallSessionManager.sessionStartedAtMillis.collectAsStateWithLifecycle()
    val privateCallIsReconnectingAudio by PrivateVoiceCallSessionManager.isReconnectingAudio.collectAsStateWithLifecycle()

    val activeMinimizedRoom by ActiveRoomSessionManager.activeSession.collectAsStateWithLifecycle()
    val activeMinimizedRoomSpeaker by ActiveRoomSessionManager.remoteActiveSpeakerName.collectAsStateWithLifecycle()

    val pttActiveThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val pttPeerName by LivePttSessionManager.activePeerName.collectAsStateWithLifecycle()
    val pttIsConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val pttIsConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val pttIsReconnectingAudio by LivePttSessionManager.isReconnectingAudio.collectAsStateWithLifecycle()
    val pttIsTransmitting by LivePttSessionManager.isTransmitting.collectAsStateWithLifecycle()
    val pttRemoteSpeakerName by LivePttSessionManager.remoteSpeakingName.collectAsStateWithLifecycle()
    val pttIsListenOnly by LivePttSessionManager.isListenOnlyMode.collectAsStateWithLifecycle()
    val pttSilentMode by LivePttSessionManager.isPttSilentMode.collectAsStateWithLifecycle()
    val pttThreadDndActiveForMe by LivePttSessionManager.threadDndActiveForMe.collectAsStateWithLifecycle()
    val pttVolumeDownEnabled by LivePttSessionManager.isVolumeDownPttEnabled.collectAsStateWithLifecycle()
    val pttFloatingEnabled by LivePttSessionManager.isFloatingPttEnabled.collectAsStateWithLifecycle()
    val pttFloatingDockedThreadId by LivePttSessionManager.floatingButtonDockedThreadId.collectAsStateWithLifecycle()
    val pttIsAppInBackground by LivePttSessionManager.isAppInBackground.collectAsStateWithLifecycle()
    val pttActiveTheme by LivePttSessionManager.activePttTheme.collectAsStateWithLifecycle()
    val alwaysPttThreadIds by LivePttSessionManager.alwaysPttThreadIds.collectAsStateWithLifecycle()
    val groupAlwaysPttEnabledThreadIds by LivePttSessionManager.groupAlwaysPttEnabledThreadIds.collectAsStateWithLifecycle()
    val groupAlwaysPttSelfDisabledThreadIds by LivePttSessionManager.groupAlwaysPttSelfDisabledThreadIds.collectAsStateWithLifecycle()
    val userOptedInPttThreadIds by LivePttSessionManager.userOptedInPttThreadIds.collectAsStateWithLifecycle()
    val isSoloInActivePttSession by LivePttSessionManager.isSoloInActivePttSession.collectAsStateWithLifecycle()
    val pttActiveSessions by LivePttSessionManager.activePttSessions.collectAsStateWithLifecycle()

    val pttVolumeDownVoiceNoteTargetThreadId by LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.collectAsStateWithLifecycle()
    val pttVolumeDownVoiceNoteTargetPeerName by LivePttSessionManager.volumeDownVoiceNoteTargetPeerName.collectAsStateWithLifecycle()
    val pttVolVoiceNoteBannerHidden by LivePttSessionManager.isVolVoiceNoteBannerHidden.collectAsStateWithLifecycle()
    val isRecordingVolVoiceNote by LivePttSessionManager.isRecordingVolVoiceNote.collectAsStateWithLifecycle()
    val isSendingVolVoiceNote by LivePttSessionManager.isSendingVolVoiceNote.collectAsStateWithLifecycle()
    val volVoiceNoteElapsedSec by LivePttSessionManager.volVoiceNoteElapsedSec.collectAsStateWithLifecycle()
    val volVoiceNoteTargetLabel by LivePttSessionManager.volVoiceNoteTargetLabel.collectAsStateWithLifecycle()
    val maxVoiceNoteSec by LivePttSessionManager.maxVoiceNoteSeconds.collectAsStateWithLifecycle()

    val isAnyAudioReconnecting = pttIsReconnectingAudio || privateCallIsReconnectingAudio
    val currentViewedDmThreadId = state.currentViewedDmThreadId
    val currentViewedRoomId = state.currentViewedRoomId

    val persistentPillState: PersistentSessionPillState? = remember(
        state.isSuspendedNow,
        state.isReturningDeviceFlagged,
        incomingVoiceCallThread,
        isLockScreenOpen,
        currentViewedDmThreadId,
        currentViewedRoomId,
        activePrivateCallThreadId,
        activePrivateCallPeerName,
        activePrivateCallMicOn,
        activePrivateCallSpeakerMuted,
        activePrivateCallRemoteSpeaker,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected,
        activeSessionStartedAtMillis,
        activeMinimizedRoom,
        activeMinimizedRoomSpeaker,
        pttActiveThreadId,
        pttPeerName,
        pttIsConnected,
        pttIsConnecting,
        pttIsReconnectingAudio,
        privateCallIsReconnectingAudio,
        isAnyAudioReconnecting,
        pttIsTransmitting,
        pttRemoteSpeakerName,
        pttIsListenOnly,
        pttSilentMode,
        pttThreadDndActiveForMe,
        pttVolumeDownEnabled,
        alwaysPttThreadIds,
        groupAlwaysPttEnabledThreadIds,
        groupAlwaysPttSelfDisabledThreadIds,
        isSoloInActivePttSession,
        pttActiveSessions,
        state.allDirectThreads,
        currentUserId
    ) {
        if (state.isSuspendedNow || state.isReturningDeviceFlagged || incomingVoiceCallThread != null || isLockScreenOpen) {
            null
        } else {
            val callTid = activePrivateCallThreadId
            val hasLiveDmCall = !callTid.isNullOrBlank() && (
                isAnyPrivateVoiceCallActive ||
                    isAnyPrivateCamActive ||
                    isAnyPrivateSessionConnected ||
                    privateCallIsReconnectingAudio
                )
            val minRoom = activeMinimizedRoom
            val hasMinimizedRoom = minRoom != null && currentViewedRoomId != minRoom.roomId
            val pttTid = pttActiveThreadId
            val hasLivePtt = !pttTid.isNullOrBlank() && (pttIsConnected || pttIsConnecting || pttIsReconnectingAudio)

            when {
                hasLiveDmCall && callTid != null -> {
                    val matchedThread = state.allDirectThreads.firstOrNull { it.id == callTid }
                    val title = matchedThread?.let { t ->
                        if (t.isGroup) t.displayTitle(currentUserId)
                        else FriendCustomizationPrefs.resolveDisplayName(
                            context = context,
                            friendUserId = t.otherUserId(currentUserId),
                            fallbackName = t.otherName(currentUserId).ifBlank { activePrivateCallPeerName }
                        )
                    }?.ifBlank { null } ?: activePrivateCallPeerName.ifBlank { "Active Call" }
                    val subtitle = when {
                        privateCallIsReconnectingAudio -> "Reconnecting audio…"
                        !activePrivateCallMicOn && isAnyPrivateCamActive -> "Video live · Mic muted"
                        !activePrivateCallMicOn -> "Mic muted"
                        !activePrivateCallRemoteSpeaker.isNullOrBlank() -> "$activePrivateCallRemoteSpeaker talking"
                        isAnyPrivateCamActive && isAnyPrivateVoiceCallActive -> "Video & audio live"
                        isAnyPrivateCamActive -> "Video live"
                        else -> "Voice call live"
                    }
                    PersistentSessionPillState(
                        kind = ActiveSessionPillKind.DM_CALL,
                        title = title,
                        subtitle = subtitle,
                        isSpeakingOrLive = !activePrivateCallRemoteSpeaker.isNullOrBlank() || activePrivateCallMicOn || isAnyPrivateCamActive,
                        isMuted = !activePrivateCallMicOn,
                        isMicControl = true,
                        isVideoActive = isAnyPrivateCamActive,
                        startedAtMillis = activeSessionStartedAtMillis,
                        targetRoute = dmRoute(callTid)
                    )
                }
                hasMinimizedRoom && minRoom != null -> {
                    val subtitle = when {
                        isAnyAudioReconnecting -> "Reconnecting audio… · Tap to return"
                        !activeMinimizedRoomSpeaker.isNullOrBlank() -> "$activeMinimizedRoomSpeaker talking · Tap to return"
                        minRoom.isMicActive -> "Your mic is live · Tap to return"
                        minRoom.isRoomAudioMuted -> "Room audio muted · Tap to return"
                        else -> "Listening live · Tap to return"
                    }
                    PersistentSessionPillState(
                        kind = ActiveSessionPillKind.LIVE_ROOM,
                        title = minRoom.roomTitle.ifBlank { "Live Room" },
                        subtitle = subtitle,
                        isSpeakingOrLive = !activeMinimizedRoomSpeaker.isNullOrBlank() || minRoom.isMicActive,
                        isMuted = if (minRoom.isMicActive) false else minRoom.isRoomAudioMuted,
                        isMicControl = minRoom.isMicActive,
                        isVideoActive = minRoom.isCamActive,
                        startedAtMillis = minRoom.startedAtMillis,
                        targetRoute = "room/${minRoom.roomId}"
                    )
                }
                hasLivePtt && pttTid != null -> {
                    val matchedThread = state.allDirectThreads.firstOrNull { it.id == pttTid }
                    val title = matchedThread?.let { t ->
                        if (t.isGroup) t.displayTitle(currentUserId)
                        else FriendCustomizationPrefs.resolveDisplayName(
                            context = context,
                            friendUserId = t.otherUserId(currentUserId),
                            fallbackName = t.otherName(currentUserId).ifBlank { pttPeerName }
                        )
                    }?.ifBlank { null } ?: pttPeerName.ifBlank { "PTT Live" }
                    val effectivePttMuted = pttSilentMode || pttThreadDndActiveForMe
                    val secondarySpeakingSession = pttActiveSessions.firstOrNull {
                        !it.isPrimary && !it.remoteSpeakerName.isNullOrBlank()
                    }
                    val multiPttCount = pttActiveSessions.size
                    val isEffectiveAlwaysHere = (pttTid in alwaysPttThreadIds && pttTid !in groupAlwaysPttSelfDisabledThreadIds) ||
                        (pttTid in groupAlwaysPttEnabledThreadIds && pttTid !in groupAlwaysPttSelfDisabledThreadIds)
                    val isSoloAlwaysPtt = isEffectiveAlwaysHere && isSoloInActivePttSession
                    val subtitle = when {
                        pttIsReconnectingAudio -> "Reconnecting audio…"
                        pttIsTransmitting -> "LIVE TRANSMITTING · Release to stop"
                        !pttRemoteSpeakerName.isNullOrBlank() ->
                            "$pttRemoteSpeakerName talking · ${if (!pttVolumeDownEnabled && !pttIsListenOnly) "Hold to talk" else "Tap to open"}"
                        secondarySpeakingSession != null ->
                            "${secondarySpeakingSession.remoteSpeakerName} talking (${secondarySpeakingSession.peerName})"
                        isSoloAlwaysPtt -> "Always PTT · Standby (alone) · Vol- released"
                        effectivePttMuted ->
                            "Muted · ${if (!pttVolumeDownEnabled && !pttIsListenOnly) "Hold to talk" else "Tap to open"}"
                        pttIsListenOnly -> "Listening live · Tap to open"
                        multiPttCount > 1 -> "Multi-PTT ($multiPttCount live) · Tap chip to switch"
                        !pttVolumeDownEnabled -> "PTT Live · Hold to talk · Tap to open"
                        else -> "PTT Live · Vol Down · Tap to open"
                    }
                    PersistentSessionPillState(
                        kind = ActiveSessionPillKind.PTT_LIVE,
                        title = title,
                        subtitle = subtitle,
                        isSpeakingOrLive = pttIsTransmitting || !pttRemoteSpeakerName.isNullOrBlank() || secondarySpeakingSession != null,
                        isMuted = effectivePttMuted,
                        isMicControl = false,
                        isTransmitting = pttIsTransmitting,
                        isVideoActive = false,
                        startedAtMillis = 0L,
                        targetRoute = dmRoute(pttTid),
                        badgeLabel = if (multiPttCount > 1) "$multiPttCount PTT ⇄" else null
                    )
                }
                else -> null
            }
        }
    }

    PersistentActiveSessionPill(
        state = persistentPillState,
        onReturnToSession = {
            val currentPill = persistentPillState ?: return@PersistentActiveSessionPill
            if (currentPill.kind == ActiveSessionPillKind.PTT_LIVE &&
                !pttActiveThreadId.isNullOrBlank() &&
                currentViewedDmThreadId == pttActiveThreadId
            ) return@PersistentActiveSessionPill
            if (currentPill.kind == ActiveSessionPillKind.DM_CALL &&
                !activePrivateCallThreadId.isNullOrBlank() &&
                currentViewedDmThreadId == activePrivateCallThreadId
            ) return@PersistentActiveSessionPill
            state.navController.navigate(currentPill.targetRoute) { launchSingleTop = true }
        },
        onToggleMute = {
            val currentPill = persistentPillState ?: return@PersistentActiveSessionPill
            when (currentPill.kind) {
                ActiveSessionPillKind.DM_CALL -> {
                    val callTid = activePrivateCallThreadId ?: return@PersistentActiveSessionPill
                    val nextMic = !activePrivateCallMicOn
                    state.scope.launch {
                        PrivateVoiceCallSessionManager.setMicEnabled(
                            context = context,
                            threadId = callTid,
                            peerName = activePrivateCallPeerName.ifBlank { currentPill.title },
                            enabled = nextMic,
                            markExplicitVoiceCall = false
                        )
                        state.snackbarHostState.showTopMessage(
                            if (nextMic) "Mic unmuted — others notified." else "Mic muted — others notified."
                        )
                    }
                }
                ActiveSessionPillKind.LIVE_ROOM -> ActiveRoomSessionManager.toggleQuickMute(state.activeSessionRepo)
                ActiveSessionPillKind.PTT_LIVE -> {
                    val nextMuted = !(pttSilentMode || pttThreadDndActiveForMe)
                    LivePttSessionManager.setPttSilentMode(context, nextMuted)
                }
            }
        },
        onToggleVideo = if (persistentPillState?.kind == ActiveSessionPillKind.DM_CALL) {
            {
                val callTid = activePrivateCallThreadId
                if (!callTid.isNullOrBlank()) {
                    if (isAnyPrivateCamActive) {
                        GlobalFloatingVideoManager.clearFloatingStateOnly(callTid)
                        mainViewModel.setDirectThreadVideoBroadcast(callTid, broadcasting = false)
                        state.scope.launch {
                            PrivateVoiceCallSessionManager.setCameraEnabled(context, callTid, enabled = false)
                            val keepVoiceAlive = PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
                                PrivateVoiceCallSessionManager.isExplicitVoiceCall.value ||
                                PrivateVoiceCallSessionManager.isMicActive.value
                            if (!keepVoiceAlive) {
                                PrivateVoiceCallSessionManager.endCallForThread(context, callTid)
                                state.snackbarHostState.showTopMessage("Your video ended.")
                            } else {
                                state.snackbarHostState.showTopMessage("Your video ended — voice audio is still live.")
                            }
                        }
                    } else {
                        val hasCamPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (hasCamPerm) {
                            state.scope.launch {
                                val ok = PrivateVoiceCallSessionManager.setCameraEnabled(context, callTid, enabled = true)
                                if (ok) {
                                    mainViewModel.setDirectThreadVideoBroadcast(callTid, broadcasting = true)
                                    state.snackbarHostState.showTopMessage("Your video is live.")
                                } else {
                                    state.snackbarHostState.showTopMessage("Could not turn camera on right now.")
                                }
                            }
                        } else {
                            state.navController.navigate(dmRoute(callTid)) { launchSingleTop = true }
                            state.scope.launch { state.snackbarHostState.showTopMessage("Open chat to grant Camera permission.") }
                        }
                    }
                }
            }
        } else null,
        onEndSession = {
            val currentPill = persistentPillState ?: return@PersistentActiveSessionPill
            when (currentPill.kind) {
                ActiveSessionPillKind.DM_CALL -> {
                    val callTid = activePrivateCallThreadId ?: return@PersistentActiveSessionPill
                    CallRingtoneEngine.stopAll()
                    GlobalFloatingVideoManager.clearFloatingStateOnly(callTid)
                    mainViewModel.setDirectThreadVideoBroadcast(callTid, broadcasting = false)
                    val matchedThread = state.allDirectThreads.firstOrNull { it.id == callTid }
                    if (matchedThread != null && !matchedThread.voxOfficial) {
                        mainViewModel.endVoiceCallSignal(thread = matchedThread, forceEndSession = !matchedThread.isGroup)
                    }
                    PrivateVoiceCallSessionManager.endCallForThread(context, callTid)
                    state.scope.launch {
                        state.snackbarHostState.showTopMessage(
                            if (currentPill.isVideoActive) "Video & audio ended." else "Call ended."
                        )
                    }
                }
                ActiveSessionPillKind.LIVE_ROOM -> {
                    ActiveRoomSessionManager.leaveMinimizedRoom(context, state.activeSessionRepo)
                    state.scope.launch { state.snackbarHostState.showTopMessage("Left live room.") }
                }
                ActiveSessionPillKind.PTT_LIVE -> {
                    val pttTid = pttActiveThreadId ?: return@PersistentActiveSessionPill
                    LivePttSessionManager.endPttSessionAndDisableInThread(
                        context = context,
                        threadId = pttTid,
                        disconnectAllDmThreads = false,
                        notifyDmUsers = true
                    )
                    state.scope.launch { state.snackbarHostState.showTopMessage("PTT stream ended.") }
                }
            }
        },
        allowHoldToTransmit = persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE &&
            !pttVolumeDownEnabled &&
            !pttIsListenOnly,
        onHoldToTransmitChanged = { tx ->
            val pttTid = pttActiveThreadId
            if (!pttTid.isNullOrBlank()) {
                LivePttSessionManager.setTransmitting(
                    context = context,
                    transmitting = tx,
                    threadId = pttTid,
                    peerName = pttPeerName
                )
            }
        },
        showSpeakerToggle = persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE ||
            persistentPillState?.kind == ActiveSessionPillKind.DM_CALL,
        isSpeakerMuted = activePrivateCallSpeakerMuted,
        onToggleSpeakerMute = if (persistentPillState?.kind == ActiveSessionPillKind.DM_CALL) {
            {
                val muted = PrivateVoiceCallSessionManager.toggleCallSpeakerMute(context)
                state.scope.launch {
                    state.snackbarHostState.showTopMessage(
                        if (muted) "Call muted — others notified." else "Call unmuted — others notified."
                    )
                }
            }
        } else null,
        onCycleAudioRoute = { routeLabel ->
            state.scope.launch { state.snackbarHostState.showTopMessage("Audio output: $routeLabel") }
        },
        showOpenFloatingPttButton = persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE && !pttIsListenOnly,
        isFloatingPttOpen = com.example.media.PttOverlayPolicy.shouldShowInAppFloatingPttButton(
            threadId = pttActiveThreadId,
            currentViewedDmThreadId = currentViewedDmThreadId,
            isVolumeDownPttEnabled = pttVolumeDownEnabled,
            isConnectedOrConnecting = pttIsConnected || pttIsConnecting || pttIsReconnectingAudio,
            isListenOnlyMode = pttIsListenOnly,
            isLockScreenOpen = isLockScreenOpen,
            isAppInBackground = pttIsAppInBackground
        ),
        onOpenFloatingPtt = { LivePttSessionManager.openFloatingPttAndDisableVolumeDown(context) },
        onAddUser = when (persistentPillState?.kind) {
            ActiveSessionPillKind.PTT_LIVE -> {
                {
                    val matched = pttActiveThreadId?.takeIf { it.isNotBlank() }?.let { tid ->
                        state.allDirectThreads.firstOrNull { it.id == tid && !it.voxOfficial && !it.hasAnyBlock() }
                    }
                    if (matched != null) state.addUserToPttThreadTarget = matched
                    else state.scope.launch { state.snackbarHostState.showTopMessage("Unable to add users to this PTT session.") }
                }
            }
            ActiveSessionPillKind.DM_CALL -> {
                {
                    val matched = activePrivateCallThreadId?.takeIf { it.isNotBlank() }?.let { tid ->
                        state.allDirectThreads.firstOrNull { it.id == tid && !it.voxOfficial && !it.hasAnyBlock() }
                    }
                    if (matched != null) state.addUserToVoiceCallThreadTarget = matched
                    else state.scope.launch { state.snackbarHostState.showTopMessage("Unable to add users to this call.") }
                }
            }
            else -> null
        },
        onBadgeClick = if (persistentPillState?.kind == ActiveSessionPillKind.PTT_LIVE && pttActiveSessions.size > 1) {
            {
                val nextPeer = LivePttSessionManager.cycleActivePttSession(context)
                if (!nextPeer.isNullOrBlank()) {
                    state.scope.launch {
                        state.snackbarHostState.showTopMessage("PTT focus switched to $nextPeer (${pttActiveSessions.size} active)")
                    }
                }
            }
        } else null,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .wrapContentHeight()
    )

    val ownerInvisibleMonitor by LivePttSessionManager.ownerInvisibleMonitorState.collectAsStateWithLifecycle()
    val canMonitorPttInvisibly = state.realStaffCapabilities.isAdmin
    LaunchedEffect(canMonitorPttInvisibly, currentUserId) {
        if (!canMonitorPttInvisibly || currentUserId.isBlank()) {
            LivePttSessionManager.stopOwnerInvisiblePttListenIn()
        }
    }
    OwnerInvisiblePttListenBar(
        monitorState = if (canMonitorPttInvisibly && !isLockScreenOpen) ownerInvisibleMonitor else null,
        modifier = Modifier.align(Alignment.TopCenter)
    )

    ReconnectingAudioPill(
        visible = isAnyAudioReconnecting && !isLockScreenOpen,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 10.dp)
    )

    LaunchedEffect(currentUserId) {
        PrivateVoiceCallSessionManager.remoteMuteNoticeEvents.collect { notice ->
            state.snackbarHostState.showTopMessage(notice)
        }
    }
    LaunchedEffect(currentUserId) {
        LivePttSessionManager.voiceNoteSentEvents.collect { (targetLabel, durationSec) ->
            val m = durationSec / 60
            val s = durationSec % 60
            state.snackbarHostState.showTopMessage("Voice note ($m:${s.toString().padStart(2, '0')}) sent to $targetLabel")
        }
    }
    LaunchedEffect(currentUserId) {
        LivePttSessionManager.voiceNoteErrorEvents.collect { errMsg ->
            if (errMsg.isNotBlank()) state.snackbarHostState.showTopMessage(errMsg)
        }
    }

    val isAnyLiveVoiceOrPttForVttPill = isAnyPrivateVoiceCallActive ||
        isAnyPrivateCamActive ||
        isAnyPrivateSessionConnected ||
        pttIsConnected ||
        pttIsConnecting ||
        userOptedInPttThreadIds.isNotEmpty() ||
        LivePttSessionManager.hasActiveLivePttSession() ||
        LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()

    LaunchedEffect(isAnyLiveVoiceOrPttForVttPill) {
        if (isAnyLiveVoiceOrPttForVttPill) {
            LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
            LivePttSessionManager.cancelVolumeDownVoiceNote()
        }
    }

    val activePinnedVoiceNoteTid = if (!isAnyLiveVoiceOrPttForVttPill) pttVolumeDownVoiceNoteTargetThreadId?.takeIf { it.isNotBlank() } else null
    val isActivelyCapturingVolVoiceNote = isRecordingVolVoiceNote || isSendingVolVoiceNote
    val pillVoiceNotePeerLabel = remember(
        isActivelyCapturingVolVoiceNote,
        volVoiceNoteTargetLabel,
        activePinnedVoiceNoteTid,
        state.allDirectThreads,
        pttVolumeDownVoiceNoteTargetPeerName,
        currentUserId
    ) {
        if (isActivelyCapturingVolVoiceNote && volVoiceNoteTargetLabel.isNotBlank()) {
            volVoiceNoteTargetLabel
        } else {
            val matched = if (activePinnedVoiceNoteTid.isNullOrBlank()) null else state.allDirectThreads.firstOrNull { it.id == activePinnedVoiceNoteTid }
            matched?.let { t ->
                if (t.isGroup) t.displayTitle(currentUserId)
                else FriendCustomizationPrefs.resolveDisplayName(
                    context = context,
                    friendUserId = t.otherUserId(currentUserId),
                    fallbackName = t.otherName(currentUserId).ifBlank { pttVolumeDownVoiceNoteTargetPeerName }
                )
            }?.ifBlank { null } ?: pttVolumeDownVoiceNoteTargetPeerName.ifBlank { "Private Chat" }
        }
    }
    val showGlobalVolVoiceNotePill = !state.isSuspendedNow &&
        !state.isReturningDeviceFlagged &&
        incomingVoiceCallThread == null &&
        !isLockScreenOpen &&
        persistentPillState == null &&
        (isActivelyCapturingVolVoiceNote ||
            (!activePinnedVoiceNoteTid.isNullOrBlank() &&
                currentViewedDmThreadId != activePinnedVoiceNoteTid &&
                !pttVolVoiceNoteBannerHidden))

    VolumeDownVoiceNoteTargetPill(
        visible = showGlobalVolVoiceNotePill,
        peerName = pillVoiceNotePeerLabel,
        isRecording = isRecordingVolVoiceNote,
        isSending = isSendingVolVoiceNote,
        elapsedSec = volVoiceNoteElapsedSec,
        maxDurationSec = maxVoiceNoteSec,
        bottomPadding = if (currentViewedDmThreadId == null && currentViewedRoomId == null) 84.dp else 72.dp,
        onOpenTargetDm = if (!activePinnedVoiceNoteTid.isNullOrBlank()) {
            { state.navController.navigate(dmRoute(activePinnedVoiceNoteTid)) { launchSingleTop = true } }
        } else null,
        onSendNow = { LivePttSessionManager.stopAndSendVolumeDownVoiceNote(context) },
        onCancelRecording = { LivePttSessionManager.cancelVolumeDownVoiceNote() },
        onHideBanner = if (!activePinnedVoiceNoteTid.isNullOrBlank()) {
            {
                LivePttSessionManager.setVolVoiceNoteBannerHidden(context, true)
                Toast.makeText(
                    context,
                    "Vol- Voice Notes banner hidden — Vol Down still sends voice notes to $pillVoiceNotePeerLabel (long-press DM to show)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else null,
        onClearTarget = if (!activePinnedVoiceNoteTid.isNullOrBlank()) {
            { LivePttSessionManager.clearVolumeDownVoiceNoteTarget() }
        } else null,
        modifier = Modifier.align(Alignment.BottomCenter)
    )

    VoxAppVolVttIncomingBannerOverlay(
        state = state,
        isAnyLiveVoiceOrPttForVttPill = isAnyLiveVoiceOrPttForVttPill,
        activePinnedVoiceNoteTid = activePinnedVoiceNoteTid,
        isLockScreenOpen = isLockScreenOpen
    )

    val showInAppFloatingBubble = com.example.media.PttOverlayPolicy.shouldShowInAppFloatingPttButton(
        threadId = pttActiveThreadId,
        currentViewedDmThreadId = currentViewedDmThreadId,
        isVolumeDownPttEnabled = pttVolumeDownEnabled,
        isConnectedOrConnecting = pttIsConnected || pttIsConnecting || pttIsReconnectingAudio,
        isListenOnlyMode = pttIsListenOnly,
        isLockScreenOpen = isLockScreenOpen,
        isAppInBackground = pttIsAppInBackground
    )
    if (showInAppFloatingBubble) {
        val activeTid = pttActiveThreadId.orEmpty()
        FloatingPttOverlayBubble(
            peerName = pttPeerName.ifBlank { "Private Chat" },
            isTransmitting = pttIsTransmitting,
            remoteSpeakerName = pttRemoteSpeakerName,
            onSetTransmitting = { tx ->
                LivePttSessionManager.setTransmitting(
                    context = context,
                    transmitting = tx,
                    threadId = activeTid,
                    peerName = pttPeerName
                )
            },
            onOpenChat = {
                if (activeTid.isNotBlank()) state.navController.navigate(dmRoute(activeTid)) { launchSingleTop = true }
            },
            onDismiss = { LivePttSessionManager.closeFloatingPttAndReenableVolumeDown(context) },
            pttTheme = pttActiveTheme,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

@Composable
private fun BoxScope.VoxAppVolVttIncomingBannerOverlay(
    state: VoxAppState,
    isAnyLiveVoiceOrPttForVttPill: Boolean,
    activePinnedVoiceNoteTid: String?,
    isLockScreenOpen: Boolean
) {
    val context = state.context
    val currentUserId = state.currentUserId
    val currentViewedDmThreadId = state.currentViewedDmThreadId

    val bannerVoicePlayer = remember(context) { VoiceNotePlayer(context.applicationContext) }
    DisposableEffect(bannerVoicePlayer) {
        onDispose { bannerVoicePlayer.release() }
    }
    val bannerPlaybackScope = rememberCoroutineScope()
    val bannerPlayingVoiceId by bannerVoicePlayer.playingMessageId.collectAsStateWithLifecycle()
    val bannerVoiceProgress by bannerVoicePlayer.progressFraction.collectAsStateWithLifecycle()

    fun startOrToggleBannerVoiceNote(event: VolVttIncomingDmBannerEvent) {
        val playId = event.voiceNoteMessageId.ifBlank { event.messageKey }
        if (bannerVoicePlayer.playingMessageId.value == playId) {
            bannerVoicePlayer.stop()
            state.pendingAutoPlayBannerMsgKey = null
            state.isBannerVoiceNoteLoading = false
            return
        }
        if (event.hasPlayableVoiceNote()) {
            state.isBannerVoiceNoteLoading = false
            state.pendingAutoPlayBannerMsgKey = null
            if (currentUserId.isNotBlank() && event.senderUserId != currentUserId) {
                PttReplayPrefs.markClipHeard(context, currentUserId, playId)
            }
            bannerVoicePlayer.togglePlay(
                messageId = playId,
                audioBase64 = event.voiceNoteAudioBase64,
                scope = bannerPlaybackScope,
                onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
            )
        } else {
            state.isBannerVoiceNoteLoading = true
            state.pendingAutoPlayBannerMsgKey = event.messageKey
            DirectMessageNotificationHelper.fetchLatestVoiceNoteForBanner(
                context = context,
                threadId = event.threadId,
                expectedSenderId = event.senderUserId
            ) { msgId, audioB64, durSec ->
                state.isBannerVoiceNoteLoading = false
                val currentBanner = state.activeVolVttIncomingBanner
                if (currentBanner == null || currentBanner.messageKey != event.messageKey) {
                    state.pendingAutoPlayBannerMsgKey = null
                    return@fetchLatestVoiceNoteForBanner
                }
                if (audioB64.isNotBlank()) {
                    val resolvedId = msgId.ifBlank { currentBanner.messageKey }
                    val enriched = currentBanner.copy(
                        isVoiceNoteMessage = true,
                        voiceNoteMessageId = resolvedId,
                        voiceNoteAudioBase64 = audioB64,
                        voiceNoteDurationSec = if (durSec > 0L) durSec else currentBanner.voiceNoteDurationSec
                    )
                    state.activeVolVttIncomingBanner = enriched
                    if (state.pendingAutoPlayBannerMsgKey == enriched.messageKey) {
                        state.pendingAutoPlayBannerMsgKey = null
                        if (currentUserId.isNotBlank() && enriched.senderUserId != currentUserId) {
                            PttReplayPrefs.markClipHeard(context, currentUserId, resolvedId)
                        }
                        bannerVoicePlayer.togglePlay(
                            messageId = resolvedId,
                            audioBase64 = audioB64,
                            scope = bannerPlaybackScope,
                            onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                        )
                    }
                } else {
                    state.pendingAutoPlayBannerMsgKey = null
                    Toast.makeText(context, "Voice note audio unavailable — tap banner to open DM", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val latestViewedDm by rememberUpdatedState(currentViewedDmThreadId)
    val latestLiveVoiceOrPtt by rememberUpdatedState(isAnyLiveVoiceOrPttForVttPill)
    val latestPinnedVoiceNoteTid by rememberUpdatedState(activePinnedVoiceNoteTid)
    val latestLockScreenOpen by rememberUpdatedState(isLockScreenOpen)

    LaunchedEffect(currentUserId) {
        DirectMessageNotificationHelper.volVttIncomingDmBannerEvents.collect { event ->
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val screenOnAndUnlocked = pm?.isInteractive != false && km?.isKeyguardLocked != true
            val matchesPinnedTarget = latestPinnedVoiceNoteTid == event.threadId
            if (screenOnAndUnlocked &&
                !latestLiveVoiceOrPtt &&
                !latestLockScreenOpen &&
                matchesPinnedTarget &&
                latestViewedDm != event.threadId
            ) {
                val previous = state.activeVolVttIncomingBanner
                val isSameMessageEnrichment = previous != null &&
                    previous.messageKey == event.messageKey &&
                    previous.threadId == event.threadId
                if (!isSameMessageEnrichment) {
                    bannerVoicePlayer.stop()
                    state.isBannerVoiceNoteLoading = false
                    state.pendingAutoPlayBannerMsgKey = null
                }
                state.activeVolVttIncomingBanner = event
                if (isSameMessageEnrichment && event.hasPlayableVoiceNote() && state.pendingAutoPlayBannerMsgKey == event.messageKey) {
                    startOrToggleBannerVoiceNote(event)
                }
            }
        }
    }

    val activeBannerPlayId = state.activeVolVttIncomingBanner?.let { b -> b.voiceNoteMessageId.ifBlank { b.messageKey } }
    val isBannerVoiceNotePlaying = !activeBannerPlayId.isNullOrBlank() && bannerPlayingVoiceId == activeBannerPlayId

    LaunchedEffect(
        state.activeVolVttIncomingBanner?.messageKey,
        state.activeVolVttIncomingBanner?.timestampMillis,
        isBannerVoiceNotePlaying,
        state.isBannerVoiceNoteLoading
    ) {
        if (state.activeVolVttIncomingBanner != null && !isBannerVoiceNotePlaying && !state.isBannerVoiceNoteLoading) {
            delay(8_000L)
            bannerVoicePlayer.stop()
            state.pendingAutoPlayBannerMsgKey = null
            state.activeVolVttIncomingBanner = null
        }
    }

    LaunchedEffect(currentViewedDmThreadId, isAnyLiveVoiceOrPttForVttPill, activePinnedVoiceNoteTid, isLockScreenOpen) {
        val banner = state.activeVolVttIncomingBanner ?: return@LaunchedEffect
        val matchesPinnedTarget = !activePinnedVoiceNoteTid.isNullOrBlank() && activePinnedVoiceNoteTid == banner.threadId
        if (isAnyLiveVoiceOrPttForVttPill || isLockScreenOpen || !matchesPinnedTarget || currentViewedDmThreadId == banner.threadId) {
            bannerVoicePlayer.stop()
            state.isBannerVoiceNoteLoading = false
            state.pendingAutoPlayBannerMsgKey = null
            state.activeVolVttIncomingBanner = null
        }
    }

    val volVttBannerSenderPhoto = remember(state.activeVolVttIncomingBanner?.senderUserId, state.visibleDirectoryEntries) {
        val uid = state.activeVolVttIncomingBanner?.senderUserId.orEmpty()
        if (uid.isBlank()) "" else state.visibleDirectoryEntries.firstOrNull { it.userId == uid }?.photoBase64.orEmpty()
    }

    VolVttIncomingMessageBanner(
        event = if (!state.isSuspendedNow && !state.isReturningDeviceFlagged && !isLockScreenOpen) {
            state.activeVolVttIncomingBanner
        } else null,
        senderPhotoBase64 = volVttBannerSenderPhoto,
        isVoiceNotePlaying = isBannerVoiceNotePlaying,
        isVoiceNoteLoading = state.isBannerVoiceNoteLoading,
        voiceNoteProgress = if (isBannerVoiceNotePlaying) bannerVoiceProgress else 0f,
        onTogglePlayVoiceNote = { bannerEvent -> startOrToggleBannerVoiceNote(bannerEvent) },
        onOpenDm = { tid ->
            bannerVoicePlayer.stop()
            state.isBannerVoiceNoteLoading = false
            state.pendingAutoPlayBannerMsgKey = null
            state.activeVolVttIncomingBanner = null
            DirectMessageNotificationHelper.cancelThreadNotification(context, tid)
            if (tid.isNotBlank()) state.navController.navigate(dmRoute(tid)) { launchSingleTop = true }
        },
        onDismiss = {
            bannerVoicePlayer.stop()
            state.isBannerVoiceNoteLoading = false
            state.pendingAutoPlayBannerMsgKey = null
            state.activeVolVttIncomingBanner = null
        },
        modifier = Modifier.align(Alignment.TopCenter)
    )
}

@Composable
private fun VoxAppFloatingVideoOverlay(state: VoxAppState) {
    val activeFloatingVideo by GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
    val session = activeFloatingVideo ?: return

    val context = state.context
    val floatingRepo = state.activeSessionRepo
    val dmLocalVideoTrack by PrivateVoiceCallSessionManager.localVideoTrack.collectAsStateWithLifecycle()
    val dmRemoteVideoTracks by PrivateVoiceCallSessionManager.remoteVideoTracks.collectAsStateWithLifecycle()
    val dmRemoteVideoStreams by PrivateVoiceCallSessionManager.remoteVideoStreams.collectAsStateWithLifecycle()
    val dmMicActive by PrivateVoiceCallSessionManager.isMicActive.collectAsStateWithLifecycle()

    val heldRoomMgr = remember(session.sourceType, session.sourceId) {
        if (session.sourceType == FloatingVideoSourceType.ROOM) {
            GlobalFloatingVideoManager.currentRoomManagerFor(session.sourceId)
        } else null
    }
    val emptyLocalTrackFlow = remember { MutableStateFlow<LocalVideoTrack?>(null) }
    val emptyRemoteTrackMapFlow = remember { MutableStateFlow<Map<String, RemoteVideoTrack>>(emptyMap()) }
    val emptyRemoteStreamsFlow = remember { MutableStateFlow<List<RemoteVideoStream>>(emptyList()) }
    val roomLocalVideoTrack by (heldRoomMgr?.localVideoTrack ?: emptyLocalTrackFlow).collectAsStateWithLifecycle()
    val roomRemoteVideoTracks by (heldRoomMgr?.remoteVideoTracks ?: emptyRemoteTrackMapFlow).collectAsStateWithLifecycle()
    val roomRemoteVideoStreams by (heldRoomMgr?.remoteVideoStreams ?: emptyRemoteStreamsFlow).collectAsStateWithLifecycle()

    val liveKitRoom = remember(session.sourceType, session.sourceId, heldRoomMgr) {
        GlobalFloatingVideoManager.resolveLiveKitRoom(context, session)
    } ?: return
    val currentLocalTrack = when (session.sourceType) {
        FloatingVideoSourceType.DM -> dmLocalVideoTrack
        FloatingVideoSourceType.ROOM -> roomLocalVideoTrack
    }

    val rawFloatingEntries = session.effectiveEntries()
    val allowSingleRemoteFallback = rawFloatingEntries.count { !it.isSelf } <= 1
    val floatingEntries = rawFloatingEntries.map { camEntry ->
        val matchedRemoteTrack = if (camEntry.isSelf) {
            null
        } else {
            when (session.sourceType) {
                FloatingVideoSourceType.DM -> GlobalFloatingVideoManager.matchRemoteVideoTrackForEntry(
                    entry = camEntry,
                    viewerUserId = session.viewerUserId,
                    sourceType = FloatingVideoSourceType.DM,
                    remoteTracks = dmRemoteVideoTracks,
                    remoteStreams = dmRemoteVideoStreams,
                    allowSingleFallback = allowSingleRemoteFallback
                )
                FloatingVideoSourceType.ROOM -> GlobalFloatingVideoManager.matchRemoteVideoTrackForEntry(
                    entry = camEntry,
                    viewerUserId = session.viewerUserId,
                    sourceType = FloatingVideoSourceType.ROOM,
                    remoteTracks = roomRemoteVideoTracks,
                    remoteStreams = roomRemoteVideoStreams,
                    allowSingleFallback = allowSingleRemoteFallback
                )
            }
        }
        RoomVideoStreamEntry(
            userId = camEntry.userId,
            displayName = camEntry.displayName,
            avatarColorHex = camEntry.avatarColorHex,
            staffTier = camEntry.staffTier,
            isSelf = camEntry.isSelf,
            mirror = camEntry.isSelf && session.useFrontCamera,
            localTrack = if (camEntry.isSelf) currentLocalTrack else null,
            remoteTrack = matchedRemoteTrack,
            isMicActive = if (session.sourceType == FloatingVideoSourceType.DM) dmMicActive else false
        )
    }
    if (floatingEntries.isEmpty()) return

    val selfPipEntry = if (floatingEntries.size == 1 && !floatingEntries.first().isSelf && currentLocalTrack != null) {
        RoomVideoStreamEntry(
            userId = state.currentUserId,
            displayName = state.userProfile?.displayName ?: "You",
            avatarColorHex = state.userProfile?.avatarColorHex ?: "#0088FF",
            staffTier = state.staffCapabilities.tier,
            isSelf = true,
            mirror = session.useFrontCamera,
            localTrack = currentLocalTrack,
            isMicActive = dmMicActive
        )
    } else null

    val resolvedVisibleRoute = when (state.currentRoute) {
        ROUTE_ROOM -> state.currentViewedRoomId?.let { "room/$it" } ?: state.currentRoute
        ROUTE_DM -> state.currentViewedDmThreadId?.let { "dm/$it" } ?: state.currentRoute
        else -> state.currentRoute
    }

    if (state.isInPipMode) {
        PipFullBleedFloatingVideoOverlay(
            entries = floatingEntries,
            liveKitRoom = liveKitRoom,
            selfPreviewEntry = selfPipEntry,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        FloatingResizableMultiCameraWindow(
            entries = floatingEntries,
            windowKey = "${session.sourceType.name}_${session.sourceId}",
            liveKitRoom = liveKitRoom,
            liveAmplitude = 0.45f,
            selfPreviewEntry = selfPipEntry,
            onFlipCamera = { GlobalFloatingVideoManager.flipCamera(context) },
            onDockBackToStage = {
                GlobalFloatingVideoManager.dockBackToChat { targetRoute ->
                    state.navController.navigate(targetRoute) { launchSingleTop = true }
                }
            },
            onRemoveCamera = { removedUid ->
                GlobalFloatingVideoManager.removeCameraAndCleanupIfNeeded(
                    context = context,
                    repository = floatingRepo,
                    currentlyVisibleRoute = resolvedVisibleRoute,
                    sourceId = session.sourceId,
                    userId = removedUid
                )
            },
            onClose = {
                GlobalFloatingVideoManager.closeFloatingAndEndFeed(
                    context = context,
                    repository = floatingRepo,
                    currentlyVisibleRoute = resolvedVisibleRoute
                )
            },
            onFloatOverOtherApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) state.onEnterPipMode else null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun VoxAppPttAndCallConfirmDialogs(state: VoxAppState) {
    val context = state.context
    val pendingFloatingClosePrompt by LivePttSessionManager.pendingFloatingClosePrompt.collectAsStateWithLifecycle()
    val userOptedInPttThreadIds by LivePttSessionManager.userOptedInPttThreadIds.collectAsStateWithLifecycle()
    val dndMissedSummary by DirectMessageNotificationHelper.dndMissedSummaryToShow.collectAsStateWithLifecycle()

    pendingFloatingClosePrompt?.let { closePttPrompt ->
        AlertDialog(
            onDismissRequest = { LivePttSessionManager.dismissFloatingPttClosePrompt() },
            modifier = Modifier.testTag("floating_ptt_close_confirm_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = LiveCoral,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = { Text("Close PTT Stream?") },
            text = {
                Text(
                    text = "Do you want to end the live Push-to-Talk stream with ${closePttPrompt.peerName}, or keep it open with a circle PTT button inside the Private DM? (Double-tap the circle button anytime to reopen floating PTT.)",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LivePttSessionManager.endPttSessionAndDisableInThread(
                            context = context,
                            threadId = closePttPrompt.threadId,
                            disconnectAllDmThreads = true,
                            notifyDmUsers = true
                        )
                        state.scope.launch { state.snackbarHostState.showTopMessage("Push-to-Talk stream ended.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("floating_ptt_confirm_end_button")
                ) {
                    Text("Yes, End PTT")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        LivePttSessionManager.dockFloatingPttToDm(context, closePttPrompt.threadId)
                        state.scope.launch {
                            state.snackbarHostState.showTopMessage(
                                "PTT stays open — circle PTT button docked in Private DM. Double-tap it to reopen floating PTT."
                            )
                        }
                    },
                    modifier = Modifier.testTag("floating_ptt_confirm_keep_button")
                ) {
                    Text("No, Keep Open")
                }
            }
        )
    }

    state.pendingAlwaysPttConflictPrompt?.let { alwaysPttConflict ->
        AlertDialog(
            onDismissRequest = { state.pendingAlwaysPttConflictPrompt = null },
            modifier = Modifier.testTag("always_ptt_session_conflict_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = SafetyEmerald,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = { Text("Always PTT · Switch Session?") },
            text = {
                val intro = if (alwaysPttConflict.thread.isGroup) {
                    "${alwaysPttConflict.triggerUserName} in ${alwaysPttConflict.threadTitle} just hit PTT Live."
                } else {
                    "${alwaysPttConflict.threadTitle} just hit PTT Live."
                }
                Text(
                    text = "$intro You are currently in ${alwaysPttConflict.currentSessionLabel}. Do you want to end your current session first and connect to ${alwaysPttConflict.threadTitle}?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.pendingAlwaysPttConflictPrompt = null
                        val activeCallTid = PrivateVoiceCallSessionManager.activeThreadId.value
                        if (PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
                            PrivateVoiceCallSessionManager.isConnecting.value ||
                            PrivateVoiceCallSessionManager.isCamActive.value ||
                            !activeCallTid.isNullOrBlank()
                        ) {
                            CallRingtoneEngine.stopAll()
                            if (!activeCallTid.isNullOrBlank()) {
                                GlobalFloatingVideoManager.clearFloatingStateOnly(activeCallTid)
                                val matchedCallThread = state.allDirectThreads.firstOrNull { it.id == activeCallTid }
                                if (matchedCallThread != null && !matchedCallThread.voxOfficial) {
                                    state.mainViewModel.endVoiceCallSignal(
                                        thread = matchedCallThread,
                                        forceEndSession = !matchedCallThread.isGroup
                                    )
                                }
                            }
                            PrivateVoiceCallSessionManager.endAnyActiveCall(context)
                        }
                        if (GlobalFloatingVideoManager.activeSession.value != null) {
                            val resolvedVisibleRoute = when (state.currentRoute) {
                                ROUTE_ROOM -> state.currentViewedRoomId?.let { "room/$it" } ?: state.currentRoute
                                ROUTE_DM -> state.currentViewedDmThreadId?.let { "dm/$it" } ?: state.currentRoute
                                else -> state.currentRoute
                            }
                            GlobalFloatingVideoManager.closeFloatingAndEndFeed(
                                context = context,
                                repository = state.activeSessionRepo,
                                currentlyVisibleRoute = resolvedVisibleRoute
                            )
                        }
                        if (ActiveRoomSessionManager.activeSession.value != null) {
                            ActiveRoomSessionManager.leaveMinimizedRoom(context, state.activeSessionRepo)
                        }
                        ActiveRoomSessionManager.setForegroundRoomCamActive(false)
                        ActiveRoomSessionManager.setForegroundRoomViewingLiveVideo(false)
                        if (state.currentRoute == ROUTE_ROOM) state.navController.popBackStack()
                        val otherPttTid = LivePttSessionManager.activeThreadId.value
                        if (!otherPttTid.isNullOrBlank() ||
                            LivePttSessionManager.hasAnotherActivePttSession(alwaysPttConflict.thread.id) ||
                            userOptedInPttThreadIds.any { it != alwaysPttConflict.thread.id }
                        ) {
                            LivePttSessionManager.endPttSessionAndDisableInThread(
                                context = context,
                                threadId = otherPttTid,
                                disconnectAllDmThreads = true,
                                notifyDmUsers = true
                            )
                        }
                        LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
                        state.mainViewModel.connectPttForDirectThread(
                            context = context,
                            thread = alwaysPttConflict.thread,
                            bypassSingleSessionCheck = true,
                            customConnectedMessage = "Always PTT connected with ${alwaysPttConflict.threadTitle}"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyEmerald, contentColor = Color.White),
                    modifier = Modifier.testTag("always_ptt_conflict_confirm_end_button")
                ) {
                    Text("Yes, End & Connect")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { state.pendingAlwaysPttConflictPrompt = null },
                    modifier = Modifier.testTag("always_ptt_conflict_keep_current_button")
                ) {
                    Text("Keep Current")
                }
            }
        )
    }

    if (!state.isDndActive && dndMissedSummary.isNotEmpty()) {
        DndMissedSummaryDialog(
            items = dndMissedSummary,
            onDismiss = { DirectMessageNotificationHelper.dismissDndMissedSummary(context) },
            onOpenThread = { targetThreadId ->
                DirectMessageNotificationHelper.dismissDndMissedSummary(context)
                if (targetThreadId.isNotBlank()) state.navigateForward(dmRoute(targetThreadId))
            }
        )
    }
}

@Composable
private fun VoxAppIncomingLivePttInviteOverlay(
    state: VoxAppState,
    inviteThread: DirectThread?,
    effectiveStaffTiersByUserId: Map<String, StaffTier>
) {
    if (inviteThread == null) return
    val context = state.context
    val currentUserId = state.currentUserId
    val callerUid = inviteThread.voiceCallCallerId
        .ifBlank { if (!inviteThread.isGroup) inviteThread.otherUserId(currentUserId) else "" }
    val baseCallerDisplay = inviteThread.voiceCallCallerName
        .ifBlank { inviteThread.displayTitle(currentUserId) }
        .ifBlank { "VOX User" }
    val callerDisplay = if (callerUid.isNotBlank()) {
        FriendCustomizationPrefs.resolveDisplayName(context, callerUid, baseCallerDisplay)
    } else baseCallerDisplay
    val cleanCallerDisplay = callerDisplay.trimStart('@').ifBlank { callerDisplay }
    val callerStaffTier = effectiveStaffTiersByUserId[callerUid] ?: StaffTier.USER
    val formattedCallerName = remember(cleanCallerDisplay, callerStaffTier) {
        buildAnnotatedString {
            when (callerStaffTier) {
                StaffTier.ADMIN -> {
                    withStyle(SpanStyle(color = Color(0xFFEF4444), fontWeight = FontWeight.ExtraBold)) {
                        append("@")
                    }
                    append(cleanCallerDisplay)
                }
                StaffTier.SUPPORT -> {
                    withStyle(SpanStyle(color = Color(0xFF22C55E), fontWeight = FontWeight.ExtraBold)) {
                        append("@")
                    }
                    append(cleanCallerDisplay)
                }
                else -> {
                    append(cleanCallerDisplay)
                }
            }
        }
    }
    val inviteSubtitle = if (inviteThread.isGroup) {
        "Live PTT Request · ${inviteThread.displayTitle(currentUserId)}"
    } else "Live PTT Request"

    val pulseTransition = rememberInfiniteTransition(label = "incoming_live_ptt_pulse_anim")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(720), repeatMode = RepeatMode.Reverse),
        label = "incoming_live_ptt_pulse"
    )
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(enabled = true, onClick = {})
            .padding(horizontal = 20.dp)
            .testTag("incoming_live_ptt_invite_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f + 0.5f * pulseScale)),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.12f + 0.18f * pulseScale),
                        modifier = Modifier.size(64.dp)
                    ) {}
                    Surface(shape = CircleShape, color = accentColor, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = "Incoming Live PTT request",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = inviteSubtitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedCallerName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Wants to start a Live PTT walkie-talkie session with you.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            DirectMessageNotificationHelper.cancelIncomingLivePttInvite(context, inviteThread.id)
                            state.mainViewModel.rejectIncomingLivePttInviteSignal(inviteThread)
                            state.scope.launch {
                                state.snackbarHostState.showTopMessage("Live PTT request declined.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiveCoral,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("incoming_live_ptt_reject_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Reject Live PTT request",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reject",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Button(
                        onClick = { state.requestAcceptIncomingLivePttInviteAction?.invoke(inviteThread) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafetyEmerald,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("incoming_live_ptt_accept_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "Accept Live PTT request",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Accept",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoxAppIncomingCallOverlay(
    state: VoxAppState,
    ringingThread: DirectThread?
) {
    if (ringingThread == null) return
    val context = state.context
    val currentUserId = state.currentUserId
    val callerUid = ringingThread.voiceCallCallerId
        .ifBlank { if (!ringingThread.isGroup) ringingThread.otherUserId(currentUserId) else "" }
    val baseCallerDisplay = ringingThread.voiceCallCallerName
        .ifBlank { ringingThread.displayTitle(currentUserId) }
        .ifBlank { "VOX User" }
    val callerDisplay = if (callerUid.isNotBlank()) {
        FriendCustomizationPrefs.resolveDisplayName(context, callerUid, baseCallerDisplay)
    } else baseCallerDisplay
    val callSubtitle = if (ringingThread.isGroup) {
        "Incoming Group Voice Call · ${ringingThread.displayTitle(currentUserId)}"
    } else "Incoming Voice Call"

    val ringTransition = rememberInfiniteTransition(label = "incoming_call_ring_anim")
    val pulseScale by ringTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(700), repeatMode = RepeatMode.Reverse),
        label = "incoming_call_pulse"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.64f))
            .clickable(enabled = true, onClick = {})
            .padding(horizontal = 20.dp)
            .testTag("incoming_voice_call_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.35f + 0.5f * pulseScale)),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 350.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = SafetyEmerald.copy(alpha = 0.10f + 0.18f * pulseScale),
                        modifier = Modifier.size(64.dp)
                    ) {}
                    Surface(shape = CircleShape, color = SafetyEmerald, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Incoming voice call",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = callSubtitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
                        color = SafetyEmerald,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = callerDisplay,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val inAnotherVideoOrAudioSession = PrivateVoiceCallSessionManager.hasAnotherActiveSession(ringingThread.id)
                    Text(
                        text = if (inAnotherVideoOrAudioSession) {
                            "Accepting will end your current video/audio session."
                        } else {
                            "Active PTT sessions pause and resume after the call."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            CallRingtoneEngine.stopIncomingRing()
                            DirectMessageNotificationHelper.cancelIncomingVoiceCall(context, ringingThread.id)
                            state.mainViewModel.rejectIncomingVoiceCallSignal(ringingThread)
                            state.scope.launch { state.snackbarHostState.showTopMessage("Voice call declined.") }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LiveCoral, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("incoming_call_reject_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.CallEnd, contentDescription = "Reject voice call", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Reject", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Button(
                        onClick = { state.requestAcceptIncomingCallAction?.invoke(ringingThread) },
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyEmerald, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("incoming_call_accept_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Call, contentDescription = "Accept voice call", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Accept", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
                OutlinedButton(
                    onClick = {
                        CallRingtoneEngine.stopIncomingRing()
                        DirectMessageNotificationHelper.cancelIncomingVoiceCall(context, ringingThread.id)
                        state.mainViewModel.rejectIncomingVoiceCallSignal(ringingThread)
                        state.mainViewModel.sendQuickReplyToThread(thread = ringingThread, replyText = "I'll call you right back!")
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("incoming_call_right_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubble,
                        contentDescription = "Call right back",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Call Right Back", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
private fun VoxAppIncomingLiveVideoOverlay(
    state: VoxAppState,
    incomingVoiceCallThread: DirectThread?
) {
    val isLockScreenOpen by LivePttSessionManager.isLockScreenOpen.collectAsStateWithLifecycle()
    val activePrivateCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val isAnyPrivateVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val isAnyPrivateCamActive by PrivateVoiceCallSessionManager.isCamActive.collectAsStateWithLifecycle()
    val isAnyPrivateSessionConnected by PrivateVoiceCallSessionManager.isConnected.collectAsStateWithLifecycle()
    val globalFloatingVideo by GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
    val pendingExternalVideoJoinState by PendingDmVideoJoinStore.pending.collectAsStateWithLifecycle()

    LaunchedEffect(state.allDirectThreads, state.currentUserId) {
        val activeKeys = buildSet {
            state.allDirectThreads.forEach { t ->
                t.videoBroadcasterIds.forEach { uid ->
                    if (uid.isNotBlank() && uid != state.currentUserId) add("${t.id}:$uid")
                }
            }
        }
        state.dismissedLiveVideoKeys.removeAll { it !in activeKeys }
    }

    val incomingLiveVideoInvite = remember(
        state.allDirectThreads,
        state.currentUserId,
        state.dismissedLiveVideoKeys.size,
        state.isClearingOnLogin,
        state.isSuspendedNow,
        state.isReturningDeviceFlagged,
        state.isCompanySubAccountLockedOut,
        incomingVoiceCallThread,
        isLockScreenOpen,
        activePrivateCallThreadId,
        isAnyPrivateVoiceCallActive,
        isAnyPrivateCamActive,
        isAnyPrivateSessionConnected,
        globalFloatingVideo,
        pendingExternalVideoJoinState,
        state.isDndActive
    ) {
        if (state.isClearingOnLogin ||
            state.isSuspendedNow ||
            state.isReturningDeviceFlagged ||
            state.isCompanySubAccountLockedOut ||
            state.isDndActive ||
            incomingVoiceCallThread != null ||
            isLockScreenOpen ||
            pendingExternalVideoJoinState != null
        ) {
            null
        } else {
            val hasAnyActiveVideoOrAudioSession = isAnyPrivateVoiceCallActive || isAnyPrivateCamActive || isAnyPrivateSessionConnected
            var matched: Triple<DirectThread, String, String>? = null
            for (thread in state.allDirectThreads) {
                if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(state.currentUserId)) continue
                if (hasAnyActiveVideoOrAudioSession && activePrivateCallThreadId != thread.id) continue
                if (globalFloatingVideo != null &&
                    !(globalFloatingVideo?.sourceType == FloatingVideoSourceType.DM && globalFloatingVideo?.sourceId == thread.id)
                ) continue
                val broadcasterUid = thread.videoBroadcasterIds.firstOrNull { uid -> uid.isNotBlank() && uid != state.currentUserId } ?: continue
                val key = "${thread.id}:$broadcasterUid"
                if (key in state.dismissedLiveVideoKeys) continue
                val alreadyConnectedOnThread = activePrivateCallThreadId == thread.id &&
                    (isAnyPrivateVoiceCallActive || isAnyPrivateCamActive || isAnyPrivateSessionConnected)
                val alreadyFloatingOnThread = globalFloatingVideo?.sourceType == FloatingVideoSourceType.DM &&
                    globalFloatingVideo?.sourceId == thread.id
                if (alreadyConnectedOnThread || alreadyFloatingOnThread) continue
                val baseName = if (thread.isGroup) {
                    LiveDisplayNameRegistry.resolveOrNull(broadcasterUid)
                        ?: thread.participantNamesById[broadcasterUid]?.ifBlank { null }
                        ?: thread.displayTitle(state.currentUserId)
                } else {
                    thread.otherName(state.currentUserId)
                }.ifBlank { "VOX User" }
                val resolvedName = FriendCustomizationPrefs.resolveDisplayName(state.context, broadcasterUid, baseName)
                matched = Triple(thread, broadcasterUid, resolvedName)
                break
            }
            matched
        }
    }

    val videoInvite = incomingLiveVideoInvite ?: return
    val (videoThread, broadcasterUid, broadcasterName) = videoInvite
    val videoKey = "${videoThread.id}:$broadcasterUid"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.60f))
            .clickable(enabled = true, onClick = {})
            .padding(horizontal = 20.dp)
            .testTag("incoming_live_video_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
            tonalElevation = 10.dp,
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(62.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Live video invite",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (videoThread.isGroup) "Live Group Video · ${videoThread.displayTitle(state.currentUserId)}" else "Started Live Video",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = broadcasterName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Would you like to join Video, Audio, or both? Video starts with audio off unless you choose Audio.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = {
                        val (callAllowed, blockReason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(videoThread.id)
                        if (!callAllowed) {
                            state.scope.launch {
                                state.snackbarHostState.showTopMessage(blockReason ?: "You can only be in 1 phone voice call at a time.")
                            }
                        } else {
                            state.openVideoWithModeFromPromptAction?.invoke(videoThread, broadcasterUid, broadcasterName, DmVideoJoinMode.VIDEO_ONLY)
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("incoming_video_join_video_only_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Videocam, contentDescription = "Join video with audio off", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Join Video (Audio Off)", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { state.requestJoinVideoAudioOnlyAction?.invoke(videoThread, broadcasterUid) },
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyEmerald, contentColor = Color.White),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("incoming_video_join_audio_only_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Call, contentDescription = "Join audio only", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Join Audio Only", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { state.requestJoinVideoAndAudioAction?.invoke(videoThread, broadcasterUid, broadcasterName) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("incoming_video_join_both_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Mic, contentDescription = "Join video and audio", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Join Video & Audio", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = {
                        if (videoKey !in state.dismissedLiveVideoKeys) state.dismissedLiveVideoKeys.add(videoKey)
                        state.scope.launch { state.snackbarHostState.showTopMessage("Declined live video from $broadcasterName.") }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("incoming_video_decline_button")
                ) {
                    Text(text = "Decline", color = LiveCoral, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VoxAppGlobalDialogsAndViewers(
    state: VoxAppState,
    staffUserQuickController: StaffUserQuickController,
    disguisedAdminUserIds: Set<String>,
    effectiveStaffTiersByUserId: Map<String, StaffTier>
) {
    val context = state.context
    val currentUserId = state.currentUserId
    val mainViewModel = state.mainViewModel
    val activeLimitPopup by UsageQuotaManager.activeLimitPopup.collectAsStateWithLifecycle()

    activeLimitPopup?.let { limitPrompt ->
        LimitHitUpgradeDialog(
            prompt = limitPrompt,
            onDismiss = { suppress24h -> UsageQuotaManager.dismissLimitPopup(suppress24h = suppress24h, context = context) },
            onUpgradeTier = { targetTier ->
                UsageQuotaManager.dismissLimitPopup()
                val hostActivity = context as? Activity
                if (hostActivity != null) state.playBillingManager.launchSubscription(hostActivity, targetTier)
                else state.openProfileBuyPoints()
            },
            onComparePlans = {
                UsageQuotaManager.dismissLimitPopup()
                state.openProfileBuyPoints()
            },
            onBuyMinutePack = { pack ->
                UsageQuotaManager.dismissLimitPopup()
                val purchaseNotice = state.userProfile?.minutePackPurchaseRestrictionNotice(
                    pack = pack,
                    isAdmin = state.realStaffCapabilities.isAdmin,
                    nowMs = state.nowClockMs
                )
                if (purchaseNotice != null) {
                    state.scope.launch { state.snackbarHostState.showTopMessage(purchaseNotice) }
                } else {
                    val hasEnoughPoints = state.staffCapabilities.isStaff || (state.userProfile?.pointsBalance ?: 0L) >= pack.pointsCost
                    if (hasEnoughPoints) {
                        mainViewModel.purchaseMinutePack(pack = pack, onInsufficientPoints = { state.openProfileBuyPoints() })
                    } else {
                        val hostActivity = context as? Activity
                        if (hostActivity != null) state.playBillingManager.launchMinutePackPurchase(hostActivity, pack)
                        else state.openProfileBuyPoints()
                    }
                }
            },
            onOpenStore = {
                UsageQuotaManager.dismissLimitPopup()
                state.openProfileBuyPoints()
            }
        )
    }

    if (state.showGiftMinutePackDialog) {
        GiftMinutePackDialog(
            currentUserId = currentUserId,
            preselectedTarget = state.giftMinutePackTarget,
            initialPack = state.giftMinutePackInitialPack,
            directoryEntries = state.visibleDirectoryEntries,
            userPointsBalance = state.userProfile?.pointsBalance ?: 0L,
            isStaffFreePerks = state.staffCapabilities.isStaff,
            isProcessingWallet = state.isWalletBusy,
            playBillingManager = state.playBillingManager,
            onDismiss = { state.showGiftMinutePackDialog = false },
            onGiftWithPoints = { targetUid, targetName, pack ->
                mainViewModel.giftMinutePackToUser(
                    targetUserId = targetUid,
                    targetName = targetName,
                    pack = pack,
                    onInsufficientPoints = {
                        state.showGiftMinutePackDialog = false
                        state.openProfileBuyPoints()
                    },
                    onGifted = { state.showGiftMinutePackDialog = false }
                )
            },
            onGiftWithPlay = { targetUid, targetName, pack ->
                val giftNotice = if (!state.realStaffCapabilities.isAdmin) {
                    state.userProfile?.featureRestrictionNotice(RestrictableFeature.GIFTING, state.nowClockMs)
                } else null
                if (giftNotice != null) {
                    state.showGiftMinutePackDialog = false
                    state.scope.launch { state.snackbarHostState.showTopMessage(giftNotice) }
                } else {
                    val hostActivity = context as? Activity
                    if (hostActivity != null) {
                        state.showGiftMinutePackDialog = false
                        state.playBillingManager.launchMinutePackPurchase(
                            activity = hostActivity,
                            pack = pack,
                            recipientUserId = targetUid,
                            recipientDisplayName = targetName
                        )
                    }
                }
            }
        )
    }

    if (state.showNewUserPermissionsSetup) {
        NewUserPermissionsSetupDialog(
            onOpenOverlaySettings = { openAlwaysOnTopSettings(context) },
            onDismiss = {
                state.dismissedQuickPermissionsThisSession = true
                state.showNewUserPermissionsSetup = false
                VoxQuickStartPrefs.markQuickPermissionsSetupCompleted(context, currentUserId)
                DirectMessageNotificationPrefs.setPromptedOverlayOnFirstOpen(context, true)
            }
        )
    }

    if (state.showAgeVerificationDialog) {
        AgeVerificationDialog(
            userEmail = FirebaseAuth.getInstance().currentUser?.email,
            onConfirmBirthYear = { birthYear, verificationSource ->
                mainViewModel.verifyAge18Plus(birthYear = birthYear, verificationSource = verificationSource) {
                    state.showAgeVerificationDialog = false
                }
            },
            onDismiss = { state.showAgeVerificationDialog = false }
        )
    }

    val realProfileForPolicyGate = state.realUserProfile
    val hasPendingOnboardingPolicy = remember(realProfileForPolicyGate?.acceptedPolicyVersion, currentUserId) {
        PolicyAcceptancePrefs.getPendingAcceptanceVersion(context) == LegalPolicyConfig.CURRENT_POLICY_VERSION
    }
    val requiresPolicyAcceptanceGate = realProfileForPolicyGate != null &&
        realProfileForPolicyGate.acceptedPolicyVersion != LegalPolicyConfig.CURRENT_POLICY_VERSION &&
        !hasPendingOnboardingPolicy &&
        !state.localPolicyAcceptedThisSession &&
        !realProfileForPolicyGate.globallyBanned
    if (requiresPolicyAcceptanceGate) {
        MandatoryPolicyAgreementDialog(
            isSaving = state.isSavingPolicyAcceptance,
            errorMessage = state.policyAcceptanceError,
            onAccept = {
                state.isSavingPolicyAcceptance = true
                state.policyAcceptanceError = null
                mainViewModel.acceptLegalPolicies(policyVersion = LegalPolicyConfig.CURRENT_POLICY_VERSION) { result ->
                    state.isSavingPolicyAcceptance = false
                    result.onSuccess {
                        state.localPolicyAcceptedThisSession = true
                    }.onFailure { err ->
                        state.policyAcceptanceError = err.message ?: "Could not save agreement. Please try again."
                    }
                }
            }
        )
    }

    state.notifViewerPost?.let { targetPost ->
        val myPostsState by mainViewModel.myPostsState.collectAsStateWithLifecycle()
        val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()
        val myPostsList = (myPostsState as? UiState.Success)?.data.orEmpty()
        val recentPostsList = (recentPostsState as? UiState.Success)?.data.orEmpty()
        LaunchedEffect(targetPost.id) {
            if (targetPost.id.isNotBlank()) {
                val fetched = mainViewModel.fetchProfilePostById(targetPost.id)
                if (fetched != null && state.notifViewerPost?.id == targetPost.id) {
                    state.notifViewerPost = fetched
                }
            }
        }
        val livePost = myPostsList.firstOrNull { it.id == targetPost.id }
            ?: recentPostsList.firstOrNull { it.id == targetPost.id }
            ?: targetPost
        NotificationPostViewerDialog(
            post = livePost,
            currentUserId = currentUserId,
            userProfile = state.userProfile,
            directoryEntries = state.visibleDirectoryEntries,
            staffCapabilities = state.staffCapabilities,
            isProcessingWallet = state.isWalletBusy,
            initialOpenComments = state.notifViewerOpenComments,
            onOpenUserProfile = { uid -> if (uid.isNotBlank()) state.globalProfilePeekUserId = uid },
            onToggleLikePost = { p ->
                mainViewModel.toggleLikePost(p)
                if (myPostsList.none { it.id == p.id } && recentPostsList.none { it.id == p.id }) {
                    state.scope.launch {
                        delay(350L)
                        mainViewModel.fetchProfilePostById(p.id)?.let { state.notifViewerPost = it }
                    }
                }
            },
            onTogglePostReaction = { p, emoji ->
                mainViewModel.togglePostReaction(p, emoji)
                if (myPostsList.none { it.id == p.id } && recentPostsList.none { it.id == p.id }) {
                    state.scope.launch {
                        delay(350L)
                        mainViewModel.fetchProfilePostById(p.id)?.let { state.notifViewerPost = it }
                    }
                }
            },
            onObservePostComments = mainViewModel::observePostComments,
            onAddPostComment = mainViewModel::addPostComment,
            onReplyPostComment = { p, text, replyTo, onSent -> mainViewModel.addPostCommentReply(p, text, replyTo, onSent) },
            onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
            onEditPostComment = mainViewModel::editPostComment,
            onDeletePostComment = mainViewModel::deletePostComment,
            onEditPost = mainViewModel::updateProfilePost,
            onDeletePost = { p ->
                mainViewModel.deleteProfilePost(p)
                state.notifViewerPost = null
                state.notifViewerOpenComments = false
            },
            onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
            onExternalSharePost = mainViewModel::recordExternalPostShare,
            onBoostPost = mainViewModel::boostProfilePost,
            onOpenBuyPoints = state::openProfileBuyPoints,
            onReportContent = mainViewModel::reportProfileContent,
            onDismiss = {
                state.notifViewerPost = null
                state.notifViewerOpenComments = false
            }
        )
    }

    state.miniUserPostsTarget?.let { postsTarget ->
        val myPostsState by mainViewModel.myPostsState.collectAsStateWithLifecycle()
        val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()
        val combinedLivePosts = remember(myPostsState, recentPostsState) {
            val a = (myPostsState as? UiState.Success)?.data.orEmpty()
            val b = (recentPostsState as? UiState.Success)?.data.orEmpty()
            (a + b).distinctBy { it.id }
        }
        MiniUserPostsDialog(
            target = postsTarget,
            livePostsPool = combinedLivePosts,
            currentUserId = currentUserId,
            userProfile = state.userProfile,
            directoryEntries = state.visibleDirectoryEntries,
            staffCapabilities = state.staffCapabilities,
            isProcessingWallet = state.isWalletBusy,
            onLoadUserPosts = { uid -> mainViewModel.fetchRecentPostsForUser(uid, limit = 10) },
            onFetchPostById = mainViewModel::fetchProfilePostById,
            onOpenUserProfile = { uid -> if (uid.isNotBlank()) state.globalProfilePeekUserId = uid },
            onToggleLikePost = mainViewModel::toggleLikePost,
            onTogglePostReaction = mainViewModel::togglePostReaction,
            onObservePostComments = mainViewModel::observePostComments,
            onAddPostComment = mainViewModel::addPostComment,
            onReplyPostComment = { p, text, replyTo, onSent -> mainViewModel.addPostCommentReply(p, text, replyTo, onSent) },
            onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
            onEditPostComment = mainViewModel::editPostComment,
            onDeletePostComment = mainViewModel::deletePostComment,
            onEditPost = mainViewModel::updateProfilePost,
            onDeletePost = mainViewModel::deleteProfilePost,
            onSharePostToFeed = mainViewModel::shareProfilePostToFeed,
            onExternalSharePost = mainViewModel::recordExternalPostShare,
            onBoostPost = mainViewModel::boostProfilePost,
            onOpenBuyPoints = state::openProfileBuyPoints,
            onReportContent = mainViewModel::reportProfileContent,
            onDismiss = { state.miniUserPostsTarget = null }
        )
    }

    state.miniUserPhotosTarget?.let { photosTarget ->
        val myPostsState by mainViewModel.myPostsState.collectAsStateWithLifecycle()
        val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()
        val combinedLivePosts = remember(myPostsState, recentPostsState) {
            val a = (myPostsState as? UiState.Success)?.data.orEmpty()
            val b = (recentPostsState as? UiState.Success)?.data.orEmpty()
            (a + b).distinctBy { it.id }
        }
        MiniUserPhotosDialog(
            target = photosTarget,
            livePostsPool = combinedLivePosts,
            currentUserId = currentUserId,
            userProfile = state.userProfile,
            directoryEntries = state.visibleDirectoryEntries,
            staffCapabilities = state.staffCapabilities,
            onLoadUserPhotoPosts = { uid -> mainViewModel.fetchPhotoPostsForUser(uid, limit = 100) },
            onFetchPostById = mainViewModel::fetchProfilePostById,
            onOpenUserProfile = { uid -> if (uid.isNotBlank()) state.globalProfilePeekUserId = uid },
            onTogglePostReaction = mainViewModel::togglePostReaction,
            onObservePostComments = mainViewModel::observePostComments,
            onAddPostComment = mainViewModel::addPostComment,
            onReplyPostComment = { p, text, replyTo, onSent -> mainViewModel.addPostCommentReply(p, text, replyTo, onSent) },
            onTogglePostCommentReaction = mainViewModel::togglePostCommentReaction,
            onEditPostComment = mainViewModel::editPostComment,
            onDeletePostComment = mainViewModel::deletePostComment,
            onReportContent = mainViewModel::reportProfileContent,
            onDismiss = { state.miniUserPhotosTarget = null }
        )
    }

    state.notifViewerStory?.let { targetStory ->
        val liveStory = state.activeStories.firstOrNull { it.id == targetStory.id } ?: targetStory
        val authorEntry = state.visibleDirectoryEntries.firstOrNull { it.userId == liveStory.authorId }
        val isOwnStory = liveStory.authorId == currentUserId
        val userProfile = state.userProfile
        val storyGroup = UserStoryGroup(
            authorId = liveStory.authorId,
            authorName = when {
                isOwnStory && userProfile != null -> userProfile.effectiveDisplayName()
                authorEntry != null -> authorEntry.effectiveDisplayName()
                else -> liveStory.authorName
            }.ifBlank { "VOX User" },
            authorHandle = when {
                isOwnStory && userProfile != null -> userProfile.handle
                authorEntry != null -> authorEntry.handle
                else -> liveStory.authorHandle
            },
            authorColorHex = when {
                isOwnStory && userProfile != null -> userProfile.avatarColorHex
                authorEntry != null -> authorEntry.avatarColorHex
                else -> liveStory.authorColorHex
            },
            authorPhotoBase64 = when {
                isOwnStory && userProfile != null -> userProfile.photoBase64
                authorEntry != null -> authorEntry.photoBase64
                else -> liveStory.authorPhotoBase64
            },
            authorTier = when {
                isOwnStory -> state.staffCapabilities.tier
                authorEntry != null -> authorEntry.tierEnum()
                else -> liveStory.authorTierEnum()
            },
            stories = listOf(liveStory),
            isOnline = true,
            hasUnviewed = false,
            isFriendsOnly = liveStory.isFriendsOnlyStory()
        )
        FullScreenStoryViewerDialog(
            storyGroups = listOf(storyGroup),
            initialGroupIndex = 0,
            initialStoryIndex = 0,
            initialOpenComments = state.notifViewerStoryOpenComments,
            sourceScreen = "notification",
            currentUserId = currentUserId,
            isAdmin = state.staffCapabilities.isAdmin,
            onReactToStory = mainViewModel::togglePostReaction,
            onDeleteStory = { deleted ->
                mainViewModel.deleteProfilePost(deleted)
                state.notifViewerStory = null
                state.notifViewerStoryOpenComments = false
            },
            onMessageAuthor = { authorId, authorName, authorColor, authorTier ->
                state.notifViewerStory = null
                state.notifViewerStoryOpenComments = false
                mainViewModel.startPrivateChat(
                    otherUserId = authorId,
                    otherName = authorName,
                    otherColorHex = authorColor,
                    otherTier = authorTier,
                    onThreadReady = { threadId -> state.navigateForward("dm/$threadId") }
                )
            },
            onOpenAuthorProfile = { uid ->
                state.notifViewerStory = null
                state.notifViewerStoryOpenComments = false
                if (uid.isNotBlank()) state.globalProfilePeekUserId = uid
            },
            onDismiss = {
                state.notifViewerStory = null
                state.notifViewerStoryOpenComments = false
            },
            onLoadStoryVideoChunks = mainViewModel::loadStoryVideoChunks,
            onEditStory = { story, encodedText -> mainViewModel.updateProfilePost(story, encodedText) },
            onLikeStory = mainViewModel::toggleLikePost,
            onObserveStoryComments = mainViewModel::observePostComments,
            onAddStoryComment = mainViewModel::addPostComment,
            onReplyStoryComment = { p, text, replyTo, onSent -> mainViewModel.addPostCommentReply(p, text, replyTo, onSent) },
            onToggleStoryCommentReaction = mainViewModel::togglePostCommentReaction,
            onEditStoryComment = mainViewModel::editPostComment,
            onDeleteStoryComment = mainViewModel::deletePostComment,
            onQuickReplyToStory = { authorId, authorName, authorColor, authorTier, snippet, replyText, cb ->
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
            onReportContent = mainViewModel::reportProfileContent
        )
    }

    state.globalProfilePeekUserId?.let { peekUid ->
        val myPostsState by mainViewModel.myPostsState.collectAsStateWithLifecycle()
        val recentPostsState by mainViewModel.recentPostsState.collectAsStateWithLifecycle()
        val profileViews by mainViewModel.profileViewsState.collectAsStateWithLifecycle()
        val peekEntry = remember(state.visibleDirectoryEntries, state.directoryEntries, peekUid) {
            state.visibleDirectoryEntries.firstOrNull { it.userId == peekUid }
                ?: state.directoryEntries.firstOrNull { it.userId == peekUid }
        }
        val peekFriendship = remember(state.friendships, peekUid, currentUserId) {
            state.friendships.firstOrNull { it.otherUserId(currentUserId) == peekUid }
        }
        val combinedPostsPool = remember(myPostsState, recentPostsState) {
            val a = (myPostsState as? UiState.Success)?.data.orEmpty()
            val b = (recentPostsState as? UiState.Success)?.data.orEmpty()
            (a + b).distinctBy { it.id }
        }
        val postFallback = remember(peekUid, combinedPostsPool) { combinedPostsPool.firstOrNull { it.authorId == peekUid } }
        val profileViewFallback = remember(peekUid, profileViews) { profileViews.firstOrNull { it.viewerId == peekUid } }
        val isPeekingSelf = peekUid == currentUserId
        val fallbackName = peekEntry?.effectiveDisplayName()?.ifBlank { null }
            ?: (if (isPeekingSelf) state.userProfile?.effectiveDisplayName()?.ifBlank { null } else null)
            ?: peekFriendship?.otherName(currentUserId)?.ifBlank { null }
            ?: postFallback?.authorName?.ifBlank { null }
            ?: profileViewFallback?.viewerName?.ifBlank { null }
            ?: "Member"
        val fallbackColor = peekEntry?.avatarColorHex?.ifBlank { null }
            ?: (if (isPeekingSelf) state.userProfile?.avatarColorHex?.ifBlank { null } else null)
            ?: peekFriendship?.otherColorHex(currentUserId)?.ifBlank { null }
            ?: postFallback?.authorColorHex?.ifBlank { null }
            ?: profileViewFallback?.viewerColorHex?.ifBlank { null }
            ?: "#0088FF"
        val isPeekingDisguisedAdmin = !isPeekingSelf && (
            peekEntry?.isAdminIdentityDisguised() == true || peekUid in disguisedAdminUserIds
            )
        val fallbackPhoto = if (isPeekingDisguisedAdmin) "" else {
            peekEntry?.effectivePhotoBase64()?.ifBlank { null }
                ?: (if (isPeekingSelf) state.userProfile?.photoBase64?.ifBlank { null } else null)
                ?: postFallback?.authorPhotoBase64?.ifBlank { null }
                ?: profileViewFallback?.viewerPhotoBase64?.ifBlank { null }
                ?: ""
        }
        val fallbackTier = when {
            isPeekingDisguisedAdmin -> peekEntry?.tierEnum() ?: effectiveStaffTiersByUserId[peekUid] ?: StaffTier.USER
            else -> peekEntry?.tierEnum()
                ?: (if (isPeekingSelf) state.staffCapabilities.tier else null)
                ?: peekFriendship?.otherTier(currentUserId)
                ?: postFallback?.authorTierEnum()
                ?: profileViewFallback?.viewerTierEnum()
                ?: StaffTier.USER
        }
        ProfilePeekBottomSheet(
            targetUserId = peekUid,
            directoryEntry = peekEntry,
            fallbackDisplayName = fallbackName,
            fallbackColorHex = fallbackColor,
            fallbackPhotoBase64 = fallbackPhoto,
            fallbackTier = fallbackTier,
            fallbackAge = if (isPeekingSelf) (state.userProfile?.effectiveAge() ?: 0) else 0,
            fallbackSex = if (isPeekingSelf) (state.userProfile?.sexEnum() ?: UserSex.UNSPECIFIED) else UserSex.UNSPECIFIED,
            currentUserId = currentUserId,
            isViewerStaff = state.staffCapabilities.isStaff,
            friendship = peekFriendship,
            activeStories = state.activeStories,
            recentPosts = combinedPostsPool,
            onLoadRecentPosts = mainViewModel::fetchRecentPostsForUser,
            onOpenPost = { post ->
                state.globalProfilePeekUserId = null
                state.openPostViewer(post, openComments = false)
            },
            showMessageButton = !isPeekingSelf,
            onWatchStory = { group ->
                state.globalProfilePeekUserId = null
                val firstStory = group.stories.firstOrNull()
                if (firstStory != null) {
                    state.openStoryViewer(firstStory, openComments = false)
                } else {
                    state.openUserProfile(peekUid)
                }
            },
            onAddFriend = { entry -> mainViewModel.sendFriendRequest(entry) },
            onAcceptFriendRequest = { f -> state.handleAcceptFriendRequest(f) },
            onMessageUser = {
                state.globalProfilePeekUserId = null
                mainViewModel.startPrivateChat(
                    otherUserId = peekUid,
                    otherName = fallbackName,
                    otherColorHex = fallbackColor,
                    otherTier = fallbackTier,
                    onThreadReady = { threadId -> state.navigateForward("dm/$threadId") }
                )
            },
            onOpenFullProfile = {
                state.globalProfilePeekUserId = null
                state.openUserProfile(peekUid)
            },
            onDismiss = { state.globalProfilePeekUserId = null }
        )
    }

    state.addUserToPttThreadTarget?.let { targetThread ->
        AddUserToDirectThreadDialog(
            thread = targetThread,
            currentUserId = currentUserId,
            directoryUsers = state.visibleDirectoryEntries,
            onDismiss = { state.addUserToPttThreadTarget = null },
            onSelectUser = { candidate ->
                state.addUserToPttThreadTarget = null
                mainViewModel.addUserToPrivateChat(
                    currentThread = targetThread,
                    addedUser = candidate,
                    preservePttSession = true,
                    appContext = context,
                    onOpenThread = { nextThreadId ->
                        state.navController.navigate(dmRoute(nextThreadId)) { launchSingleTop = true }
                    }
                )
            }
        )
    }

    state.addUserToVoiceCallThreadTarget?.let { targetThread ->
        AddUserToDirectThreadDialog(
            thread = targetThread,
            currentUserId = currentUserId,
            directoryUsers = state.visibleDirectoryEntries,
            onDismiss = { state.addUserToVoiceCallThreadTarget = null },
            onSelectUser = { candidate ->
                state.addUserToVoiceCallThreadTarget = null
                mainViewModel.addUserToPrivateChat(
                    currentThread = targetThread,
                    addedUser = candidate,
                    preserveVoiceCall = true,
                    appContext = context,
                    onOpenThread = { nextThreadId ->
                        state.navController.navigate(dmRoute(nextThreadId)) { launchSingleTop = true }
                    }
                )
            }
        )
    }

    StaffUserQuickControlsDialogHost(controller = staffUserQuickController)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlobalQuickCreateSheetHost(
    initialMode: QuickCreateMode,
    isPublishingPost: Boolean,
    viewerIsAdultVerified: Boolean,
    userProfile: UserProfile?,
    staffTier: StaffTier,
    onRequestAgeVerification: () -> Unit,
    onCreatePost: (
        text: String,
        imageBase64: String,
        locked: Boolean,
        boostToTop: Boolean,
        onInsufficientPoints: () -> Unit,
        onPosted: () -> Unit
    ) -> Unit,
    onInsufficientPointsForBoost: () -> Unit,
    onCreateStory: (
        caption: String,
        imageBase64: String,
        backgroundStyleId: String,
        preparedVideo: PreparedReelVideo?,
        onPosted: () -> Unit
    ) -> Unit,
    reelCreateConfig: QuickCreateReelConfig,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val popupStyle = VoxTheme.popupStyle
    val vox = VoxTheme.colors
    ModalBottomSheet(
        onDismissRequest = { if (!reelCreateConfig.isPreparingMedia) onDismiss() },
        sheetState = sheetState,
        shape = popupStyle.sheetShape,
        containerColor = popupStyle.surfaceColor(vox),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        VoxLayoutTopAccentStrip()
        QuickCreatePostSheet(
            isPublishingPost = isPublishingPost,
            viewerIsAdultVerified = viewerIsAdultVerified,
            onRequestAgeVerification = onRequestAgeVerification,
            onCreatePost = onCreatePost,
            onInsufficientPointsForBoost = onInsufficientPointsForBoost,
            onDismiss = onDismiss,
            initialMode = initialMode,
            userProfile = userProfile,
            staffTier = staffTier,
            onCreateStory = onCreateStory,
            reelCreateConfig = reelCreateConfig
        )
    }
}
