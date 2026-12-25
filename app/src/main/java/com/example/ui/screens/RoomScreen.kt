package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WavingHand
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.media.PttReplayPrefs
import com.example.media.VoiceNotePlayer
import com.example.media.formatVoiceDuration
import kotlinx.coroutines.launch
import com.example.data.AlertSeverity
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.DirectoryEntry
import com.example.data.Friendship
import com.example.data.MessageType
import com.example.data.ParticipantRole
import com.example.data.ROOM_REACTION_EMOJIS
import com.example.data.RoomParticipant
import com.example.data.PostComment
import com.example.data.ProfilePost
import com.example.data.ReelChunk
import com.example.data.ReportCategory
import com.example.data.StaffCapabilities
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.media.LivePttSessionManager
import io.livekit.android.room.Room
import com.example.ui.components.ChatBoxMultiCameraOverlay
import com.example.ui.components.ChatBoxVideoBroadcastOverlay
import com.example.ui.components.MAX_VIEWED_CAMERAS
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.LocalOpenSafetyReportsByUserId
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.ReactionUsersDialog
import com.example.ui.components.RequestSuspensionDialog
import com.example.ui.components.RolePillBadge
import com.example.ui.components.RoomVideoStreamEntry
import com.example.ui.components.SafetyTagChip
import com.example.ui.components.ChatTimeBreakDivider
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.UserStoryGroup
import com.example.ui.components.formatSmartTimeDividerLabel
import com.example.ui.components.shouldGroupConsecutiveMessages
import com.example.ui.components.shouldShowTimeDivider
import com.example.ui.components.StaffSendWarningDialog
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.StaffUserReportsDialog
import com.example.ui.components.TopSnackbarOverlay
import com.example.ui.components.UserListLongPressMenuDialog
import com.example.ui.components.VoiceWaveformBars
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.openReportUsernameBorder
import com.example.ui.components.resolveReactionReactors
import com.example.ui.components.showTopMessage
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxInkPrimary
import com.example.ui.theme.VoxTheme
import com.example.ui.theme.contrastingForeground
import com.example.viewmodel.RoomViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

private data class ActionTarget(
    val userId: String,
    val displayName: String,
    val tier: StaffTier,
    val participant: RoomParticipant?,
    val message: ChatMessage?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomScreen(
    viewModel: RoomViewModel,
    userProfile: UserProfile,
    staffCapabilities: StaffCapabilities,
    availableRooms: List<ChatRoom> = emptyList(),
    directoryEntries: List<DirectoryEntry> = emptyList(),
    friendships: List<Friendship> = emptyList(),
    onSendFriendRequest: (DirectoryEntry) -> Unit = {},
    onAcceptFriendRequest: (Friendship) -> Unit = {},
    onOpenPrivateMessage: (targetUserId: String, targetName: String, targetColorHex: String, targetTier: StaffTier) -> Unit = { _, _, _, _ -> },
    onOpenUserProfile: (String) -> Unit = {},
    onSendUserToRoom: (targetUserId: String, targetName: String, targetRoom: ChatRoom, fromRoomId: String, reason: String) -> Unit = { _, _, _, _, _ -> },
    activeStories: List<ProfilePost> = emptyList(),
    recentPosts: List<ProfilePost> = emptyList(),
    onLoadUserRecentPosts: (suspend (String) -> List<ProfilePost>)? = null,
    onOpenPost: ((ProfilePost) -> Unit)? = null,
    onReactToStory: (ProfilePost, String) -> Unit = { _, _ -> },
    onLikeStory: ((ProfilePost) -> Unit)? = null,
    onDeleteStory: (ProfilePost) -> Unit = {},
    onLoadStoryVideoChunks: suspend (String) -> Result<List<ReelChunk>> = { Result.failure(IllegalStateException("Video unavailable")) },
    onObserveStoryComments: ((String) -> Flow<List<PostComment>>)? = null,
    onAddStoryComment: ((ProfilePost, String, () -> Unit) -> Unit)? = null,
    onReplyStoryComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)? = null,
    onToggleStoryCommentReaction: ((String, String, String) -> Unit)? = null,
    onEditStoryComment: ((String, PostComment, String, () -> Unit) -> Unit)? = null,
    onDeleteStoryComment: ((String, String) -> Unit)? = null,
    onReportStoryContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)? = null,
    onQuickReplyToStoryAuthor: ((
        authorUserId: String,
        authorName: String,
        authorColorHex: String,
        authorTier: StaffTier,
        storyCaptionSnippet: String,
        replyText: String,
        onResult: (Boolean, String?) -> Unit
    ) -> Unit)? = null,
    onExitRoom: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val voicePlayer = remember { VoiceNotePlayer(context) }
    val playingVoiceMessageId by voicePlayer.playingMessageId.collectAsStateWithLifecycle()
    val voicePlaybackProgress by voicePlayer.progressFraction.collectAsStateWithLifecycle()
    val heardClipIds by remember(viewModel.currentUserId) {
        PttReplayPrefs.heardClipIdsFlow(context, viewModel.currentUserId)
    }.collectAsStateWithLifecycle()
    DisposableEffect(Unit) {
        onDispose { voicePlayer.release() }
    }

    val roomState by viewModel.roomState.collectAsStateWithLifecycle()
    val participantsState by viewModel.participantsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val modLogsState by viewModel.modLogsState.collectAsStateWithLifecycle()
    val isMicActive by viewModel.isMicActive.collectAsStateWithLifecycle()
    val isCamActive by viewModel.isCamActive.collectAsStateWithLifecycle()
    val isClearingStuckUsers by viewModel.isClearingStuckUsers.collectAsStateWithLifecycle()
    DisposableEffect(isCamActive) {
        com.example.media.ActiveRoomSessionManager.setForegroundRoomCamActive(isCamActive)
        onDispose {
            com.example.media.ActiveRoomSessionManager.setForegroundRoomCamActive(false)
        }
    }
    val localVideoTrack by viewModel.liveKitManager.localVideoTrack.collectAsStateWithLifecycle()
    val remoteVideoTracks by viewModel.liveKitManager.remoteVideoTracks.collectAsStateWithLifecycle()
    val remoteVideoStreams by viewModel.liveKitManager.remoteVideoStreams.collectAsStateWithLifecycle()
    val isViewingRoomLiveVideo = remoteVideoTracks.isNotEmpty() || remoteVideoStreams.isNotEmpty()
    DisposableEffect(isViewingRoomLiveVideo) {
        com.example.media.ActiveRoomSessionManager.setForegroundRoomViewingLiveVideo(isViewingRoomLiveVideo)
        onDispose {
            com.example.media.ActiveRoomSessionManager.setForegroundRoomViewingLiveVideo(false)
        }
    }
    val liveKitConnected by viewModel.liveKitManager.isConnected.collectAsStateWithLifecycle()
    val useFrontCamera by viewModel.useFrontCamera.collectAsStateWithLifecycle()
    val isHandRaised by viewModel.isHandRaised.collectAsStateWithLifecycle()
    val pushToTalkMode by viewModel.pushToTalkMode.collectAsStateWithLifecycle()
    val liveVoiceAmplitude by viewModel.liveVoiceAmplitude.collectAsStateWithLifecycle()
    val slowModeCountdown by viewModel.slowModeCountdown.collectAsStateWithLifecycle()
    val isCurrentlyInvisible by viewModel.isCurrentlyInvisible.collectAsStateWithLifecycle()
    val isRoomAudioMutedForPtt by viewModel.isRoomAudioMutedForPtt.collectAsStateWithLifecycle()
    val pttActiveThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val pttIsConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val pttIsConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val pttPeerName by LivePttSessionManager.activePeerName.collectAsStateWithLifecycle()
    val isPttActive = !pttActiveThreadId.isNullOrBlank() && (pttIsConnected || pttIsConnecting)

    var showPttConflictDialog by remember { mutableStateOf(false) }
    var handledPttConflictForRoomId by remember { mutableStateOf<String?>(null) }
    var showPttBroadcastVideoDialog by remember { mutableStateOf(false) }
    var pendingCameraKeepPttVideoOnly by remember { mutableStateOf(false) }
    var pendingPttViewVideoTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var showModCenter by remember { mutableStateOf(false) }
    var showParticipants by remember { mutableStateOf(false) }
    var showEditRoomDialog by remember { mutableStateOf(false) }
    var showRoomStatusDropdown by remember { mutableStateOf(false) }
    var showConfirmLeaveLiveRoomDialog by remember { mutableStateOf(false) }
    var profilePeekUserId by remember { mutableStateOf<String?>(null) }
    var peekStoryGroup by remember { mutableStateOf<UserStoryGroup?>(null) }
    val clipboardManager = LocalClipboardManager.current
    var reactStripMessageId by remember(viewModel.roomId) { mutableStateOf<String?>(null) }
    var longPressMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var actionTarget by remember { mutableStateOf<ActionTarget?>(null) }
    var reactionUsersTarget by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var longPressParticipant by remember { mutableStateOf<RoomParticipant?>(null) }
    var reportTarget by remember { mutableStateOf<ActionTarget?>(null) }
    var suspendTarget by remember { mutableStateOf<ActionTarget?>(null) }
    var supportSuspensionTarget by remember { mutableStateOf<ActionTarget?>(null) }
    var alertTarget by remember { mutableStateOf<ActionTarget?>(null) }
    var viewReportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var warningTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var transferTarget by remember { mutableStateOf<ActionTarget?>(null) }
    var editUserProfileTarget by remember { mutableStateOf<UserProfile?>(null) }
    val openSafetyReportsByUserId = LocalOpenSafetyReportsByUserId.current
    var stageExpanded by remember { mutableStateOf(true) }
    var viewedCameraUserIds by remember { mutableStateOf<List<String>>(emptyList()) }
    val globalFloatingVideo by com.example.media.GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
    val pendingGlobalDockTarget by com.example.media.GlobalFloatingVideoManager.pendingDockTarget.collectAsStateWithLifecycle()
    val floatingCameraUserIds = remember(globalFloatingVideo, viewModel.roomId) {
        globalFloatingVideo
            ?.takeIf {
                it.sourceType == com.example.media.FloatingVideoSourceType.ROOM &&
                    it.sourceId == viewModel.roomId
            }
            ?.floatingUserIds()
            .orEmpty()
    }
    LaunchedEffect(pendingGlobalDockTarget, viewModel.roomId) {
        val dockedUids = com.example.media.GlobalFloatingVideoManager.consumePendingDockListFor(viewModel.roomId)
        if (dockedUids.isNotEmpty()) {
            var updated = viewedCameraUserIds
            dockedUids.forEach { dockedUid ->
                if (dockedUid.isNotBlank() && dockedUid !in updated) {
                    updated = if (updated.size >= MAX_VIEWED_CAMERAS) {
                        updated.drop(1) + dockedUid
                    } else {
                        updated + dockedUid
                    }
                }
            }
            viewedCameraUserIds = updated
            stageExpanded = true
        }
    }
    var dismissedVideoUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var messageInput by remember { mutableStateOf("") }

    LaunchedEffect(staffCapabilities) {
        viewModel.updateStaffCapabilities(staffCapabilities)
    }

    LaunchedEffect(userProfile) {
        viewModel.onUserProfileUpdated(userProfile)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val keepPttVideoOnly = pendingCameraKeepPttVideoOnly
        pendingCameraKeepPttVideoOnly = false
        if (granted) {
            if (keepPttVideoOnly && isMicActive) {
                viewModel.setMicLive(false)
            }
            viewModel.setCameraLive(true)
            if (keepPttVideoOnly) {
                scope.launch {
                    snackbarHostState.showTopMessage("Broadcasting video only — PTT Live stays active.")
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setMicLive(true)
        }
    }

    fun startRoomCameraNow(keepPttVideoOnly: Boolean) {
        if (keepPttVideoOnly && isMicActive) {
            viewModel.setMicLive(false)
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            viewModel.setCameraLive(true)
            if (keepPttVideoOnly) {
                scope.launch {
                    snackbarHostState.showTopMessage("Broadcasting video only — PTT Live stays active.")
                }
            }
        } else {
            pendingCameraKeepPttVideoOnly = keepPttVideoOnly
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestOrToggleCamera() {
        if (isCamActive) {
            viewModel.setCameraLive(false)
        } else if (isPttActive) {
            showPttBroadcastVideoDialog = true
        } else {
            startRoomCameraNow(keepPttVideoOnly = false)
        }
    }

    fun requestOrSetMic(live: Boolean) {
        if (!live) {
            viewModel.setMicLive(false)
            return
        }
        if (isPttActive && isCamActive) {
            scope.launch {
                snackbarHostState.showTopMessage("End PTT Live to enable audio in your video stream.")
            }
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) viewModel.setMicLive(true)
        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun handleRoomBack() {
        when {
            peekStoryGroup != null -> peekStoryGroup = null
            profilePeekUserId != null -> profilePeekUserId = null
            showParticipants -> showParticipants = false
            showRoomStatusDropdown -> showRoomStatusDropdown = false
            showModCenter -> showModCenter = false
            showEditRoomDialog -> showEditRoomDialog = false
            viewedCameraUserIds.isNotEmpty() -> viewedCameraUserIds = emptyList()
            reactStripMessageId != null -> reactStripMessageId = null
            isMicActive || isCamActive -> showConfirmLeaveLiveRoomDialog = true
            else -> viewModel.leaveRoomAndExit(onExitRoom)
        }
    }

    BackHandler {
        handleRoomBack()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showTopMessage(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.roomExitSignal.collect { reason ->
            snackbarHostState.showTopMessage(reason)
            viewModel.leaveRoomAndExit(onExitRoom)
        }
    }

    val room = (roomState as? UiState.Success)?.data
    val participants = (participantsState as? UiState.Success)?.data.orEmpty()
    val visibleParticipants = remember(participants) {
        participants.filter { !it.invisible }
    }
    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    var roomExpiryClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            roomExpiryClockMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val canModerateRoomForPurge = room?.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier) == true
    LaunchedEffect(allMessages, canModerateRoomForPurge, roomExpiryClockMs) {
        if (allMessages.isNotEmpty()) {
            viewModel.purgeExpiredMessages(
                messages = allMessages,
                canModerate = canModerateRoomForPurge,
                nowMs = roomExpiryClockMs
            )
        }
    }
    val visibleMessages = remember(allMessages, userProfile.blockedUserIds, roomExpiryClockMs) {
        allMessages.filterNot { msg ->
            msg.senderId in userProfile.blockedUserIds || msg.isExpired(roomExpiryClockMs)
        }
    }
    val modLogs = (modLogsState as? UiState.Success)?.data.orEmpty()

    val directoryByUid = remember(directoryEntries) {
        directoryEntries.associateBy { it.userId }
    }
    val activeRemoteVideoIdentities = remember(remoteVideoStreams, remoteVideoTracks) {
        buildSet {
            remoteVideoStreams.forEach { s ->
                if (s.identity.isNotBlank()) add(s.identity)
                if (s.participantName.isNotBlank()) add(s.participantName.trim().lowercase())
            }
            remoteVideoTracks.keys.forEach { id ->
                if (id.isNotBlank()) add(id)
            }
        }
    }
    val stuckParticipantIds = remember(
        participants,
        directoryByUid,
        roomExpiryClockMs,
        viewModel.currentUserId,
        activeRemoteVideoIdentities
    ) {
        if (directoryByUid.isEmpty()) {
            emptySet()
        } else {
            participants.mapNotNull { p ->
                if (p.userId.isBlank() || p.userId == viewModel.currentUserId) return@mapNotNull null
                val hasActiveVideo = p.userId in activeRemoteVideoIdentities ||
                    (p.displayName.isNotBlank() && p.displayName.trim().lowercase() in activeRemoteVideoIdentities)
                if (hasActiveVideo) return@mapNotNull null
                val dir = directoryByUid[p.userId]
                if (dir == null || !dir.isCurrentlyOnline(roomExpiryClockMs)) p.userId else null
            }.toSet()
        }
    }
    val visibleStuckUsersCount = remember(visibleParticipants, stuckParticipantIds) {
        visibleParticipants.count { it.userId in stuckParticipantIds }
    }

    val videoStreamEntries = remember(
        visibleParticipants,
        participants,
        directoryEntries,
        stuckParticipantIds,
        viewModel.currentUserId,
        userProfile,
        staffCapabilities,
        isCamActive,
        isMicActive,
        useFrontCamera,
        localVideoTrack,
        remoteVideoTracks,
        remoteVideoStreams
    ) {
        val entries = mutableListOf<RoomVideoStreamEntry>()
        val addedIds = mutableSetOf<String>()

        if (isCamActive || localVideoTrack != null) {
            val selfParticipant = participants.firstOrNull { it.userId == viewModel.currentUserId }
            val selfName = selfParticipant?.displayName?.ifBlank { userProfile.effectiveDisplayName() }
                ?: userProfile.effectiveDisplayName().ifBlank { "You" }
            entries += RoomVideoStreamEntry(
                userId = viewModel.currentUserId,
                displayName = selfName,
                avatarColorHex = selfParticipant?.avatarColorHex ?: userProfile.avatarColorHex,
                staffTier = selfParticipant?.staffTierEnum() ?: staffCapabilities.tier,
                isSelf = true,
                mirror = useFrontCamera,
                localTrack = localVideoTrack,
                isMicActive = isMicActive
            )
            addedIds += viewModel.currentUserId
        }

        // Build list of available remote LiveKit video streams (each includes identity + participantName + track)
        val availableStreams = if (remoteVideoStreams.isNotEmpty()) {
            remoteVideoStreams.toMutableList()
        } else {
            remoteVideoTracks.map { (id, track) ->
                com.example.media.RemoteVideoStream(identity = id, participantName = "", track = track)
            }.toMutableList()
        }

        fun consumeBestStreamFor(p: RoomParticipant): com.example.media.RemoteVideoStream? {
            // 1. Exact Firebase UID identity match
            val byIdentity = availableStreams.indexOfFirst { it.identity == p.userId }
            if (byIdentity >= 0) return availableStreams.removeAt(byIdentity)
            // 2. Match by LiveKit participant name / sandbox identity matching displayName
            val pName = p.displayName.trim()
            if (pName.isNotEmpty()) {
                val byName = availableStreams.indexOfFirst {
                    it.participantName.equals(pName, ignoreCase = true) ||
                        it.identity.equals(pName, ignoreCase = true)
                }
                if (byName >= 0) return availableStreams.removeAt(byName)
            }
            return null
        }

        // First pass: add every visible remote participant who has camActive or a directly matched stream
        val remoteEntriesWithoutTrackIndices = mutableListOf<Int>()
        visibleParticipants.forEach { p ->
            if (p.userId != viewModel.currentUserId) {
                val directMatch = consumeBestStreamFor(p)
                val isOfflineStuck = p.userId in stuckParticipantIds
                if ((p.camActive && !isOfflineStuck) || directMatch != null) {
                    val idx = entries.size
                    entries += RoomVideoStreamEntry(
                        userId = p.userId,
                        displayName = p.displayName.ifBlank { "Speaker" },
                        avatarColorHex = p.avatarColorHex,
                        staffTier = p.staffTierEnum(),
                        isSelf = false,
                        mirror = false,
                        remoteTrack = directMatch?.track,
                        isMicActive = p.micActive
                    )
                    addedIds += p.userId
                    if (directMatch == null) {
                        remoteEntriesWithoutTrackIndices += idx
                    }
                }
            }
        }

        // Second pass: if LiveKit sandbox assigned a generated identity that didn't match UID/name,
        // pair remaining active remote video streams with camActive participants still waiting for a track.
        for (idx in remoteEntriesWithoutTrackIndices) {
            if (availableStreams.isEmpty()) break
            val fallbackStream = availableStreams.removeAt(0)
            entries[idx] = entries[idx].copy(remoteTrack = fallbackStream.track)
        }

        // Third pass: any remaining remote video streams whose Firestore camActive hasn't arrived yet
        availableStreams.forEach { stream ->
            val uid = stream.identity
            if (uid.isNotBlank() && uid !in addedIds) {
                val p = participants.firstOrNull {
                    it.userId == uid ||
                        (stream.participantName.isNotBlank() && it.displayName.equals(stream.participantName, ignoreCase = true))
                }
                if (p?.invisible != true) {
                    val dir = directoryEntries.firstOrNull { it.userId == (p?.userId ?: uid) }
                    val resolvedName = p?.displayName?.ifBlank { null }
                        ?: stream.participantName.ifBlank { null }
                        ?: dir?.effectiveDisplayName()?.ifBlank { null }
                        ?: "Speaker"
                    entries += RoomVideoStreamEntry(
                        userId = p?.userId ?: uid,
                        displayName = resolvedName,
                        avatarColorHex = p?.avatarColorHex ?: dir?.avatarColorHex ?: "#0088FF",
                        staffTier = p?.staffTierEnum() ?: dir?.tierEnum() ?: StaffTier.USER,
                        isSelf = false,
                        mirror = false,
                        remoteTrack = stream.track,
                        isMicActive = p?.micActive == true
                    )
                    addedIds += (p?.userId ?: uid)
                }
            }
        }

        entries
    }

    // Ensure viewers automatically reconnect to LiveKit if a remote user turns on video
    val hasRemoteCameraActive = remember(visibleParticipants, viewModel.currentUserId) {
        visibleParticipants.any { it.userId != viewModel.currentUserId && it.camActive }
    }
    LaunchedEffect(hasRemoteCameraActive, liveKitConnected) {
        if (hasRemoteCameraActive && !liveKitConnected) {
            viewModel.ensureLiveKitConnected()
        }
    }

    LaunchedEffect(videoStreamEntries) {
        val activeIds = videoStreamEntries.mapTo(mutableSetOf()) { it.userId }
        if (viewedCameraUserIds.any { it !in activeIds }) {
            viewedCameraUserIds = viewedCameraUserIds.filter { it in activeIds }
        }
        if (floatingCameraUserIds.any { it !in activeIds }) {
            com.example.media.GlobalFloatingVideoManager.pruneInactiveCameras(viewModel.roomId, activeIds)
        }
        if (dismissedVideoUserIds.any { it !in activeIds }) {
            dismissedVideoUserIds = dismissedVideoUserIds.intersect(activeIds)
        }
        // Expand LIVE STAGE so active broadcaster names are immediately tappable
        if (videoStreamEntries.isNotEmpty()) {
            stageExpanded = true
        }
    }

    fun openRoomMiniVideoNow(uid: String) {
        if (uid in floatingCameraUserIds) {
            com.example.media.GlobalFloatingVideoManager.removeCameraFromFloating(viewModel.roomId, uid)
        }
        if (uid !in viewedCameraUserIds) {
            if (viewedCameraUserIds.size >= MAX_VIEWED_CAMERAS) {
                scope.launch {
                    snackbarHostState.showTopMessage("You can only view $MAX_VIEWED_CAMERAS cameras at a time. Close one first.")
                }
                return
            }
            viewedCameraUserIds = viewedCameraUserIds + uid
        }
        dismissedVideoUserIds = dismissedVideoUserIds - uid
        stageExpanded = true
    }

    fun popOutRoomFloatingVideoNow(uid: String) {
        val targetEntry = videoStreamEntries.firstOrNull { it.userId == uid }
        val matchedStreamId = targetEntry?.remoteTrack?.let { targetTrack ->
            remoteVideoStreams.firstOrNull { it.track === targetTrack }?.identity
        }.orEmpty()
        val activeRoom = room
        com.example.media.GlobalFloatingVideoManager.startFloatingFromRoom(
            session = com.example.media.FloatingVideoSession(
                sourceType = com.example.media.FloatingVideoSourceType.ROOM,
                sourceId = viewModel.roomId,
                sourceTitle = activeRoom?.title?.ifBlank { "Live Room" } ?: "Live Room",
                targetUserId = uid,
                matchedStreamIdentity = matchedStreamId,
                displayName = targetEntry?.displayName ?: "Member",
                avatarColorHex = targetEntry?.avatarColorHex ?: "#0088FF",
                staffTier = targetEntry?.staffTier ?: StaffTier.USER,
                isSelf = uid == viewModel.currentUserId,
                viewerUserId = viewModel.currentUserId,
                viewerDisplayName = userProfile.effectiveDisplayName(),
                viewerStaffTier = staffCapabilities.tier,
                viewerDisplayedTier = userProfile.displayedStaffTier(staffCapabilities.tier),
                roomWasInvisible = isCurrentlyInvisible,
                roomParticipantCount = activeRoom?.participantCount ?: visibleParticipants.size.toLong(),
                useFrontCamera = useFrontCamera
            ),
            liveKitManager = viewModel.liveKitManager
        )
        viewedCameraUserIds = viewedCameraUserIds - uid
        dismissedVideoUserIds = dismissedVideoUserIds - uid
    }

    fun popOutRoomFloatingBlockNow(blockEntries: List<RoomVideoStreamEntry>) {
        val capped = blockEntries.take(MAX_VIEWED_CAMERAS)
        if (capped.isEmpty()) return
        if (capped.size == 1) {
            popOutRoomFloatingVideoNow(capped.first().userId)
            return
        }
        val activeRoom = room
        val floatingEntries = capped.map { entry ->
            val matchedStreamId = entry.remoteTrack?.let { targetTrack ->
                remoteVideoStreams.firstOrNull { it.track === targetTrack }?.identity
            }.orEmpty()
            com.example.media.FloatingCameraEntry(
                userId = entry.userId,
                displayName = entry.displayName,
                avatarColorHex = entry.avatarColorHex,
                staffTier = entry.staffTier,
                isSelf = entry.userId == viewModel.currentUserId,
                matchedStreamIdentity = matchedStreamId
            )
        }
        val primary = floatingEntries.first()
        com.example.media.GlobalFloatingVideoManager.startFloatingFromRoom(
            session = com.example.media.FloatingVideoSession(
                sourceType = com.example.media.FloatingVideoSourceType.ROOM,
                sourceId = viewModel.roomId,
                sourceTitle = activeRoom?.title?.ifBlank { "Live Room" } ?: "Live Room",
                targetUserId = primary.userId,
                matchedStreamIdentity = primary.matchedStreamIdentity,
                displayName = primary.displayName,
                avatarColorHex = primary.avatarColorHex,
                staffTier = primary.staffTier,
                isSelf = primary.isSelf,
                viewerUserId = viewModel.currentUserId,
                viewerDisplayName = userProfile.effectiveDisplayName(),
                viewerStaffTier = staffCapabilities.tier,
                viewerDisplayedTier = userProfile.displayedStaffTier(staffCapabilities.tier),
                roomWasInvisible = isCurrentlyInvisible,
                roomParticipantCount = activeRoom?.participantCount ?: visibleParticipants.size.toLong(),
                useFrontCamera = useFrontCamera,
                cameraEntries = floatingEntries
            ),
            liveKitManager = viewModel.liveKitManager
        )
        val floatedIds = floatingEntries.mapTo(mutableSetOf()) { it.userId }
        viewedCameraUserIds = viewedCameraUserIds.filterNot { it in floatedIds }
        dismissedVideoUserIds = dismissedVideoUserIds - floatedIds
    }

    val onToggleMiniVideoUser: (String) -> Unit = { uid ->
        when {
            uid in floatingCameraUserIds -> {
                openRoomMiniVideoNow(uid)
            }
            uid in viewedCameraUserIds -> {
                viewedCameraUserIds = viewedCameraUserIds - uid
                dismissedVideoUserIds = dismissedVideoUserIds + uid
            }
            viewedCameraUserIds.size >= MAX_VIEWED_CAMERAS -> {
                scope.launch {
                    snackbarHostState.showTopMessage("You can only view $MAX_VIEWED_CAMERAS cameras at a time. Close one first.")
                }
            }
            uid != viewModel.currentUserId && isPttActive -> {
                val targetName = videoStreamEntries.firstOrNull { it.userId == uid }?.displayName
                    ?.ifBlank { "this user" } ?: "this user"
                pendingPttViewVideoTarget = Triple(uid, targetName, false)
            }
            else -> {
                openRoomMiniVideoNow(uid)
            }
        }
    }

    val onPopOutFloatingVideo: (String) -> Unit = { uid ->
        val alreadyViewing = uid in viewedCameraUserIds || uid in floatingCameraUserIds
        if (uid != viewModel.currentUserId && isPttActive && !alreadyViewing) {
            val targetName = videoStreamEntries.firstOrNull { it.userId == uid }?.displayName
                ?.ifBlank { "this user" } ?: "this user"
            pendingPttViewVideoTarget = Triple(uid, targetName, true)
        } else {
            popOutRoomFloatingVideoNow(uid)
        }
    }

    val onCloseSingleChatBoxVideo: (RoomVideoStreamEntry) -> Unit = { closingEntry ->
        val wasSingleSelf = viewedCameraUserIds.size <= 1 && closingEntry.userId == viewModel.currentUserId
        viewedCameraUserIds = viewedCameraUserIds - closingEntry.userId
        if (wasSingleSelf) {
            if (isCamActive) {
                viewModel.setCameraLive(false)
            }
        } else if (closingEntry.userId != viewModel.currentUserId) {
            dismissedVideoUserIds = dismissedVideoUserIds + closingEntry.userId
        }
    }

    val onCloseAllChatBoxVideos: () -> Unit = {
        val remoteIds = viewedCameraUserIds.filter { it != viewModel.currentUserId }
        viewedCameraUserIds = emptyList()
        if (remoteIds.isNotEmpty()) {
            dismissedVideoUserIds = dismissedVideoUserIds + remoteIds
        }
    }

    LaunchedEffect(room?.id) {
        if (room != null && room.status == "LIVE") {
            viewModel.ensureJoined(room, userProfile)
        }
    }

    LaunchedEffect(room?.id, isPttActive) {
        val liveRoomId = room?.takeIf { it.status == "LIVE" }?.id
        if (liveRoomId != null && isPttActive && handledPttConflictForRoomId != liveRoomId) {
            handledPttConflictForRoomId = liveRoomId
            viewModel.setRoomAudioMutedForPtt(true)
            showPttConflictDialog = true
        } else if (!isPttActive && isRoomAudioMutedForPtt) {
            viewModel.setRoomAudioMutedForPtt(false)
            showPttConflictDialog = false
        }
    }

    val canSwipeOpenParticipants = room != null && !showParticipants
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.pointerInput(canSwipeOpenParticipants) {
                if (!canSwipeOpenParticipants) return@pointerInput
                val triggerThresholdPx = 56.dp.toPx()
                var cumulativeDx = 0f
                var triggered = false
                detectHorizontalDragGestures(
                    onDragStart = {
                        cumulativeDx = 0f
                        triggered = false
                    },
                    onDragCancel = {
                        cumulativeDx = 0f
                        triggered = false
                    },
                    onDragEnd = {
                        if (!triggered && cumulativeDx <= -triggerThresholdPx) {
                            showParticipants = true
                        }
                        cumulativeDx = 0f
                        triggered = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (triggered) return@detectHorizontalDragGestures
                        cumulativeDx += dragAmount
                        if (cumulativeDx <= -triggerThresholdPx) {
                            showParticipants = true
                            triggered = true
                            cumulativeDx = 0f
                        }
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { _ ->
        when (val state = roomState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                val activeRoom = state.data
                if (activeRoom == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Room not found or ended.")
                    }
                } else {
                    val canEditRoom = activeRoom.canEditOrCloseRoom(viewModel.currentUserId, staffCapabilities.tier)
                    val isMod = activeRoom.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        val isRoomAdmin = activeRoom.isRoomAdmin(viewModel.currentUserId)
                        val invisibleTint = usernameColor(
                            staffCapabilities.tier,
                            isRoomLeader = isRoomAdmin
                        )
                        val canToggleInvisibleInRoom = activeRoom.canEnterInvisibleInRoom(viewModel.currentUserId, staffCapabilities)
                        val hasStatusDropdownItems = isRoomAudioMutedForPtt || isPttActive || isCurrentlyInvisible || canToggleInvisibleInRoom

                        // Top Live Room Header Bar
                        RoomTopBar(
                            room = activeRoom,
                            participantCount = if (participantsState is UiState.Success) {
                                visibleParticipants.size
                            } else {
                                activeRoom.participantCount.toInt()
                            },
                            isMod = isMod,
                            canEditRoom = canEditRoom,
                            hasStatusDropdown = hasStatusDropdownItems,
                            isStatusDropdownExpanded = showRoomStatusDropdown,
                            statusIndicatorColor = when {
                                isRoomAudioMutedForPtt || isPttActive -> ModAmber
                                isCurrentlyInvisible -> invisibleTint
                                else -> null
                            },
                            activeRoomManager = viewModel.liveKitManager,
                            onAudioRouteSwitched = { route ->
                                scope.launch {
                                    snackbarHostState.showTopMessage("Audio output: ${route.label}")
                                }
                            },
                            onToggleStatusDropdown = { showRoomStatusDropdown = !showRoomStatusDropdown },
                            onBack = { handleRoomBack() },
                            onMinimizeRoom = {
                                viewModel.minimizeRoomToBackground(onExitRoom)
                            },
                            onEditRoomName = { showEditRoomDialog = true },
                            onOpenParticipants = { showParticipants = true },
                            onOpenModCenter = { showModCenter = true }
                        )

                        // Global "All Rooms" Status Banner (Maintenance, Updates, Events)
                        com.example.ui.components.GlobalChatNoticeBanner(isRoomContext = true)

                        // Collapsible Top Status Dropdown (PTT Open + Invisible Mode / Hidden from room)
                        AnimatedVisibility(
                            visible = showRoomStatusDropdown && hasStatusDropdownItems,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("room_status_dropdown_panel"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Active PTT Banner (hidden inside dropdown)
                                if (isRoomAudioMutedForPtt || isPttActive) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ModAmber.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("room_ptt_audio_muted_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                                                    contentDescription = "Room audio muted while PTT is active",
                                                    tint = ModAmber,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (isRoomAudioMutedForPtt) {
                                                        "PTT Active (${pttPeerName.ifBlank { "Private Chat" }}) · Room audio muted"
                                                    } else {
                                                        "PTT Open (${pttPeerName.ifBlank { "Private Chat" }})"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = ModAmber,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            TextButton(
                                                onClick = {
                                                    LivePttSessionManager.endPttSessionAndDisableInThread(
                                                        context = context,
                                                        threadId = pttActiveThreadId,
                                                        disconnectAllDmThreads = true,
                                                        notifyDmUsers = true,
                                                        senderDisplayNameOverride = userProfile.effectiveDisplayName(),
                                                        senderTierOverride = userProfile.displayedStaffTier(staffCapabilities.tier)
                                                    )
                                                    viewModel.setRoomAudioMutedForPtt(false)
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("room_ptt_banner_close_ptt_button")
                                            ) {
                                                Text(
                                                    text = "Close PTT & Hear",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = ModAmber
                                                )
                                            }
                                        }
                                    }
                                }

                                // Stealth Invisible Mode / Hidden from room Banner & Toggle (hidden inside dropdown)
                                if (isCurrentlyInvisible || canToggleInvisibleInRoom) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isCurrentlyInvisible) {
                                            invisibleTint.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isCurrentlyInvisible) invisibleTint.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("room_invisible_mode_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (isCurrentlyInvisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (isCurrentlyInvisible) "Invisible mode active" else "Visible in room",
                                                    tint = if (isCurrentlyInvisible) invisibleTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (isCurrentlyInvisible) {
                                                        when {
                                                            staffCapabilities.isAdmin ->
                                                                "INVISIBLE MODE · Hidden from room (Admin can speak on mic anytime)"
                                                            isRoomAdmin && !staffCapabilities.isStaff ->
                                                                "INVISIBLE MODE · Hidden from room users (App Admins & Support can see you)"
                                                            else ->
                                                                "INVISIBLE MODE · Hidden from room (Go Visible to use mic)"
                                                        }
                                                    } else {
                                                        "Visible in room · Switch to Invisible Mode to hide from room"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCurrentlyInvisible) invisibleTint else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(
                                                onClick = { viewModel.toggleInRoomInvisible() },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag(
                                                    if (isCurrentlyInvisible) "go_visible_banner_button" else "room_topbar_invisible_toggle"
                                                )
                                            ) {
                                                Text(
                                                    text = if (isCurrentlyInvisible) "Go Visible" else "Go Invisible",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Exclusive App Owner Admin Mic Priority Banner
                        if (activeRoom.adminMicPriorityActive) {
                            val adminRed = usernameColor(StaffTier.ADMIN)
                            Surface(
                                color = adminRed.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Admin mic priority",
                                        tint = adminRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (staffCapabilities.isAdmin) {
                                            if (isCurrentlyInvisible) {
                                                "EXCLUSIVE ADMIN MIC LIVE (INVISIBLE) — All other microphones locked"
                                            } else {
                                                "EXCLUSIVE ADMIN MIC PRIORITY ACTIVE — Nobody else can use the mic"
                                            }
                                        } else {
                                            "Main Administrator is on the microphone — all other microphones are locked"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = adminRed
                                    )
                                }
                            }
                        }

                        // Adaptive Stage + Chat Body
                        val activeChatBoxVideoEntries = remember(videoStreamEntries, viewedCameraUserIds, floatingCameraUserIds) {
                            viewedCameraUserIds.mapNotNull { uid ->
                                videoStreamEntries.firstOrNull {
                                    it.userId == uid && it.userId !in floatingCameraUserIds
                                }
                            }.take(MAX_VIEWED_CAMERAS)
                        }
                        val roomSelfPipEntry = remember(videoStreamEntries) {
                            videoStreamEntries.firstOrNull { it.isSelf && it.activeVideoTrack != null }
                        }
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            val isWide = maxWidth >= 700.dp
                            if (isWide) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    StageSection(
                                        room = activeRoom,
                                        liveKitRoom = viewModel.liveKitManager.room,
                                        videoStreamEntries = videoStreamEntries,
                                        viewedCameraUserIds = viewedCameraUserIds,
                                        floatingCameraUserIds = floatingCameraUserIds,
                                        participants = visibleParticipants,
                                        currentUserId = viewModel.currentUserId,
                                        isCamActive = isCamActive,
                                        isMicActive = isMicActive,
                                        liveAmplitude = liveVoiceAmplitude,
                                        expanded = true,
                                        onToggleExpand = {},
                                        onToggleMiniVideoUser = onToggleMiniVideoUser,
                                        onPopOutFloatingVideo = onPopOutFloatingVideo,
                                        onCloseMiniVideo = onCloseAllChatBoxVideos,
                                        onFlipCamera = { viewModel.flipCamera() },
                                        canForceReleaseMic = isMod,
                                        onForceReleaseStageMic = {
                                            viewModel.forceReleaseStageMic(actorName = userProfile.effectiveDisplayName())
                                        },
                                        stuckUsersCount = visibleStuckUsersCount,
                                        isClearingStuckUsers = isClearingStuckUsers,
                                        onClearStuckUsers = if (isMod) {
                                            { viewModel.clearStuckUsers(actorName = userProfile.effectiveDisplayName()) }
                                        } else null,
                                            onSelectParticipant = { p ->
                                                actionTarget = ActionTarget(p.userId, p.displayName, p.staffTierEnum(), p, null)
                                            },
                                            onTapParticipantAvatar = { p ->
                                                profilePeekUserId = p.userId
                                            },
                                            modifier = Modifier
                                                .weight(0.46f)
                                                .fillMaxHeight()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(0.54f)
                                                .fillMaxHeight()
                                        ) {
                                            ChatTimelineSection(
                                                room = activeRoom,
                                                messages = visibleMessages,
                                                currentUserId = viewModel.currentUserId,
                                                directoryEntries = directoryEntries,
                                                playingVoiceMessageId = playingVoiceMessageId,
                                                voicePlaybackProgress = voicePlaybackProgress,
                                                heardClipIds = heardClipIds,
                                                onToggleVoicePlay = { msg ->
                                                    if (msg.senderId != viewModel.currentUserId) {
                                                        PttReplayPrefs.markClipHeard(context, viewModel.currentUserId, msg.id)
                                                    }
                                                    voicePlayer.togglePlay(
                                                        messageId = msg.id,
                                                        audioBase64 = msg.audioBase64,
                                                        scope = scope,
                                                        onError = { errMsg ->
                                                            scope.launch { snackbarHostState.showTopMessage(errMsg) }
                                                        }
                                                    )
                                                },
                                                reactStripMessageId = reactStripMessageId,
                                                onToggleReactStrip = { msg ->
                                                    reactStripMessageId = if (reactStripMessageId == msg.id) null else msg.id
                                                },
                                                onDismissReactStrip = { reactStripMessageId = null },
                                                onLongPressMessage = { msg ->
                                                    reactStripMessageId = null
                                                    longPressMessageTarget = msg
                                                },
                                                onUnpinMessage = { viewModel.unpinMessage() },
                                                onTapMessage = { msg ->
                                                    val p = participants.firstOrNull { it.userId == msg.senderId }
                                                    actionTarget = ActionTarget(
                                                        userId = msg.senderId,
                                                        displayName = msg.senderName,
                                                        tier = p?.staffTierEnum() ?: msg.senderTierEnum(),
                                                        participant = p,
                                                        message = msg
                                                    )
                                                },
                                                onTapAvatar = { senderUid ->
                                                    if (senderUid.isNotBlank()) {
                                                        profilePeekUserId = senderUid
                                                    }
                                                },
                                                onToggleReaction = { msg, emoji ->
                                                    viewModel.toggleMessageReaction(msg, emoji)
                                                },
                                                onLongPressReaction = { emoji, uids ->
                                                    reactionUsersTarget = emoji to uids
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        if (activeChatBoxVideoEntries.isNotEmpty()) {
                                            ChatBoxMultiCameraOverlay(
                                                entries = activeChatBoxVideoEntries,
                                                liveKitRoom = viewModel.liveKitManager.room,
                                                liveAmplitude = liveVoiceAmplitude,
                                                selfPreviewEntry = roomSelfPipEntry,
                                                onDoubleTapPopOut = { entry -> onPopOutFloatingVideo(entry.userId) },
                                                onDoubleTapPopOutBlock = { blockEntries -> popOutRoomFloatingBlockNow(blockEntries) },
                                                onFlipCamera = { viewModel.flipCamera() },
                                                onCloseCamera = onCloseSingleChatBoxVideo,
                                                onCloseAll = onCloseAllChatBoxVideos,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    StageSection(
                                        room = activeRoom,
                                        liveKitRoom = viewModel.liveKitManager.room,
                                        videoStreamEntries = videoStreamEntries,
                                        viewedCameraUserIds = viewedCameraUserIds,
                                        floatingCameraUserIds = floatingCameraUserIds,
                                        participants = visibleParticipants,
                                        currentUserId = viewModel.currentUserId,
                                        isCamActive = isCamActive,
                                        isMicActive = isMicActive,
                                        liveAmplitude = liveVoiceAmplitude,
                                        expanded = stageExpanded,
                                        onToggleExpand = { stageExpanded = !stageExpanded },
                                        onToggleMiniVideoUser = onToggleMiniVideoUser,
                                        onPopOutFloatingVideo = onPopOutFloatingVideo,
                                        onCloseMiniVideo = onCloseAllChatBoxVideos,
                                        onFlipCamera = { viewModel.flipCamera() },
                                        canForceReleaseMic = isMod,
                                        onForceReleaseStageMic = {
                                            viewModel.forceReleaseStageMic(actorName = userProfile.effectiveDisplayName())
                                        },
                                        stuckUsersCount = visibleStuckUsersCount,
                                        isClearingStuckUsers = isClearingStuckUsers,
                                        onClearStuckUsers = if (isMod) {
                                            { viewModel.clearStuckUsers(actorName = userProfile.effectiveDisplayName()) }
                                        } else null,
                                        onSelectParticipant = { p ->
                                            actionTarget = ActionTarget(p.userId, p.displayName, p.staffTierEnum(), p, null)
                                        },
                                        onTapParticipantAvatar = { p ->
                                            profilePeekUserId = p.userId
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    ) {
                                        ChatTimelineSection(
                                            room = activeRoom,
                                            messages = visibleMessages,
                                            currentUserId = viewModel.currentUserId,
                                            directoryEntries = directoryEntries,
                                            playingVoiceMessageId = playingVoiceMessageId,
                                            voicePlaybackProgress = voicePlaybackProgress,
                                            heardClipIds = heardClipIds,
                                            onToggleVoicePlay = { msg ->
                                                if (msg.senderId != viewModel.currentUserId) {
                                                    PttReplayPrefs.markClipHeard(context, viewModel.currentUserId, msg.id)
                                                }
                                                voicePlayer.togglePlay(
                                                    messageId = msg.id,
                                                    audioBase64 = msg.audioBase64,
                                                    scope = scope,
                                                    onError = { errMsg ->
                                                        scope.launch { snackbarHostState.showTopMessage(errMsg) }
                                                    }
                                                )
                                            },
                                            reactStripMessageId = reactStripMessageId,
                                            onToggleReactStrip = { msg ->
                                                reactStripMessageId = if (reactStripMessageId == msg.id) null else msg.id
                                            },
                                            onDismissReactStrip = { reactStripMessageId = null },
                                            onLongPressMessage = { msg ->
                                                reactStripMessageId = null
                                                longPressMessageTarget = msg
                                            },
                                            onUnpinMessage = { viewModel.unpinMessage() },
                                            onTapMessage = { msg ->
                                                val p = participants.firstOrNull { it.userId == msg.senderId }
                                                actionTarget = ActionTarget(
                                                    userId = msg.senderId,
                                                    displayName = msg.senderName,
                                                    tier = p?.staffTierEnum() ?: msg.senderTierEnum(),
                                                    participant = p,
                                                    message = msg
                                                )
                                            },
                                            onTapAvatar = { senderUid ->
                                                if (senderUid.isNotBlank()) {
                                                    profilePeekUserId = senderUid
                                                }
                                            },
                                            onToggleReaction = { msg, emoji ->
                                                viewModel.toggleMessageReaction(msg, emoji)
                                            },
                                            onLongPressReaction = { emoji, uids ->
                                                reactionUsersTarget = emoji to uids
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (activeChatBoxVideoEntries.isNotEmpty()) {
                                            ChatBoxMultiCameraOverlay(
                                                entries = activeChatBoxVideoEntries,
                                                liveKitRoom = viewModel.liveKitManager.room,
                                                liveAmplitude = liveVoiceAmplitude,
                                                selfPreviewEntry = roomSelfPipEntry,
                                                onDoubleTapPopOut = { entry -> onPopOutFloatingVideo(entry.userId) },
                                                onDoubleTapPopOutBlock = { blockEntries -> popOutRoomFloatingBlockNow(blockEntries) },
                                                onFlipCamera = { viewModel.flipCamera() },
                                                onCloseCamera = onCloseSingleChatBoxVideo,
                                                onCloseAll = onCloseAllChatBoxVideos,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val roomVoiceNoteTargetKey = "room_vn_${activeRoom.id}"
                        com.example.ui.components.RegisterVolumeDownVoiceNoteWindowTarget(
                            targetKey = roomVoiceNoteTargetKey,
                            enabled = !isMicActive && !isCamActive && !isViewingRoomLiveVideo && !isCurrentlyInvisible && !isPttActive,
                            voiceNoteLabel = activeRoom.title.ifBlank { "room chat" },
                            onSendVoiceNote = { recorded ->
                                viewModel.sendVoiceNoteMessage(recorded, userProfile)
                            }
                        )

                        // Bottom Real-Time Chat Input + Voice/Video Stage Control Deck
                        RoomBottomDock(
                            room = activeRoom,
                            currentUserId = viewModel.currentUserId,
                            userProfile = userProfile,
                            staffCapabilities = staffCapabilities,
                            isCurrentlyInvisible = isCurrentlyInvisible,
                            messageInput = messageInput,
                            onMessageInputChange = {
                                messageInput = it.take(ChatMessage.maxMessageLengthFor(staffCapabilities.tier))
                            },
                            slowModeCountdown = slowModeCountdown,
                            isMicActive = isMicActive,
                            isCamActive = isCamActive,
                            isHandRaised = isHandRaised,
                            pushToTalkMode = pushToTalkMode,
                            liveAmplitude = liveVoiceAmplitude,
                            onSend = {
                                if (messageInput.isNotBlank()) {
                                    viewModel.sendChatMessage(messageInput, userProfile)
                                    messageInput = ""
                                }
                            },
                            onSendReaction = { emoji ->
                                viewModel.sendChatMessage(emoji, userProfile, isReaction = true)
                            },
                            onToggleMicMode = { viewModel.togglePushToTalkMode() },
                            onMicStateChange = { live -> requestOrSetMic(live) },
                            onToggleCamera = { requestOrToggleCamera() },
                            onToggleRaiseHand = { viewModel.toggleRaiseHand() }
                        )
                    }
                }
            }
        }
        }

        // Right-side slide-over Chatroom User List Drawer
        AnimatedVisibility(
            visible = showParticipants && room != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showParticipants = false }
                    )
                    .testTag("room_user_list_scrim")
            )
        }

        AnimatedVisibility(
            visible = showParticipants && room != null,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxSize()
        ) {
            val activeDrawerRoom = room
            if (activeDrawerRoom != null) {
                val viewerIsRoomMod = activeDrawerRoom.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier)
                val maxNameChars = remember(participants, viewModel.currentUserId) {
                    participants.maxOfOrNull { p ->
                        val label = if (p.userId == viewModel.currentUserId) "${p.displayName} (You)" else p.displayName
                        label.length
                    } ?: 10
                }
                val hasInviteButton = remember(participants, viewerIsRoomMod) {
                    viewerIsRoomMod && participants.any { !it.invisible && !it.onStage() && it.handRaised }
                }
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    val maxAllowed = (maxWidth * 0.92f).coerceAtLeast(216.dp)
                    val desiredDrawerWidth = (124 + (maxNameChars * 9.5f).toInt() + if (hasInviteButton) 86 else 0)
                        .dp
                        .coerceIn(216.dp, maxAllowed)
                    var roomDrawerDragX by remember { mutableFloatStateOf(0f) }
                    LaunchedEffect(showParticipants) {
                        if (showParticipants) roomDrawerDragX = 0f
                    }
                    Surface(
                        shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp,
                        shadowElevation = 14.dp,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(desiredDrawerWidth)
                            .offset { IntOffset(roomDrawerDragX.roundToInt(), 0) }
                            .pointerInput(showParticipants) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (roomDrawerDragX > 72.dp.toPx()) {
                                            roomDrawerDragX = 0f
                                            showParticipants = false
                                        } else {
                                            roomDrawerDragX = 0f
                                        }
                                    },
                                    onDragCancel = { roomDrawerDragX = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        roomDrawerDragX = (roomDrawerDragX + dragAmount).coerceAtLeast(0f)
                                    }
                                )
                            }
                            .testTag("room_user_list_right_drawer")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                        ParticipantsSheetContent(
                            room = activeDrawerRoom,
                            participants = participants,
                            currentUserId = viewModel.currentUserId,
                            staffCapabilities = staffCapabilities,
                            onSelectParticipant = { p ->
                                showParticipants = false
                                actionTarget = ActionTarget(p.userId, p.displayName, p.staffTierEnum(), p, null)
                            },
                            onLongPressParticipant = { p ->
                                if (p.userId != viewModel.currentUserId) {
                                    longPressParticipant = p
                                }
                            },
                            onApproveSpeaker = { p ->
                                viewModel.changeParticipantRole(
                                    p.userId,
                                    p.displayName,
                                    userProfile.displayName,
                                    ParticipantRole.SPEAKER
                                )
                            },
                            stuckParticipantIds = stuckParticipantIds,
                            isClearingStuckUsers = isClearingStuckUsers,
                            onClearStuckUsers = if (activeDrawerRoom.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier)) {
                                { viewModel.clearStuckUsers(actorName = userProfile.effectiveDisplayName()) }
                            } else null,
                            onClose = { showParticipants = false }
                        )
                        }
                    }
                }
            }
        }

        TopSnackbarOverlay(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showConfirmLeaveLiveRoomDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmLeaveLiveRoomDialog = false },
            icon = {
                Icon(
                    imageVector = if (isCamActive) Icons.Rounded.Videocam else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = LiveCoral
                )
            },
            title = {
                Text(
                    text = "You're live in this room",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val liveSummary = when {
                    isMicActive && isCamActive -> "Your microphone and camera are live right now."
                    isCamActive -> "Your camera is live right now."
                    else -> "Your microphone is live right now."
                }
                Text("$liveSummary Keep the room running in a top pill while browsing, or leave and end your stage session?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmLeaveLiveRoomDialog = false
                        viewModel.minimizeRoomToBackground(onExitRoom)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("room_minimize_live_button")
                ) {
                    Text("Minimize", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { showConfirmLeaveLiveRoomDialog = false },
                        modifier = Modifier.testTag("room_stay_live_button")
                    ) {
                        Text("Stay")
                    }
                    TextButton(
                        onClick = {
                            showConfirmLeaveLiveRoomDialog = false
                            viewModel.leaveRoomAndExit(onExitRoom)
                        },
                        modifier = Modifier.testTag("room_confirm_leave_live_button")
                    ) {
                        Text("Leave", color = LiveCoral, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }

    if (showEditRoomDialog && room != null) {
        EditRoomNameDialog(
            room = room,
            onSave = { newTitle, newTopic ->
                viewModel.editRoomDetails(userProfile.displayName, newTitle, newTopic)
            },
            onDeleteName = { topic ->
                viewModel.editRoomDetails(userProfile.displayName, "", topic)
            },
            onDismiss = { showEditRoomDialog = false }
        )
    }

    if (showModCenter && room != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val vox = com.example.ui.theme.VoxTheme.colors
        val popup = com.example.ui.theme.VoxTheme.popupStyle
        ModalBottomSheet(
            onDismissRequest = { showModCenter = false },
            sheetState = sheetState,
            shape = popup.sheetShape,
            containerColor = popup.surfaceColor(vox)
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            ModerationCenterSheetContent(
                room = room,
                currentUserId = viewModel.currentUserId,
                staffCapabilities = staffCapabilities,
                modLogs = if (canModerateRoomForPurge) modLogs else emptyList(),
                onUpdateSettings = { autoMod, strict, links, locked, stageLocked, slow, video, words, actionType, reason ->
                    viewModel.updateSafetySettings(
                        actorName = userProfile.displayName,
                        autoModEnabled = autoMod,
                        autoModBlockMode = strict,
                        linksBlocked = links,
                        roomLocked = locked,
                        stageMicLocked = stageLocked,
                        slowModeSeconds = slow,
                        videoEnabled = video,
                        blockedWords = words,
                        actionType = actionType,
                        reason = reason
                    )
                },
                onOpenEditRoom = {
                    showModCenter = false
                    showEditRoomDialog = true
                },
                onUnmuteUser = { uid ->
                    val actorDisplay = userProfile.effectiveDisplayName()
                    viewModel.toggleMuteParticipant(uid, "User", actorDisplay, mute = false)
                },
                onUnbanUser = { uid ->
                    val actorDisplay = userProfile.effectiveDisplayName()
                    viewModel.unbanUser(uid, actorDisplay)
                },
                onRemoveBounce = { uid, name ->
                    val actorDisplay = userProfile.effectiveDisplayName()
                    viewModel.removeBounce(uid, name, actorDisplay)
                },
                onBanBouncedUser = { uid, name ->
                    val actorDisplay = userProfile.effectiveDisplayName()
                    viewModel.kickOrBanUser(
                        targetUserId = uid,
                        targetName = name,
                        actorName = actorDisplay,
                        ban = true,
                        reason = "Banned from room by $actorDisplay"
                    )
                },
                onUpdateRoomPinLock = { pinLocked, pinCode ->
                    viewModel.updateRoomPinLock(pinLocked, pinCode, userProfile.effectiveDisplayName())
                },
                isClearingStuckUsers = isClearingStuckUsers,
                onClearStuckUsers = if (canModerateRoomForPurge) {
                    { viewModel.clearStuckUsers(actorName = userProfile.effectiveDisplayName()) }
                } else null,
                onCloseRoom = {
                    showModCenter = false
                    viewModel.closeRoomAsHostOrAdmin(userProfile.effectiveDisplayName(), onExitRoom)
                }
            )
        }
    }

    // Participants list is now rendered as a right-side slide-over drawer inside the root Box above.

    val lpParticipant = longPressParticipant
    if (lpParticipant != null && room != null) {
        val targetUid = lpParticipant.userId
        val targetTier = lpParticipant.staffTierEnum()
        val targetDirEntry = remember(directoryEntries, targetUid) {
            directoryEntries.firstOrNull { it.userId == targetUid }
        }
        val targetFriendship = remember(friendships, targetUid, viewModel.currentUserId) {
            friendships.firstOrNull { it.otherUserId(viewModel.currentUserId) == targetUid }
        }
        val actorDisplay = userProfile.effectiveDisplayName()
        val isSelfTarget = targetUid == viewModel.currentUserId
        val isMod = room.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier)
        val canBan = room.canBanInRoom(viewModel.currentUserId, staffCapabilities.tier)
        val canManageCoAdmins = room.canManageCoAdmins(viewModel.currentUserId, staffCapabilities.tier)
        val targetIsHost = targetUid == room.hostId
        val targetIsCoAdmin = room.isCoAdmin(targetUid)
        val targetIsMuted = room.mutedUserIds.contains(targetUid) || lpParticipant.mutedByMod
        val canModerateTarget = isMod &&
            !isSelfTarget &&
            targetTier != StaffTier.ADMIN &&
            (!targetTier.isStaff() || staffCapabilities.isAdmin) &&
            (!targetIsHost || staffCapabilities.isStaff)
        val roleSubtitle = when {
            targetTier == StaffTier.ADMIN -> "App Owner Administrator"
            targetTier == StaffTier.SUPPORT -> "Support Staff"
            targetIsHost -> "Room Administrator"
            targetIsCoAdmin -> "Room Co-Admin"
            else -> lpParticipant.roleEnum().label
        }

        UserListLongPressMenuDialog(
            targetUserId = targetUid,
            targetDisplayName = lpParticipant.displayName,
            targetColorHex = lpParticipant.avatarColorHex,
            targetPhotoBase64 = targetDirEntry?.photoBase64.orEmpty(),
            targetTier = targetTier,
            targetRoleSubtitle = roleSubtitle,
            lastSeenLabel = targetDirEntry?.lastSeenText(viewerIsStaff = staffCapabilities.isStaff),
            isTargetRoomLeader = targetIsHost || targetIsCoAdmin,
            currentUserId = viewModel.currentUserId,
            friendship = targetFriendship,
            onAddFriend = {
                val entry = targetDirEntry ?: DirectoryEntry(
                    userId = targetUid,
                    displayName = lpParticipant.displayName,
                    avatarColorHex = lpParticipant.avatarColorHex,
                    staffTier = targetTier.name
                )
                onSendFriendRequest(entry)
            },
            onAcceptFriendRequest = { friendship ->
                onAcceptFriendRequest(friendship)
            },
            onPrivateMessage = {
                showParticipants = false
                viewModel.minimizeRoomToBackground {
                    onOpenPrivateMessage(
                        targetUid,
                        lpParticipant.displayName,
                        lpParticipant.avatarColorHex,
                        targetTier
                    )
                }
            },
            onViewProfile = {
                showParticipants = false
                profilePeekUserId = targetUid
            },
            isTargetMuted = targetIsMuted,
            isTargetRoomAdmin = targetIsCoAdmin,
            modSectionTitle = "Admin, Staff & Room Admin Controls",
            banActionLabel = "Ban from Room",
            makeRoomAdminLabel = "Make Room Admin",
            removeRoomAdminLabel = "Remove Room Admin",
            openReportCount = openSafetyReportsByUserId[targetUid]?.size ?: 0,
            onViewReport = if (staffCapabilities.isStaff) {
                { viewReportTarget = targetUid to lpParticipant.displayName }
            } else null,
            onSendWarning = if (staffCapabilities.isStaff && !isSelfTarget) {
                { warningTarget = targetUid to lpParticipant.displayName }
            } else null,
            onMuteToggle = if (canModerateTarget) {
                { mute ->
                    viewModel.toggleMuteParticipant(
                        targetUserId = targetUid,
                        targetName = lpParticipant.displayName,
                        actorName = actorDisplay,
                        mute = mute
                    )
                }
            } else null,
            onBounce = if (canModerateTarget) {
                {
                    viewModel.bounceUser(
                        targetUserId = targetUid,
                        targetName = lpParticipant.displayName,
                        actorName = actorDisplay,
                        reason = "Bounced by $actorDisplay"
                    )
                }
            } else null,
            onBan = if (canModerateTarget && canBan && (!targetIsHost || staffCapabilities.isAdmin)) {
                {
                    viewModel.kickOrBanUser(
                        targetUserId = targetUid,
                        targetName = lpParticipant.displayName,
                        actorName = actorDisplay,
                        ban = true,
                        reason = "Banned by $actorDisplay"
                    )
                }
            } else null,
            onToggleRoomAdmin = if (canModerateTarget && canManageCoAdmins && !targetIsHost && !targetTier.isStaff()) {
                {
                    viewModel.changeParticipantRole(
                        targetUserId = targetUid,
                        targetName = lpParticipant.displayName,
                        actorName = actorDisplay,
                        newRole = if (targetIsCoAdmin) ParticipantRole.SPEAKER else ParticipantRole.MODERATOR
                    )
                }
            } else null,
            isTargetBlocked = userProfile.blockedUserIds.contains(targetUid),
            onBlockToggle = if (!isSelfTarget && targetTier != StaffTier.ADMIN) {
                {
                    val currentlyBlocked = userProfile.blockedUserIds.contains(targetUid)
                    if (currentlyBlocked) {
                        viewModel.unblockUser(
                            targetUserId = targetUid,
                            targetName = lpParticipant.displayName,
                            currentBlocked = userProfile.blockedUserIds
                        )
                    } else {
                        viewModel.blockUser(
                            targetUserId = targetUid,
                            targetName = lpParticipant.displayName,
                            currentBlocked = userProfile.blockedUserIds
                        )
                    }
                }
            } else null,
            onReportUser = if (!isSelfTarget && !staffCapabilities.isStaff) {
                {
                    showParticipants = false
                    reportTarget = ActionTarget(
                        userId = targetUid,
                        displayName = lpParticipant.displayName,
                        tier = targetTier,
                        participant = lpParticipant,
                        message = null
                    )
                }
            } else null,
            hasExternalSubWindowOpen = viewReportTarget != null || warningTarget != null,
            onDismiss = { longPressParticipant = null }
        )
    }

    val currentTarget = actionTarget
    if (currentTarget != null && room != null) {
        val vox = com.example.ui.theme.VoxTheme.colors
        val popup = com.example.ui.theme.VoxTheme.popupStyle
        ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            shape = popup.sheetShape,
            containerColor = popup.surfaceColor(vox)
        ) {
            com.example.ui.components.VoxLayoutTopAccentStrip()
            val actorDisplay = userProfile.effectiveDisplayName()
            UserModerationActionSheet(
                room = room,
                currentUserId = viewModel.currentUserId,
                staffCapabilities = staffCapabilities,
                targetUserId = currentTarget.userId,
                targetName = currentTarget.displayName,
                targetTier = currentTarget.tier,
                targetParticipant = currentTarget.participant,
                selectedMessage = currentTarget.message,
                onMuteToggle = { mute ->
                    viewModel.toggleMuteParticipant(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        actorName = actorDisplay,
                        mute = mute
                    )
                },
                onChangeRole = { newRole ->
                    viewModel.changeParticipantRole(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        actorName = actorDisplay,
                        newRole = newRole
                    )
                },
                onBounce = {
                    viewModel.bounceUser(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        actorName = actorDisplay,
                        reason = "Bounced by $actorDisplay"
                    )
                },
                onKick = {
                    viewModel.kickOrBanUser(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        actorName = actorDisplay,
                        ban = false,
                        reason = "Kicked by $actorDisplay"
                    )
                },
                onBan = {
                    viewModel.kickOrBanUser(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        actorName = actorDisplay,
                        ban = true,
                        reason = "Banned by $actorDisplay"
                    )
                },
                onSuspend = { suspendTarget = currentTarget },
                onRequestSupportSuspension = { supportSuspensionTarget = currentTarget },
                onSendAlert = { if (staffCapabilities.isAdmin) alertTarget = currentTarget },
                openReportCount = openSafetyReportsByUserId[currentTarget.userId]?.size ?: 0,
                onViewReport = if (staffCapabilities.isStaff) {
                    { viewReportTarget = currentTarget.userId to currentTarget.displayName }
                } else null,
                onSendWarning = if (staffCapabilities.isStaff && currentTarget.userId != viewModel.currentUserId) {
                    { warningTarget = currentTarget.userId to currentTarget.displayName }
                } else null,
                onSetStaffTier = { nextTier ->
                    viewModel.setStaffTierInRoom(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        tier = nextTier,
                        canEnterInvisible = nextTier == StaffTier.ADMIN,
                        adminName = userProfile.displayName
                    )
                },
                onEditUserAdmin = {
                    viewModel.fetchTargetUserProfile(currentTarget.userId) { loaded ->
                        if (loaded != null) {
                            editUserProfileTarget = loaded
                        }
                    }
                },
                onSendToRoom = if (staffCapabilities.isAdmin) {
                    { transferTarget = currentTarget }
                } else null,
                onRedactMessage = {
                    currentTarget.message?.let { msg ->
                        viewModel.redactMessage(msg, userProfile.displayName)
                    }
                },
                onReport = { reportTarget = currentTarget },
                isTargetBlocked = userProfile.blockedUserIds.contains(currentTarget.userId),
                onBlockUser = {
                    viewModel.blockUser(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        currentBlocked = userProfile.blockedUserIds
                    )
                },
                onUnblockUser = {
                    viewModel.unblockUser(
                        targetUserId = currentTarget.userId,
                        targetName = currentTarget.displayName,
                        currentBlocked = userProfile.blockedUserIds
                    )
                },
                onForceReleaseMic = if (room.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier) && currentTarget.userId != viewModel.currentUserId && (currentTarget.tier != StaffTier.ADMIN || staffCapabilities.isAdmin)) {
                    {
                        viewModel.forceReleaseStageMic(
                            actorName = actorDisplay,
                            targetUserId = currentTarget.userId,
                            targetName = currentTarget.displayName
                        )
                    }
                } else null,
                isTargetStuck = currentTarget.userId in stuckParticipantIds,
                onClearStuckSession = if (currentTarget.participant != null && room.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier) && currentTarget.userId != viewModel.currentUserId) {
                    {
                        viewModel.clearSingleStuckUser(
                            targetUserId = currentTarget.userId,
                            targetName = currentTarget.displayName,
                            actorName = actorDisplay
                        )
                    }
                } else null,
                onDismiss = { actionTarget = null }
            )
        }
    }

    reactionUsersTarget?.let { (emoji, uids) ->
        val directoryByUid = remember(directoryEntries) { directoryEntries.associateBy { it.userId } }
        val participantsByUid = remember(participants) { participants.associateBy { it.userId } }
        val roomMessages = (messagesState as? UiState.Success)?.data.orEmpty()
        val messageNamesByUid = remember(roomMessages) {
            roomMessages.associate { it.senderId to it.senderName }.filterValues { it.isNotBlank() }
        }
        val reactors = remember(emoji, uids, directoryByUid, participantsByUid, messageNamesByUid, userProfile) {
            resolveReactionReactors(
                userIds = uids,
                currentUserId = viewModel.currentUserId,
                myProfile = userProfile,
                myStaffTier = staffCapabilities.tier,
                directoryByUid = directoryByUid,
                participantsByUid = participantsByUid,
                fallbackNamesByUid = messageNamesByUid
            )
        }
        ReactionUsersDialog(
            emoji = emoji,
            reactors = reactors,
            currentUserId = viewModel.currentUserId,
            onDismiss = { reactionUsersTarget = null },
            onOpenUserProfile = { uid ->
                reactionUsersTarget = null
                profilePeekUserId = uid
            }
        )
    }

    profilePeekUserId?.let { peekUid ->
        val peekDir = remember(directoryEntries, peekUid) {
            directoryEntries.firstOrNull { it.userId == peekUid }
        }
        val peekParticipant = remember(participants, peekUid) {
            participants.firstOrNull { it.userId == peekUid }
        }
        val peekFriendship = remember(friendships, peekUid, viewModel.currentUserId) {
            friendships.firstOrNull { it.otherUserId(viewModel.currentUserId) == peekUid }
        }
        val resolvedName = peekDir?.effectiveDisplayName()?.ifBlank { null }
            ?: peekParticipant?.displayName?.ifBlank { null }
            ?: if (peekUid == viewModel.currentUserId) userProfile.effectiveDisplayName() else "Member"
        val resolvedColor = peekDir?.avatarColorHex?.ifBlank { null }
            ?: peekParticipant?.avatarColorHex?.ifBlank { null }
            ?: "#0088FF"
        val resolvedPhoto = peekDir?.photoBase64?.ifBlank { null }
            ?: if (peekUid == viewModel.currentUserId) userProfile.photoBase64 else ""
        val resolvedTier = peekDir?.tierEnum() ?: peekParticipant?.staffTierEnum() ?: StaffTier.USER
        val isHost = room?.hostId == peekUid
        val isCoAdmin = room?.isCoAdmin(peekUid) == true
        val peekRoleSubtitle = when {
            resolvedTier == StaffTier.ADMIN -> "App Owner Administrator"
            resolvedTier == StaffTier.SUPPORT -> "Support Staff"
            isHost -> "Room Administrator"
            isCoAdmin -> "Room Co-Admin"
            peekParticipant != null -> peekParticipant.roleEnum().label
            else -> ""
        }
        ProfilePeekBottomSheet(
            targetUserId = peekUid,
            directoryEntry = peekDir,
            fallbackDisplayName = resolvedName,
            fallbackColorHex = resolvedColor,
            fallbackPhotoBase64 = resolvedPhoto,
            fallbackTier = resolvedTier,
            roleSubtitle = peekRoleSubtitle,
            isRoomLeader = isHost || isCoAdmin,
            currentUserId = viewModel.currentUserId,
            isViewerStaff = staffCapabilities.isStaff,
            friendship = peekFriendship,
            activeStories = activeStories,
            recentPosts = recentPosts,
            onLoadRecentPosts = onLoadUserRecentPosts,
            onOpenPost = onOpenPost,
            showMessageButton = peekUid != viewModel.currentUserId,
            onWatchStory = { group ->
                profilePeekUserId = null
                peekStoryGroup = group
            },
            onAddFriend = onSendFriendRequest,
            onAcceptFriendRequest = onAcceptFriendRequest,
            onMessageUser = if (peekUid != viewModel.currentUserId) {
                {
                    viewModel.minimizeRoomToBackground {
                        onOpenPrivateMessage(peekUid, resolvedName, resolvedColor, resolvedTier)
                    }
                }
            } else null,
            onOpenFullProfile = {
                viewModel.minimizeRoomToBackground {
                    onOpenUserProfile(peekUid)
                }
            },
            onOpenStaffAdminMenu = if (staffCapabilities.isStaff && peekUid != viewModel.currentUserId && peekParticipant != null) {
                {
                    longPressParticipant = peekParticipant
                }
            } else null,
            onDismiss = { profilePeekUserId = null }
        )
    }

    peekStoryGroup?.let { group ->
        FullScreenStoryViewerDialog(
            storyGroups = listOf(group),
            initialGroupIndex = 0,
            currentUserId = viewModel.currentUserId,
            isAdmin = staffCapabilities.isAdmin,
            onReactToStory = onReactToStory,
            onDeleteStory = onDeleteStory,
            onMessageAuthor = { uid, name, color, tier ->
                peekStoryGroup = null
                viewModel.minimizeRoomToBackground {
                    onOpenPrivateMessage(uid, name, color, tier)
                }
            },
            onOpenAuthorProfile = { uid ->
                peekStoryGroup = null
                profilePeekUserId = uid
            },
            onDismiss = { peekStoryGroup = null },
            onLoadStoryVideoChunks = onLoadStoryVideoChunks,
            onLikeStory = onLikeStory,
            onObserveStoryComments = onObserveStoryComments,
            onAddStoryComment = onAddStoryComment,
            onReplyStoryComment = onReplyStoryComment,
            onToggleStoryCommentReaction = onToggleStoryCommentReaction,
            onEditStoryComment = onEditStoryComment,
            onDeleteStoryComment = onDeleteStoryComment,
            onReportContent = onReportStoryContent,
            sourceScreen = "room",
            onQuickReplyToStory = onQuickReplyToStoryAuthor
        )
    }

    if (showPttConflictDialog) {
        AlertDialog(
            onDismissRequest = {
                viewModel.setRoomAudioMutedForPtt(true)
                showPttConflictDialog = false
            },
            modifier = Modifier.testTag("room_ptt_conflict_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = "Push-to-Talk active",
                    tint = ModAmber
                )
            },
            title = {
                Text(
                    text = "Push-to-Talk Is Active",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "You have an active Push-to-Talk session (${pttPeerName.ifBlank { "Private Chat" }}). " +
                        "You cannot hear chat room audio while PTT is open. " +
                        "End your PTT session to disconnect your DM Push-to-Talk connections and notify your DM chat, or keep PTT open with no room audio."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LivePttSessionManager.endPttSessionAndDisableInThread(
                            context = context,
                            threadId = pttActiveThreadId,
                            disconnectAllDmThreads = true,
                            notifyDmUsers = true,
                            senderDisplayNameOverride = userProfile.effectiveDisplayName(),
                            senderTierOverride = userProfile.displayedStaffTier(staffCapabilities.tier)
                        )
                        viewModel.setRoomAudioMutedForPtt(false)
                        showPttConflictDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("room_ptt_conflict_close_ptt_button")
                ) {
                    Text(
                        text = "Yes, End PTT & Hear Room",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.setRoomAudioMutedForPtt(true)
                        showPttConflictDialog = false
                    },
                    modifier = Modifier.testTag("room_ptt_conflict_keep_ptt_button")
                ) {
                    Text(
                        text = "No, Keep PTT",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }

    if (showPttBroadcastVideoDialog) {
        AlertDialog(
            onDismissRequest = { showPttBroadcastVideoDialog = false },
            modifier = Modifier.testTag("room_ptt_video_broadcast_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Broadcast video while PTT Live is active",
                    tint = ModAmber
                )
            },
            title = {
                Text(
                    text = "End PTT Live to Broadcast?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "You're currently on PTT Live (${pttPeerName.ifBlank { "Private Chat" }}). " +
                        "End PTT Live to broadcast video with room audio, or keep PTT Live active and broadcast your video without audio in your video stream."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPttBroadcastVideoDialog = false
                        LivePttSessionManager.endPttSessionAndDisableInThread(
                            context = context,
                            threadId = pttActiveThreadId,
                            disconnectAllDmThreads = true,
                            notifyDmUsers = true,
                            senderDisplayNameOverride = userProfile.effectiveDisplayName(),
                            senderTierOverride = userProfile.displayedStaffTier(staffCapabilities.tier)
                        )
                        viewModel.setRoomAudioMutedForPtt(false)
                        startRoomCameraNow(keepPttVideoOnly = false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("room_ptt_broadcast_end_ptt_button")
                ) {
                    Text("End PTT & Broadcast", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPttBroadcastVideoDialog = false
                        startRoomCameraNow(keepPttVideoOnly = true)
                    },
                    modifier = Modifier.testTag("room_ptt_broadcast_keep_ptt_button")
                ) {
                    Text("Keep PTT (Video Only)", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    pendingPttViewVideoTarget?.let { (targetUid, targetName, popOutFloating) ->
        AlertDialog(
            onDismissRequest = { pendingPttViewVideoTarget = null },
            modifier = Modifier.testTag("room_ptt_view_video_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Watch video while PTT Live is active",
                    tint = ModAmber
                )
            },
            title = {
                Text(
                    text = "End PTT Live to Watch Video?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "You're currently on PTT Live (${pttPeerName.ifBlank { "Private Chat" }}). " +
                        "Would you like to end PTT Live, or keep PTT Live active while watching $targetName's video? " +
                        "If you keep PTT active, you will still hear $targetName's video audio."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPttViewVideoTarget = null
                        LivePttSessionManager.endPttSessionAndDisableInThread(
                            context = context,
                            threadId = pttActiveThreadId,
                            disconnectAllDmThreads = true,
                            notifyDmUsers = true,
                            senderDisplayNameOverride = userProfile.effectiveDisplayName(),
                            senderTierOverride = userProfile.displayedStaffTier(staffCapabilities.tier)
                        )
                        viewModel.setRoomAudioMutedForPtt(false)
                        if (popOutFloating) popOutRoomFloatingVideoNow(targetUid) else openRoomMiniVideoNow(targetUid)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("room_ptt_view_end_ptt_button")
                ) {
                    Text("End PTT", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingPttViewVideoTarget = null
                        viewModel.setRoomAudioMutedForPtt(false)
                        if (popOutFloating) popOutRoomFloatingVideoNow(targetUid) else openRoomMiniVideoNow(targetUid)
                        scope.launch {
                            snackbarHostState.showTopMessage("PTT Live stays active — you can also hear $targetName's video audio.")
                        }
                    },
                    modifier = Modifier.testTag("room_ptt_view_keep_ptt_button")
                ) {
                    Text("Keep PTT & Watch", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    transferTarget?.let { target ->
        SendUserToRoomDialog(
            targetName = target.displayName,
            availableRooms = availableRooms,
            currentRoomId = viewModel.roomId,
            onSendToRoom = { destinationRoom, reason ->
                onSendUserToRoom(
                    target.userId,
                    target.displayName,
                    destinationRoom,
                    viewModel.roomId,
                    reason
                )
                transferTarget = null
            },
            onDismiss = { transferTarget = null }
        )
    }

    longPressMessageTarget?.let { targetMsg ->
        val activeRoomNow = room
        val shareableText = when {
            targetMsg.text.isNotBlank() -> targetMsg.text.trim()
            targetMsg.hasVoiceNote() -> "Voice clip (${formatVoiceDuration(targetMsg.audioDurationSec)}) from ${targetMsg.senderName}"
            else -> "Room message"
        }
        val isOwnMessage = targetMsg.senderId == viewModel.currentUserId
        val isPinnedTarget = activeRoomNow?.pinnedMessageId == targetMsg.id

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { longPressMessageTarget = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            com.example.ui.components.EnableVolumeDownPttInDialog()
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .widthIn(max = 264.dp)
                    .testTag("room_message_options_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${targetMsg.senderName}: \"${shareableText.take(100)}\"",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 2.dp, end = 4.dp)
                        )
                        IconButton(
                            onClick = { longPressMessageTarget = null },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("room_message_options_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close message options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Button(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(shareableText))
                                longPressMessageTarget = null
                                scope.launch { snackbarHostState.showTopMessage("Message copied") }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("room_copy_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy message",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Copy",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = {
                                longPressMessageTarget = null
                                runCatching {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareableText)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share message"))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("room_share_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share message",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }

                    val canEditOwnRoomMsg = isOwnMessage && targetMsg.messageTypeEnum() == MessageType.TEXT && !targetMsg.deletedByMod
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Button(
                            onClick = {
                                longPressMessageTarget = null
                                if (isPinnedTarget) {
                                    viewModel.unpinMessage()
                                } else {
                                    viewModel.pinMessage(targetMsg, userProfile.effectiveDisplayName())
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("room_pin_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (isPinnedTarget) "Unpin message" else "Pin message",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isPinnedTarget) "Unpin" else "Pin",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        if (canEditOwnRoomMsg) {
                            Button(
                                onClick = {
                                    longPressMessageTarget = null
                                    editingMessageTarget = targetMsg
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("room_edit_own_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit my message",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        } else if (!isOwnMessage) {
                            Button(
                                onClick = {
                                    longPressMessageTarget = null
                                    val p = participants.firstOrNull { it.userId == targetMsg.senderId }
                                    reportTarget = ActionTarget(
                                        userId = targetMsg.senderId,
                                        displayName = targetMsg.senderName,
                                        tier = p?.staffTierEnum() ?: targetMsg.senderTierEnum(),
                                        participant = p,
                                        message = targetMsg
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiveCoral.copy(alpha = 0.14f),
                                    contentColor = LiveCoral
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("room_report_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = "Report message",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Report",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (isOwnMessage) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Button(
                                onClick = {
                                    longPressMessageTarget = null
                                    viewModel.deleteOwnMessage(targetMsg)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiveCoral.copy(alpha = 0.14f),
                                    contentColor = LiveCoral
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("room_delete_own_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete my message",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Delete",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = {
                                    longPressMessageTarget = null
                                    val p = participants.firstOrNull { it.userId == targetMsg.senderId }
                                    reportTarget = ActionTarget(
                                        userId = targetMsg.senderId,
                                        displayName = targetMsg.senderName,
                                        tier = p?.staffTierEnum() ?: targetMsg.senderTierEnum(),
                                        participant = p,
                                        message = targetMsg
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ModAmber.copy(alpha = 0.14f),
                                    contentColor = ModAmber
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("room_report_own_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = "Report message",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Report",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        if (room?.hasModPrivileges(viewModel.currentUserId, staffCapabilities.tier) == true) {
                            Button(
                                onClick = {
                                    longPressMessageTarget = null
                                    viewModel.redactMessage(targetMsg, userProfile.effectiveDisplayName())
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ModAmber.copy(alpha = 0.16f),
                                    contentColor = ModAmber
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("room_mod_redact_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Gavel,
                                    contentDescription = "Remove message as moderator",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Remove (Mod)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                longPressMessageTarget = null
                                val p = participants.firstOrNull { it.userId == targetMsg.senderId }
                                actionTarget = ActionTarget(
                                    userId = targetMsg.senderId,
                                    displayName = targetMsg.senderName,
                                    tier = p?.staffTierEnum() ?: targetMsg.senderTierEnum(),
                                    participant = p,
                                    message = targetMsg
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("room_user_options_from_msg_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ManageAccounts,
                                contentDescription = "User profile and moderation options",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "User (${targetMsg.senderName})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    editingMessageTarget?.let { editMsg ->
        var editDraft by remember(editMsg.id) { mutableStateOf(editMsg.text) }
        var isSavingEdit by remember(editMsg.id) { mutableStateOf(false) }
        val maxLen = ChatMessage.maxMessageLengthFor(staffCapabilities.tier)

        AlertDialog(
            onDismissRequest = { if (!isSavingEdit) editingMessageTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Edit Message",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it.take(maxLen) },
                    label = { Text("Message") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_edit_message_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSavingEdit = true
                        viewModel.editOwnMessage(editMsg, editDraft) {
                            isSavingEdit = false
                            editingMessageTarget = null
                        }
                    },
                    enabled = editDraft.trim().isNotEmpty() && !isSavingEdit,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("room_save_edit_message_button")
                ) {
                    Text(if (isSavingEdit) "Saving…" else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingMessageTarget = null },
                    enabled = !isSavingEdit
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    reportTarget?.let { target ->
        ReportSafetyDialog(
            targetName = target.displayName,
            onDismiss = { reportTarget = null },
            onSubmit = { category, details ->
                val reportedMsgText = target.message?.text?.trim().orEmpty()
                val enrichedDetails = if (reportedMsgText.isNotBlank()) {
                    "[Reported message: \"${reportedMsgText.take(140)}\"] ${details.trim()}".trim()
                } else {
                    details
                }
                viewModel.submitReport(
                    reporterName = userProfile.displayName,
                    targetUserId = target.userId,
                    targetName = target.displayName,
                    category = category,
                    details = enrichedDetails
                )
                reportTarget = null
            }
        )
    }

    suspendTarget?.let { target ->
        SuspendUserDialog(
            targetName = target.displayName,
            onSuspend = { minutes, reason ->
                viewModel.suspendUser(
                    targetUserId = target.userId,
                    targetName = target.displayName,
                    actorName = userProfile.displayName,
                    durationMinutes = minutes,
                    reason = reason
                )
            },
            onDismiss = { suspendTarget = null }
        )
    }

    supportSuspensionTarget?.let { target ->
        RequestSuspensionDialog(
            targetName = target.displayName,
            onSubmit = { reason ->
                viewModel.requestSupportSuspension(
                    targetUserId = target.userId,
                    targetName = target.displayName,
                    actorName = userProfile.displayName,
                    reason = reason
                )
                supportSuspensionTarget = null
            },
            onDismiss = { supportSuspensionTarget = null }
        )
    }

    if (staffCapabilities.isAdmin) {
        alertTarget?.let { target ->
            SendOrEditAlertDialog(
                existingAlert = null,
                targetName = target.displayName,
                onSave = { title, message, severity, _ ->
                    viewModel.sendAlertToUser(
                        targetUserId = target.userId,
                        targetName = target.displayName,
                        senderName = userProfile.displayName,
                        title = title,
                        message = message,
                        severity = severity
                    )
                },
                onDismiss = { alertTarget = null }
            )
        }
    }

    viewReportTarget?.let { (targetUid, targetName) ->
        StaffUserReportsDialog(
            targetName = targetName,
            reports = openSafetyReportsByUserId[targetUid].orEmpty(),
            onDismiss = { viewReportTarget = null }
        )
    }

    warningTarget?.let { (targetUid, targetName) ->
        StaffSendWarningDialog(
            targetName = targetName,
            onSendWarning = { warningMessage ->
                viewModel.sendAlertToUser(
                    targetUserId = targetUid,
                    targetName = targetName,
                    senderName = userProfile.effectiveDisplayName(),
                    title = "Official Staff Warning",
                    message = warningMessage,
                    severity = AlertSeverity.WARNING
                )
            },
            onDismiss = { warningTarget = null }
        )
    }

    editUserProfileTarget?.let { loadedProfile ->
        EditUserAdminDialog(
            profile = loadedProfile,
            onSave = { displayName, handle, bio, globallyBanned, disableCreateRoom, disableEnterRoom, disableMic, disableVideo, suspendedUntilMillis, suspensionReason, pointsBalance, proLifetime, disableMessaging, perkEdits ->
                viewModel.adminEditUserInRoom(
                    targetUserId = loadedProfile.userId,
                    displayName = displayName,
                    handle = handle,
                    bio = bio,
                    globallyBanned = globallyBanned,
                    disableCreateRoom = disableCreateRoom,
                    disableEnterRoom = disableEnterRoom,
                    disableMic = disableMic,
                    disableVideo = disableVideo,
                    suspendedUntilMillis = suspendedUntilMillis,
                    suspensionReason = suspensionReason,
                    actorName = userProfile.displayName,
                    pointsBalance = pointsBalance,
                    proLifetime = proLifetime,
                    disableMessaging = disableMessaging,
                    perkEdits = perkEdits
                )
            },
            onDismiss = { editUserProfileTarget = null }
        )
    }
}

@Composable
private fun RoomTopBar(
    room: ChatRoom,
    participantCount: Int,
    isMod: Boolean,
    canEditRoom: Boolean,
    hasStatusDropdown: Boolean,
    isStatusDropdownExpanded: Boolean,
    statusIndicatorColor: Color?,
    activeRoomManager: com.example.media.LiveKitRoomManager?,
    onAudioRouteSwitched: (com.example.media.AudioOutputRoute) -> Unit,
    onToggleStatusDropdown: () -> Unit,
    onBack: () -> Unit,
    onMinimizeRoom: () -> Unit,
    onEditRoomName: () -> Unit,
    onOpenParticipants: () -> Unit,
    onOpenModCenter: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(width = 38.dp, height = 44.dp)
                    .testTag("leave_room_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Leave room",
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(LiveCoral)
                    )
                    Text(
                        text = room.displayTitle(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = room.categoryEnum().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (room.pinLocked) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ModAmber.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pin,
                                    contentDescription = "PIN locked room",
                                    tint = ModAmber,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "PIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ModAmber,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (room.roomLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Room locked",
                            tint = LiveCoral,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    if (room.stageMicLocked) {
                        Text(
                            text = "· Mics Locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveCoral,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onMinimizeRoom,
                modifier = Modifier
                    .size(width = 34.dp, height = 44.dp)
                    .testTag("room_topbar_minimize_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = "Minimize room to floating pill",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }

            if (canEditRoom) {
                IconButton(
                    onClick = onEditRoomName,
                    modifier = Modifier
                        .size(width = 34.dp, height = 44.dp)
                        .testTag("room_topbar_edit_name")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Change or delete room name",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (hasStatusDropdown) {
                IconButton(
                    onClick = onToggleStatusDropdown,
                    modifier = Modifier
                        .size(width = 34.dp, height = 44.dp)
                        .testTag("room_topbar_status_dropdown_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = if (isStatusDropdownExpanded) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isStatusDropdownExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = if (isStatusDropdownExpanded) {
                                        "Hide PTT and invisible status"
                                    } else {
                                        "Show PTT and invisible status"
                                    },
                                    tint = if (isStatusDropdownExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (!isStatusDropdownExpanded && statusIndicatorColor != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusIndicatorColor)
                            )
                        }
                    }
                }
            }

            com.example.ui.components.AudioOutputSwitcherButton(
                testTag = "room_topbar_audio_output_button",
                isAudioSessionActive = true,
                circleSize = 28.dp,
                touchWidth = 34.dp,
                iconSize = 16.dp,
                activeRoomManager = activeRoomManager,
                onRouteSwitched = onAudioRouteSwitched
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .clickable(onClick = onOpenParticipants)
                    .testTag("participants_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Participants",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "$participantCount",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            IconButton(
                onClick = onOpenModCenter,
                modifier = Modifier
                    .size(width = 36.dp, height = 44.dp)
                    .testTag("moderation_shield_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Moderation controls",
                    tint = if (isMod) SafetyEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StageSection(
    room: ChatRoom,
    liveKitRoom: Room,
    videoStreamEntries: List<RoomVideoStreamEntry>,
    viewedCameraUserIds: List<String>,
    floatingCameraUserIds: Set<String>,
    participants: List<RoomParticipant>,
    currentUserId: String,
    isCamActive: Boolean,
    isMicActive: Boolean,
    liveAmplitude: Float,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMiniVideoUser: (String) -> Unit,
    onPopOutFloatingVideo: (String) -> Unit,
    onCloseMiniVideo: () -> Unit,
    onFlipCamera: () -> Unit,
    canForceReleaseMic: Boolean = false,
    onForceReleaseStageMic: () -> Unit = {},
    stuckUsersCount: Int = 0,
    isClearingStuckUsers: Boolean = false,
    onClearStuckUsers: (() -> Unit)? = null,
    onSelectParticipant: (RoomParticipant) -> Unit,
    onTapParticipantAvatar: (RoomParticipant) -> Unit = onSelectParticipant,
    modifier: Modifier = Modifier
) {
    val stageParticipants = participants.filter { it.onStage() }
    val hasActiveStageMic = room.adminMicPriorityActive || participants.any { it.micActive }
    val activeViewedCount = remember(videoStreamEntries, viewedCameraUserIds, floatingCameraUserIds) {
        val viewedSet = viewedCameraUserIds.toSet()
        videoStreamEntries.count { it.userId in viewedSet && it.userId !in floatingCameraUserIds }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "LIVE STAGE (${stageParticipants.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (videoStreamEntries.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LiveCoral.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Users on camera",
                                    tint = LiveCoral,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${videoStreamEntries.size} ON CAM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LiveCoral
                                )
                            }
                        }
                    }
                    if (room.autoModEnabled) {
                        SafetyTagChip(
                            icon = Icons.Rounded.Shield,
                            text = if (room.autoModBlockMode) "Strict Shield" else "Auto-Mod",
                            tint = SafetyEmerald
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (canForceReleaseMic && stuckUsersCount > 0 && onClearStuckUsers != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ModAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = !isClearingStuckUsers, onClick = onClearStuckUsers)
                                .testTag("room_clear_stuck_users_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isClearingStuckUsers) {
                                    CircularProgressIndicator(
                                        strokeWidth = 1.5.dp,
                                        color = ModAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CleaningServices,
                                        contentDescription = stringResource(R.string.room_clear_stuck_desc),
                                        tint = ModAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = if (isClearingStuckUsers) {
                                        stringResource(R.string.room_clear_stuck_working)
                                    } else {
                                        "${stringResource(R.string.room_clear_stuck_action)} ($stuckUsersCount)"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ModAmber
                                )
                            }
                        }
                    }
                    if (canForceReleaseMic && hasActiveStageMic) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = LiveCoral.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onForceReleaseStageMic)
                                .testTag("room_force_release_mic_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MicOff,
                                    contentDescription = "Force-release stuck mic",
                                    tint = LiveCoral,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Release Mic",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LiveCoral
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse stage" else "Expand stage",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(5.dp))

                if (videoStreamEntries.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = LiveCoral,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ON VIDEO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = LiveCoral
                            )
                        }
                        Text(
                            text = if (activeViewedCount > 0) {
                                "$activeViewedCount/$MAX_VIEWED_CAMERAS viewing · Tap up to $MAX_VIEWED_CAMERAS"
                            } else {
                                "Tap up to $MAX_VIEWED_CAMERAS names to view"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(videoStreamEntries, key = { "cam_${it.userId}" }) { entry ->
                            val isFloating = entry.userId in floatingCameraUserIds
                            val isMiniOpen = entry.userId in viewedCameraUserIds && !isFloating
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    isMiniOpen -> LiveCoral.copy(alpha = 0.22f)
                                    isFloating -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isMiniOpen || isFloating) 1.5.dp else 1.dp,
                                    color = when {
                                        isMiniOpen -> LiveCoral
                                        isFloating -> MaterialTheme.colorScheme.primary
                                        else -> LiveCoral.copy(alpha = 0.45f)
                                    }
                                ),
                                modifier = Modifier
                                    .clickable { onToggleMiniVideoUser(entry.userId) }
                                    .testTag("stage_video_user_${entry.userId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isFloating) MaterialTheme.colorScheme.primary else LiveCoral)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = "Camera active",
                                        tint = if (isFloating) MaterialTheme.colorScheme.primary else LiveCoral,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (entry.isSelf) "${entry.displayName} (You)" else entry.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = usernameColor(entry.staffTier, userId = entry.userId),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isFloating) {
                                        Text(
                                            text = "FLOAT",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(stageParticipants, key = { it.userId }) { p ->
                        val isSelf = p.userId == currentUserId
                        val effectiveAmp = if (isSelf) liveAmplitude else p.speakingLevel.toFloat()
                        val effectiveMic = if (isSelf) isMicActive else p.micActive
                        val effectiveCam = if (isSelf) isCamActive else p.camActive
                        val tier = p.staffTierEnum()

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (effectiveMic) 1.5.dp else 1.dp,
                                color = if (effectiveMic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clickable { onSelectParticipant(p) }
                                .testTag("stage_participant_${p.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.BottomEnd,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onTapParticipantAvatar(p) }
                                        .testTag("stage_participant_avatar_${p.userId}")
                                ) {
                                    SpeakingAvatarCircle(
                                        displayName = p.displayName,
                                        colorHex = p.avatarColorHex,
                                        speakingLevel = effectiveAmp,
                                        micActive = effectiveMic,
                                        size = 34.dp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    p.mutedByMod -> LiveCoral
                                                    effectiveCam -> LiveCoral
                                                    effectiveMic -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                p.mutedByMod -> Icons.Rounded.MicOff
                                                effectiveCam -> Icons.Rounded.Videocam
                                                effectiveMic -> Icons.Rounded.Mic
                                                else -> Icons.Rounded.MicOff
                                            },
                                            contentDescription = "Media status",
                                            tint = when {
                                                p.mutedByMod || effectiveCam -> Color.White
                                                effectiveMic -> MaterialTheme.colorScheme.onPrimary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val pRole = p.roleEnum()
                                        val isRoomLeader = pRole == ParticipantRole.HOST ||
                                            pRole == ParticipantRole.MODERATOR
                                        Text(
                                            text = if (isSelf) "${p.displayName} (You)" else p.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = usernameColor(tier, isRoomLeader = isRoomLeader, userId = p.userId),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.openReportUsernameBorder(p.userId)
                                        )
                                        val isListeningOnly = !effectiveMic && !effectiveCam && !p.mutedByMod && !p.handRaised
                                        if (isListeningOnly) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Listening in room",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .testTag("room_user_listener_speaker_${p.userId}")
                                            )
                                        }
                                        StaffTierBadge(tier = tier, userId = p.userId)
                                    }
                                    if (!tier.isStaff() && p.roleEnum() != ParticipantRole.LISTENER) {
                                        RolePillBadge(role = p.roleEnum())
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

@Composable
private fun ChatTimelineSection(
    room: ChatRoom,
    messages: List<ChatMessage>,
    currentUserId: String,
    directoryEntries: List<DirectoryEntry> = emptyList(),
    playingVoiceMessageId: String? = null,
    voicePlaybackProgress: Float = 0f,
    heardClipIds: Set<String> = emptySet(),
    reactStripMessageId: String? = null,
    onToggleVoicePlay: (ChatMessage) -> Unit = {},
    onToggleReactStrip: (ChatMessage) -> Unit = {},
    onDismissReactStrip: () -> Unit = {},
    onLongPressMessage: (ChatMessage) -> Unit = {},
    onUnpinMessage: () -> Unit = {},
    onTapMessage: (ChatMessage) -> Unit,
    onTapAvatar: (String) -> Unit = {},
    onToggleReaction: (ChatMessage, String) -> Unit,
    onLongPressReaction: (emoji: String, userIds: List<String>) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val timelineScope = rememberCoroutineScope()
    val directoryByUid = remember(directoryEntries) { directoryEntries.associateBy { it.userId } }
    val unheardIncomingClips = remember(messages, currentUserId, heardClipIds) {
        messages.filter {
            it.hasVoiceNote() &&
                !it.deletedByMod &&
                it.senderId != currentUserId &&
                !heardClipIds.contains(it.id)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier) {
        if (room.topic.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Room Rules: ${room.topic}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (room.hasPinnedMessage()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val idx = messages.indexOfFirst { it.id == room.pinnedMessageId }
                        if (idx >= 0) {
                            timelineScope.launch { listState.animateScrollToItem(idx) }
                        }
                    }
                    .testTag("room_pinned_message_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned room message",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pinned · ${room.pinnedMessageSenderName.ifBlank { "Message" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = room.pinnedMessageText.ifBlank { "Pinned message" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onUnpinMessage,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("room_unpin_banner_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Unpin message",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        if (unheardIncomingClips.isNotEmpty()) {
            val nextClip = unheardIncomingClips.first()
            val nextIdx = messages.indexOfFirst { it.id == nextClip.id }
            val nextTime = formatTimestampShort(nextClip.createdAt)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LiveCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clickable {
                        onToggleVoicePlay(nextClip)
                        if (nextIdx >= 0) {
                            timelineScope.launch { listState.animateScrollToItem(nextIdx) }
                        }
                    }
                    .testTag("room_unheard_ptt_clips_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LiveCoral,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Replay unheard PTT clip",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (unheardIncomingClips.size == 1) {
                                "1 unheard PTT clip"
                            } else {
                                "${unheardIncomingClips.size} unheard PTT clips"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = LiveCoral
                        )
                        Text(
                            text = "From ${nextClip.senderName}" +
                                (if (nextTime.isNotBlank()) " · $nextTime" else "") +
                                " · Tap to replay",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LiveCoral
                    ) {
                        Text(
                            text = "REPLAY",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Say hello to kick off the live chat! Tap any message to moderate or react with emojis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(messages, key = { _, it -> it.id }) { idx, msg ->
                    val prevMsg = messages.getOrNull(idx - 1)
                    val nextMsg = messages.getOrNull(idx + 1)
                    val msgType = msg.messageTypeEnum()
                    val prevType = prevMsg?.messageTypeEnum()
                    val nextType = nextMsg?.messageTypeEnum()
                    val msgGroupable = msgType != MessageType.MOD_NOTICE && msgType != MessageType.JOIN_LEAVE
                    val prevGroupable = prevMsg != null && prevType != MessageType.MOD_NOTICE && prevType != MessageType.JOIN_LEAVE
                    val nextGroupable = nextMsg != null && nextType != MessageType.MOD_NOTICE && nextType != MessageType.JOIN_LEAVE
                    val currMs = msg.createdAt?.toDate()?.time ?: 0L
                    val prevMs = prevMsg?.createdAt?.toDate()?.time ?: 0L
                    val nextMs = nextMsg?.createdAt?.toDate()?.time ?: 0L

                    val isGroupedWithPrev = msgGroupable && prevGroupable && prevMsg != null &&
                        shouldGroupConsecutiveMessages(
                            prevSenderId = prevMsg.senderId,
                            prevSenderName = prevMsg.senderName,
                            prevMillis = prevMs,
                            currSenderId = msg.senderId,
                            currSenderName = msg.senderName,
                            currMillis = currMs
                        )
                    val isGroupedWithNext = msgGroupable && nextGroupable && nextMsg != null &&
                        shouldGroupConsecutiveMessages(
                            prevSenderId = msg.senderId,
                            prevSenderName = msg.senderName,
                            prevMillis = currMs,
                            currSenderId = nextMsg.senderId,
                            currSenderName = nextMsg.senderName,
                            currMillis = nextMs
                        )
                    val showTimeBreak = (idx == 0 && currMs > 0L) ||
                        (idx > 0 && shouldShowTimeDivider(prevMs, currMs))
                    val msgRole = ParticipantRole.fromRaw(msg.senderRole)
                    val isSenderRoomLeader = msgRole == ParticipantRole.HOST ||
                        msgRole == ParticipantRole.MODERATOR ||
                        msg.senderId == room.hostId ||
                        room.moderatorIds.contains(msg.senderId)
                    val senderDir = directoryByUid[msg.senderId]
                    val isPlayingThis = playingVoiceMessageId == msg.id
                    val isUnheardClip = msg.hasVoiceNote() &&
                        !msg.deletedByMod &&
                        msg.senderId != currentUserId &&
                        !heardClipIds.contains(msg.id)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (idx == 0 || isGroupedWithPrev || showTimeBreak) 0.dp else 8.dp)
                    ) {
                        if (showTimeBreak) {
                            ChatTimeBreakDivider(label = formatSmartTimeDividerLabel(currMs))
                        }
                        ChatMessageBubble(
                            message = msg,
                            currentUserId = currentUserId,
                            isMine = msg.senderId == currentUserId,
                            isPinned = room.pinnedMessageId == msg.id,
                            isSenderRoomLeader = isSenderRoomLeader,
                            isGroupedWithPrev = isGroupedWithPrev && !showTimeBreak,
                            isGroupedWithNext = isGroupedWithNext,
                            senderPhotoBase64 = senderDir?.photoBase64.orEmpty(),
                            senderAvatarColorHex = senderDir?.avatarColorHex ?: "#0088FF",
                            isPlayingVoice = isPlayingThis,
                            voicePlaybackProgress = if (isPlayingThis) voicePlaybackProgress else 0f,
                            isUnheardVoiceClip = isUnheardClip,
                            isReactStripOpen = reactStripMessageId == msg.id,
                            onToggleVoicePlay = { onToggleVoicePlay(msg) },
                            onSingleTapMessage = { onToggleReactStrip(msg) },
                            onDismissReactStrip = onDismissReactStrip,
                            onLongPressMessage = { onLongPressMessage(msg) },
                            onTapSender = { onTapMessage(msg) },
                            onTapAvatar = { onTapAvatar(msg.senderId) },
                            onToggleReaction = { emoji -> onToggleReaction(msg, emoji) },
                            onLongPressReaction = onLongPressReaction
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    currentUserId: String,
    isMine: Boolean,
    isPinned: Boolean = false,
    isSenderRoomLeader: Boolean = false,
    isGroupedWithPrev: Boolean = false,
    isGroupedWithNext: Boolean = false,
    senderPhotoBase64: String = "",
    senderAvatarColorHex: String = "#0088FF",
    isPlayingVoice: Boolean = false,
    voicePlaybackProgress: Float = 0f,
    isUnheardVoiceClip: Boolean = false,
    isReactStripOpen: Boolean = false,
    onToggleVoicePlay: () -> Unit = {},
    onSingleTapMessage: () -> Unit = {},
    onDismissReactStrip: () -> Unit = {},
    onLongPressMessage: () -> Unit = {},
    onTapSender: () -> Unit,
    onTapAvatar: () -> Unit = onTapSender,
    onToggleReaction: (String) -> Unit,
    onLongPressReaction: (emoji: String, userIds: List<String>) -> Unit = { _, _ -> }
) {
    val type = message.messageTypeEnum()

    if (type == MessageType.MOD_NOTICE || type == MessageType.JOIN_LEAVE) {
        val lower = message.text.lowercase()
        val isBanOrBounce = type == MessageType.MOD_NOTICE &&
            (lower.contains("banned") || lower.contains("bounced") || lower.contains("kicked"))
        val isJoin = type == MessageType.JOIN_LEAVE && lower.contains("joined")
        val isLeave = type == MessageType.JOIN_LEAVE && lower.contains("left")
        val noticeSenderTier = message.senderTierEnum()
        val isStaffJoinLeave = type == MessageType.JOIN_LEAVE &&
            (noticeSenderTier == StaffTier.ADMIN || noticeSenderTier == StaffTier.SUPPORT)
        val staffHighlightColor = usernameColor(noticeSenderTier, userId = message.senderId)
        val pillTint = when {
            isBanOrBounce -> LiveCoral
            type == MessageType.MOD_NOTICE -> ModAmber
            isJoin -> SafetyEmerald
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        val pillBg = when {
            isBanOrBounce -> LiveCoral.copy(alpha = 0.14f)
            type == MessageType.MOD_NOTICE -> ModAmber.copy(alpha = 0.16f)
            isStaffJoinLeave -> staffHighlightColor.copy(alpha = 0.14f)
            isJoin -> SafetyEmerald.copy(alpha = 0.12f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        }
        val borderColor = if (isStaffJoinLeave) {
            staffHighlightColor.copy(alpha = 0.52f)
        } else {
            pillTint.copy(alpha = 0.28f)
        }
        val timeLabel = formatTimestampShort(message.createdAt)
        val pillTextColor = if (com.example.ui.theme.VoxTheme.colors.isDark) {
            pillTint
        } else {
            androidx.compose.ui.graphics.lerp(pillTint, MaterialTheme.colorScheme.onSurface, 0.20f)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pillBg,
                border = BorderStroke(if (isStaffJoinLeave) 1.dp else 0.75.dp, borderColor.copy(alpha = 0.65f))
            ) {
                if (type == MessageType.JOIN_LEAVE) {
                    val baseName = message.senderName.trim().ifBlank {
                        message.text
                            .removeSuffix(" joined the room")
                            .removeSuffix(" left the room")
                            .trim()
                    }
                    val annotatedNotice = buildAnnotatedString {
                        if ((isJoin || isLeave) && baseName.isNotBlank()) {
                            val actionText = if (isJoin) " joined the room" else " left the room"
                            if (isStaffJoinLeave) {
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = staffHighlightColor
                                    )
                                ) {
                                    append(baseName)
                                }
                            } else {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                    append(baseName)
                                }
                            }
                            append(actionText)
                        } else {
                            append(message.text)
                        }
                        if (timeLabel.isNotBlank()) {
                            withStyle(
                                SpanStyle(
                                    fontWeight = FontWeight.Normal,
                                    color = pillTextColor.copy(alpha = 0.78f)
                                )
                            ) {
                                append(" · $timeLabel")
                            }
                        }
                    }
                    Text(
                        text = annotatedNotice,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isStaffJoinLeave) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = pillTextColor,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                            .testTag("room_join_leave_notice_${message.id}")
                    )
                } else {
                    Text(
                        text = if (timeLabel.isNotBlank()) "${message.text} · $timeLabel" else message.text,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = pillTextColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }
        return
    }

    val role = ParticipantRole.fromRaw(message.senderRole)
    val senderTier = message.senderTierEnum()
    val activeReactions = remember(message.reactionsByEmoji) { message.nonEmptyReactions() }
    val hasVoiceClip = message.hasVoiceNote() && !message.deletedByMod
    val isStandaloneReaction = type == MessageType.REACTION && !message.deletedByMod
    val bubbleColors = com.example.ui.components.rememberVoxChatBubbleColors()
    val showTail = !isGroupedWithNext || hasVoiceClip || activeReactions.isNotEmpty()
    val msgTimeShort = formatTimestampShort(message.createdAt)
    val liveRoomSenderName = com.example.ui.components.resolveLiveDisplayName(
        message.senderId,
        message.senderName
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(if (isGroupedWithPrev) 3.dp else 5.dp)
    ) {
        // Sender Header ABOVE the bubble (matching the modern DM / Room aesthetic)
        if (!isGroupedWithPrev) {
            if (isMine) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    if (isPinned) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned message",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "Pinned",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    if (message.flaggedByAutoMod) {
                        Text(
                            text = "FILTERED",
                            style = MaterialTheme.typography.labelSmall,
                            color = ModAmber
                        )
                    }
                    StaffTierBadge(tier = senderTier, userId = message.senderId)
                    if (!senderTier.isStaff() && (role == ParticipantRole.HOST || role == ParticipantRole.MODERATOR)) {
                        RolePillBadge(role = role)
                    }
                    val meHeaderLabel = buildString {
                        append("ME")
                        if (msgTimeShort.isNotBlank()) append(" · $msgTimeShort")
                    }
                    Text(
                        text = meHeaderLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            letterSpacing = 0.35.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                    if (message.edited && !message.deletedByMod) {
                        Text(
                            text = "· edited",
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("room_message_edited_badge_${message.id}")
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onTapSender)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onTapAvatar)
                            .testTag("room_msg_avatar_${message.id}")
                    ) {
                        SpeakingAvatarCircle(
                            displayName = liveRoomSenderName.ifBlank { "Member" },
                            colorHex = senderAvatarColorHex,
                            speakingLevel = 0f,
                            micActive = false,
                            size = 28.dp,
                            photoBase64 = senderPhotoBase64,
                            userId = message.senderId
                        )
                    }
                    Text(
                        text = liveRoomSenderName.ifBlank { "Member" },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = usernameColor(senderTier, isRoomLeader = isSenderRoomLeader, userId = message.senderId),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.openReportUsernameBorder(message.senderId)
                    )
                    StaffTierBadge(tier = senderTier, userId = message.senderId)
                    if (!senderTier.isStaff() && (role == ParticipantRole.HOST || role == ParticipantRole.MODERATOR)) {
                        RolePillBadge(role = role)
                    }
                    if (msgTimeShort.isNotBlank()) {
                        Text(
                            text = "· $msgTimeShort",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }
                    if (message.edited && !message.deletedByMod) {
                        Text(
                            text = "· edited",
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("room_message_edited_badge_${message.id}")
                        )
                    }
                    if (isPinned) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned message",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "Pinned",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    if (message.flaggedByAutoMod) {
                        Text(
                            text = "FILTERED",
                            style = MaterialTheme.typography.labelSmall,
                            color = ModAmber
                        )
                    }
                }
            }
        } else if (isPinned || message.flaggedByAutoMod || (message.edited && !message.deletedByMod)) {
            Row(
                modifier = Modifier.padding(
                    start = if (isMine) 0.dp else 34.dp,
                    end = if (isMine) 8.dp else 0.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isPinned) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned message",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Pinned",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (message.flaggedByAutoMod) {
                    Text(
                        text = "FILTERED",
                        style = MaterialTheme.typography.labelSmall,
                        color = ModAmber
                    )
                }
                if (message.edited && !message.deletedByMod) {
                    Text(
                        text = "edited",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("room_message_edited_badge_${message.id}")
                    )
                }
            }
        }

        // Compact Single-Tap Emoji React Strip Banner
        AnimatedVisibility(
            visible = isReactStripOpen && !message.deletedByMod,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .padding(start = if (isMine) 0.dp else 28.dp, end = if (isMine) 6.dp else 0.dp)
                    .testTag("reaction_picker_${message.id}")
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(ROOM_REACTION_EMOJIS) { emoji ->
                        val reacted = message.hasReacted(emoji, currentUserId)
                        Surface(
                            shape = CircleShape,
                            color = if (reacted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            border = if (reacted) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onDismissReactStrip()
                                    onToggleReaction(emoji)
                                }
                                .testTag("react_pick_${message.id}_$emoji")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = emoji,
                                    fontSize = 19.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        val bubbleIndentStart = if (!isMine) 28.dp else 0.dp
        val bubblePad = when {
            isStandaloneReaction -> PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            hasVoiceClip -> PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            else -> PaddingValues(horizontal = 16.dp, vertical = 11.dp)
        }
        val highlightBorder = when {
            isUnheardVoiceClip && hasVoiceClip -> LiveCoral.copy(alpha = 0.72f)
            isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
            message.flaggedByAutoMod -> ModAmber.copy(alpha = 0.58f)
            else -> null
        }
        val highlightBg = when {
            message.deletedByMod -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            isUnheardVoiceClip && hasVoiceClip && !isMine -> LiveCoral.copy(alpha = 0.10f)
            else -> null
        }
        val bubbleTextColor = when {
            message.deletedByMod -> MaterialTheme.colorScheme.onSurfaceVariant
            isMine -> bubbleColors.outgoingContent
            else -> bubbleColors.incomingContent
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .padding(start = bubbleIndentStart)
                .widthIn(max = 312.dp)
        ) {
            com.example.ui.components.VoxTailedChatBubble(
                isMine = isMine,
                showTail = showTail,
                isGroupedWithPrev = isGroupedWithPrev,
                isTransparent = isStandaloneReaction,
                highlightBorderColor = highlightBorder,
                highlightContainerColor = highlightBg,
                bubbleColors = bubbleColors,
                contentPadding = bubblePad,
                onClick = {
                    if (!message.deletedByMod) {
                        onSingleTapMessage()
                    }
                },
                onLongClick = {
                    if (!message.deletedByMod) {
                        onLongPressMessage()
                    }
                },
                modifier = Modifier.testTag("room_message_bubble_${message.id}")
            ) {
                if (hasVoiceClip) {
                    RoomPttClipPlayerCard(
                        message = message,
                        isMine = isMine,
                        isPlaying = isPlayingVoice,
                        progress = voicePlaybackProgress,
                        isUnheard = isUnheardVoiceClip,
                        bubbleColors = bubbleColors,
                        onTogglePlay = onToggleVoicePlay
                    )
                } else if (message.deletedByMod || isStandaloneReaction) {
                    Text(
                        text = message.text,
                        style = if (isStandaloneReaction) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                lineHeight = 22.sp
                            )
                        },
                        fontStyle = if (message.deletedByMod) FontStyle.Italic else FontStyle.Normal,
                        color = bubbleTextColor
                    )
                } else {
                    val linkColor = if (isMine) {
                        bubbleTextColor
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    com.example.ui.components.LinkifiedText(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 22.sp
                        ),
                        color = bubbleTextColor,
                        linkColor = linkColor
                    )
                    com.example.ui.components.ChatLinkActionChips(
                        text = message.text,
                        messageId = message.id,
                        isOutgoing = isMine,
                        contentColor = bubbleTextColor
                    )
                }
            }

            // Floating Emoji Reaction Pills tucked cleanly onto the bubble's bottom-right corner
            if (activeReactions.isNotEmpty() && !message.deletedByMod) {
                val reactionTriples = remember(activeReactions, currentUserId) {
                    activeReactions.map { (emoji, uids) ->
                        Triple(emoji, uids.size, uids.contains(currentUserId))
                    }
                }
                com.example.ui.components.VoxFloatingReactionRow(
                    reactions = reactionTriples,
                    alignEnd = true,
                    overlapBubble = !isStandaloneReaction,
                    testTagPrefix = "reaction_chip_${message.id}",
                    onToggleReaction = onToggleReaction,
                    onLongPressReaction = { emoji ->
                        val uids = activeReactions.firstOrNull { it.first == emoji }?.second.orEmpty()
                        onLongPressReaction(emoji, uids)
                    },
                    modifier = Modifier.padding(end = if (isMine) 10.dp else 6.dp)
                )
            }
        }
    }
}

@Composable
private fun RoomPttClipPlayerCard(
    message: ChatMessage,
    isMine: Boolean,
    isPlaying: Boolean,
    progress: Float,
    isUnheard: Boolean,
    bubbleColors: com.example.ui.components.VoxChatBubbleColors = com.example.ui.components.rememberVoxChatBubbleColors(),
    onTogglePlay: () -> Unit
) {
    com.example.ui.components.VoxChatVoiceClipContent(
        messageId = message.id,
        title = "PTT Clip",
        timeLabel = formatTimestampShort(message.createdAt),
        durationLabel = formatVoiceDuration(message.audioDurationSec),
        isMine = isMine,
        isPlaying = isPlaying,
        playbackProgress = progress,
        isUnheard = isUnheard,
        bubbleColors = bubbleColors,
        playButtonTestTag = "room_ptt_play_${message.id}",
        containerTestTag = "room_ptt_clip_${message.id}",
        unheardBadgeTestTag = "room_ptt_unheard_badge_${message.id}",
        onTogglePlay = onTogglePlay
    )
}

@Composable
private fun RoomBottomDock(
    room: ChatRoom,
    currentUserId: String,
    userProfile: UserProfile,
    staffCapabilities: StaffCapabilities,
    isCurrentlyInvisible: Boolean,
    messageInput: String,
    onMessageInputChange: (String) -> Unit,
    slowModeCountdown: Int,
    isMicActive: Boolean,
    isCamActive: Boolean,
    isHandRaised: Boolean,
    pushToTalkMode: Boolean,
    liveAmplitude: Float,
    onSend: () -> Unit,
    onSendReaction: (String) -> Unit,
    onToggleMicMode: () -> Unit,
    onMicStateChange: (Boolean) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleRaiseHand: () -> Unit
) {
    val isMuted = !staffCapabilities.isAdmin && room.mutedUserIds.contains(currentUserId)
    val isMessagingDisabled = userProfile.disableMessaging ||
        userProfile.isFeatureRestricted(com.example.data.RestrictableFeature.DM)
    val isChatBlocked = isMuted || isMessagingDisabled
    val micBlockedReason: String? = when {
        !staffCapabilities.isAdmin && room.adminMicPriorityActive -> "Admin on Mic"
        !staffCapabilities.isAdmin && userProfile.disableMic -> "Mic Disabled"
        isCurrentlyInvisible && !staffCapabilities.isAdmin -> "Visible Req."
        isMuted -> "Muted"
        !staffCapabilities.isAdmin && room.stageMicLocked && !room.hasModPrivileges(currentUserId, staffCapabilities.tier) -> "Mics Locked"
        else -> null
    }
    val micAllowed = micBlockedReason == null
    val camAllowed = room.videoEnabled && !isCurrentlyInvisible && (staffCapabilities.isAdmin || !userProfile.disableVideo)
    val maxPttSec = userProfile.pttMaxDurationSeconds(staffCapabilities.tier)
    var pttHeldSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isMicActive, pushToTalkMode, maxPttSec) {
        if (isMicActive && pushToTalkMode) {
            pttHeldSeconds = 0
            while (pttHeldSeconds < maxPttSec) {
                kotlinx.coroutines.delay(1000L)
                pttHeldSeconds += 1
            }
            onMicStateChange(false)
        } else {
            pttHeldSeconds = 0
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = messageInput,
                    onValueChange = onMessageInputChange,
                    enabled = !isChatBlocked,
                    placeholder = {
                        Text(
                            text = when {
                                isMessagingDisabled -> "Messaging disabled by Staff"
                                isMuted -> "You are muted by moderators"
                                slowModeCountdown > 0 -> "Slow mode (${slowModeCountdown}s)…"
                                else -> "Message the room…"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                Surface(
                    shape = CircleShape,
                    color = if (messageInput.isNotBlank() && !isChatBlocked && slowModeCountdown == 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(
                            enabled = messageInput.isNotBlank() && !isChatBlocked && slowModeCountdown == 0,
                            onClick = onSend
                        )
                        .testTag("send_message_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (messageInput.isNotBlank() && !isChatBlocked && slowModeCountdown == 0) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("👏", "🔥", "❤️", "🙌").forEach { emoji ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.clickable(enabled = !isChatBlocked) { onSendReaction(emoji) }
                        ) {
                            Text(
                                text = emoji,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clickable(onClick = onToggleMicMode)
                        .testTag("toggle_ptt_mode_button")
                ) {
                    Text(
                        text = if (pushToTalkMode) "Mode: Hold-to-Talk" else "Mode: Open Mic",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isCamActive -> LiveCoral
                        !camAllowed -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .height(50.dp)
                        .clickable(enabled = camAllowed, onClick = onToggleCamera)
                        .testTag("toggle_camera_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isCamActive) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = "Toggle camera video",
                            tint = if (isCamActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCamActive) "Cam On" else "Video",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCamActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val micModifier = if (pushToTalkMode) {
                    Modifier
                        .weight(1f)
                        .height(50.dp)
                        .pointerInput(micAllowed) {
                            detectTapGestures(
                                onPress = {
                                    if (micAllowed) {
                                        onMicStateChange(true)
                                        tryAwaitRelease()
                                        onMicStateChange(false)
                                    } else {
                                        onMicStateChange(true)
                                    }
                                }
                            )
                        }
                        .testTag("push_to_talk_button")
                } else {
                    Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clickable { onMicStateChange(!isMicActive) }
                        .testTag("mic_toggle_button")
                }

                val vox = VoxTheme.colors
                val adminRed = usernameColor(StaffTier.ADMIN)
                val useSignatureMicGradient = micAllowed && isMicActive && !staffCapabilities.isAdmin
                val activeMicForeground = if (useSignatureMicGradient) {
                    vox.signatureGradientStart.contrastingForeground()
                } else {
                    Color.White
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        !micAllowed -> MaterialTheme.colorScheme.errorContainer
                        isMicActive && staffCapabilities.isAdmin -> adminRed
                        useSignatureMicGradient -> Color.Transparent
                        else -> vox.iconCircleContainer
                    },
                    border = if (micAllowed && !isMicActive) BorderStroke(1.dp, vox.cardBorder) else null,
                    shadowElevation = if (isMicActive) 4.dp else 0.dp,
                    modifier = micModifier
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (useSignatureMicGradient) Modifier.background(vox.signatureBrush) else Modifier)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isMicActive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = "Microphone control",
                            tint = when {
                                !micAllowed -> MaterialTheme.colorScheme.onErrorContainer
                                isMicActive -> activeMicForeground
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isMicActive) {
                            VoiceWaveformBars(
                                amplitude = liveAmplitude,
                                active = true,
                                barColor = activeMicForeground
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = when {
                                micBlockedReason != null -> micBlockedReason
                                isMicActive && pushToTalkMode -> "PTT (${pttHeldSeconds}s/${maxPttSec}s)"
                                isMicActive && staffCapabilities.isAdmin && isCurrentlyInvisible -> "Admin Mic (Ghost)"
                                isMicActive && staffCapabilities.isAdmin -> "Admin Priority Mic"
                                isMicActive -> "Live Mic"
                                pushToTalkMode -> "Hold to Talk (${maxPttSec}s ${if (maxPttSec >= 60) "Pro" else "Free"})"
                                else -> "Tap to Speak"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                !micAllowed -> MaterialTheme.colorScheme.onErrorContainer
                                isMicActive -> activeMicForeground
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (isHandRaised) ModAmber else vox.iconCircleContainer,
                    border = if (!isHandRaised) BorderStroke(1.dp, vox.cardBorder) else null,
                    modifier = Modifier
                        .size(50.dp)
                        .clickable(enabled = !isCurrentlyInvisible, onClick = onToggleRaiseHand)
                        .testTag("raise_hand_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isHandRaised) Icons.Rounded.RecordVoiceOver else Icons.Rounded.WavingHand,
                            contentDescription = "Raise hand to speak",
                            tint = if (isHandRaised) VoxInkPrimary else vox.iconCircleContent
                        )
                    }
                }
            }
        }
    }
}
