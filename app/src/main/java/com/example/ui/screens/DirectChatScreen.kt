package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import android.widget.Toast
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhoneMissed
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AudioOutputSwitcherButton
import com.example.ui.components.ReactionUsersDialog
import com.example.ui.components.resolveReactionReactors
import com.example.data.CompanySubAccount
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.DmAccessPass
import com.example.data.DmLiveActivity
import com.example.data.DmLiveActivityType
import com.example.data.DmPolicy
import com.example.data.Friendship
import com.example.data.PostComment
import com.example.data.PresenceStatus
import com.example.data.ProTier
import com.example.data.ProfilePost
import com.example.data.ReelChunk
import com.example.data.ReportCategory
import com.example.data.StaffTier
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.media.DmPhotoActionsHelper
import com.example.media.LiveKitVideoView
import com.example.media.LivePttSessionManager
import com.example.media.PrivateVoiceCallSessionManager
import com.example.media.VoiceNotePlayer
import com.example.media.VoiceNoteRecorder
import com.example.media.formatVoiceDuration
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.VoxStageNotificationState
import com.example.ui.components.ChatBoxMultiCameraOverlay
import com.example.ui.components.ChatBoxVideoBroadcastOverlay
import com.example.ui.components.MAX_VIEWED_CAMERAS
import com.example.ui.components.DirectChatExpandableMenuCard
import com.example.ui.components.DmHeaderCompactIconButton
import com.example.ui.components.DmLiveStageSection
import com.example.ui.components.DmPhotoLongPressDialog
import com.example.ui.components.DmQuickVolumeControlCard
import com.example.ui.components.FullScreenPhotoDialog
import com.example.ui.components.FullScreenStoryViewerDialog
import com.example.ui.components.LocalOpenSafetyReportsByUserId
import com.example.ui.components.PresenceStatusDot
import com.example.ui.components.ProfilePeekBottomSheet
import com.example.ui.components.RoomVideoStreamEntry
import com.example.ui.components.DockedCirclePttButton
import com.example.ui.components.ChatTimeBreakDivider
import com.example.ui.components.SpeakingAvatarCircle
import com.example.ui.components.UserStoryGroup
import com.example.ui.components.formatSmartTimeDividerLabel
import com.example.ui.components.shouldGroupConsecutiveMessages
import com.example.ui.components.shouldShowTimeDivider
import com.example.ui.components.StaffSendWarningDialog
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.StaffUserReportsDialog
import com.example.ui.components.TalkStreakBadge
import com.example.ui.components.EnableVolumeDownPttInDialog
import com.example.ui.components.TopSnackbarOverlay
import com.example.ui.components.UserListLongPressMenuDialog
import com.example.ui.components.encodeBitmapToBase64Jpeg
import com.example.ui.components.encodeImageUriToBase64Jpeg
import com.example.ui.components.formatTimestampShort
import com.example.ui.components.openReportUsernameBorder
import com.example.ui.theme.contrastingForeground
import com.example.ui.components.rememberBase64ImageBitmap
import com.example.ui.components.rememberPresenceClockMillis
import com.example.ui.components.showTopMessage
import com.example.ui.components.usernameColor
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.ModAmber
import com.example.ui.theme.PresenceOnlineGreen
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.SnapBlue
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoxTheme
import com.example.viewmodel.DirectChatViewModel
import com.example.viewmodel.DmVideoJoinMode
import com.example.viewmodel.PendingDmVideoJoinStore
import com.example.viewmodel.PendingDmVoiceCallStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DirectChatScreen(
    viewModel: DirectChatViewModel,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    otherPhotoBase64: String = "",
    directoryEntries: List<DirectoryEntry> = emptyList(),
    friendships: List<Friendship> = emptyList(),
    allDirectThreads: List<DirectThread> = emptyList(),
    paidDmMembersForMe: List<DmAccessPass> = emptyList(),
    isAcceptedFriend: Boolean = false,
    onAddUserToChat: (DirectThread, DirectoryEntry) -> Unit = { _, _ -> },
    onKickPaidMember: (senderId: String, senderName: String) -> Unit = { _, _ -> },
    onBlockContact: (targetUserId: String, targetName: String) -> Unit = { _, _ -> },
    onUnblockContact: (targetUserId: String) -> Unit = {},
    onSendFriendRequest: (DirectoryEntry) -> Unit = {},
    onAcceptFriendRequest: (Friendship) -> Unit = {},
    onOpenPrivateMessage: (targetUserId: String, targetName: String, targetColorHex: String, targetTier: StaffTier) -> Unit = { _, _, _, _ -> },
    onSendFriendAttentionAlert: (DirectThread) -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {},
    onOpenBuyPoints: () -> Unit = {},
    onToggleDnd: (Boolean) -> Unit = {},
    onOpenWorkHub: () -> Unit = {},
    onOpenCompanyConsole: () -> Unit = {},
    myCompanySubAccount: CompanySubAccount? = null,
    onSendWarning: (targetUserId: String, targetName: String, warningMessage: String) -> Unit = { _, _, _ -> },
    initialInvisibleOwnerMode: Boolean = false,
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
    onBack: () -> Unit
) {
    var showActiveVideoBackGuardDialog by remember { mutableStateOf(false) }
    var profilePeekUserId by remember { mutableStateOf<String?>(null) }
    var peekStoryGroup by remember { mutableStateOf<UserStoryGroup?>(null) }
    var showQuickVolumeControl by remember { mutableStateOf(false) }
    var photoLongPressMessage by remember { mutableStateOf<DirectMessage?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val threadState by viewModel.threadState.collectAsStateWithLifecycle()
    val hasServerVerifiedThreadSnapshot by viewModel.hasServerVerifiedThreadSnapshot.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val isInvisibleOwnerMode by viewModel.isInvisibleOwnerMode.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val isInCall by viewModel.isInCall.collectAsStateWithLifecycle()
    val isConnectingCall by viewModel.isConnectingCall.collectAsStateWithLifecycle()
    val isOutgoingRinging by viewModel.isOutgoingRinging.collectAsStateWithLifecycle()
    val isMicActive by viewModel.isMicActive.collectAsStateWithLifecycle()
    val isListenOnlyVoiceCall by viewModel.isListenOnlyVoiceCall.collectAsStateWithLifecycle()
    val isAllPttPausedForVoiceCall by LivePttSessionManager.isAllPttPausedForVoiceCall.collectAsStateWithLifecycle()
    val isAnyAppVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val isPttPausedForCall = isAllPttPausedForVoiceCall || isAnyAppVoiceCallActive
    val pttActiveThreadIdGlobal by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val pttIsConnectedGlobal by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val pttIsConnectingGlobal by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val pttActivePeerNameGlobal by LivePttSessionManager.activePeerName.collectAsStateWithLifecycle()
    val isAnyPttLiveActive = !pttActiveThreadIdGlobal.isNullOrBlank() && (pttIsConnectedGlobal || pttIsConnectingGlobal)
    val isCamActive by viewModel.isCamActive.collectAsStateWithLifecycle()
    val useFrontCamera by viewModel.useFrontCamera.collectAsStateWithLifecycle()
    val localVideoTrack by viewModel.localVideoTrack.collectAsStateWithLifecycle()
    val remoteVideoTracks by viewModel.remoteVideoTracks.collectAsStateWithLifecycle()
    val pendingVideoAudioConsent by viewModel.pendingVideoAudioConsent.collectAsStateWithLifecycle()
    val pendingPeerAudioJoinPrompt by viewModel.pendingPeerAudioJoinPrompt.collectAsStateWithLifecycle()
    var showDmPttBroadcastVideoDialog by remember { mutableStateOf(false) }
    var pendingDmPttViewVideoTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var pendingPreJoinVideoChoice by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var pendingPreJoinMicRequest by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    val pendingExternalJoinReq by PendingDmVideoJoinStore.pending.collectAsStateWithLifecycle()
    val pendingExternalVoiceCallThreadId by PendingDmVoiceCallStore.pendingThreadId.collectAsStateWithLifecycle()
    var dmStageExpanded by remember(viewModel.threadId) { mutableStateOf(false) }
    var dmViewedCameraUserIds by remember(viewModel.threadId) { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(viewModel.threadId, initialInvisibleOwnerMode) {
        viewModel.initOwnerMonitorMode(initialInvisibleOwnerMode)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    var composerText by remember { mutableStateOf("") }
    var showQuickThumbEmojiPicker by remember { mutableStateOf(false) }
    var draftSnapBase64 by remember { mutableStateOf("") }
    var isEncodingSnap by remember { mutableStateOf(false) }
    var fullScreenPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var showQuickSnapCameraMenu by remember { mutableStateOf(false) }
    var activeViewOnceSnapMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var activeQuickVideoMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var pendingCameraAction by remember { mutableStateOf<String?>(null) } // "VIDEO_CALL" or "SNAP_PHOTO"
    var pendingMicAction by remember { mutableStateOf<String?>(null) } // "VOICE_CALL", "VOICE_NOTE", or "PTT"
    var showAddPersonSheet by remember { mutableStateOf(false) }
    var showKickPaidMemberDialog by remember { mutableStateOf(false) }
    var showBlockContactDialog by remember { mutableStateOf(false) }
    var showChatPrivacyDialog by remember { mutableStateOf(false) }
    var showFriendCustomizationDialog by remember { mutableStateOf(false) }
    var showDmBannerDialog by remember { mutableStateOf(false) }
    var isEditingOwnDmBanner by remember { mutableStateOf(false) }
    var showDmBannerAuthorMenu by remember { mutableStateOf(false) }
    var closedBannerKey by remember { mutableStateOf<String?>(null) }
    var showPriorityChirpDialog by remember { mutableStateOf(false) }
    var showGroupAdminSheet by remember { mutableStateOf(false) }
    var showSendGroupAlertDialog by remember { mutableStateOf(false) }
    var showTopActionsPanel by remember { mutableStateOf(false) }
    var dmPanelCategory by remember { mutableIntStateOf(0) } // 0 = PTT & Audio, 1 = Chat & Perks, 2 = Manage
    var showUserListDrawer by remember { mutableStateOf(false) }
    var longPressDmMember by remember { mutableStateOf<DmUserListMember?>(null) }
    var viewReportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var warningTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    val openSafetyReportsByUserId = LocalOpenSafetyReportsByUserId.current
    var workOrderTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showEmployeeRequestDialog by remember { mutableStateOf(false) }
    var showRequestStaffHelpDialog by remember { mutableStateOf(false) }
    var staffHelpReasonDraft by remember { mutableStateOf("") }
    var showReportUserPickerDialog by remember { mutableStateOf(false) }
    var reportTargetUser by remember { mutableStateOf<Pair<String, String>?>(null) }
    var hideMyNameInGroup by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    var reactStripMessageId by remember(viewModel.threadId) { mutableStateOf<String?>(null) }
    var replyingToMessage by remember(viewModel.threadId) { mutableStateOf<DirectMessage?>(null) }
    val composerFocusRequester = remember { FocusRequester() }
    var actionTargetMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var reactionUsersTarget by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var editingVoxMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var editingOwnMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var deletingVoxMessage by remember { mutableStateOf<DirectMessage?>(null) }
    var reportTargetMessage by remember { mutableStateOf<DirectMessage?>(null) }
    val globalReadReceiptsEnabled = remember(context) {
        DirectMessageNotificationPrefs.isReadReceiptsEnabled(context)
    }

    fun handleDmBack() {
        val isOwnVideoFloating = com.example.media.GlobalFloatingVideoManager.activeSession.value?.let {
            it.sourceType == com.example.media.FloatingVideoSourceType.DM &&
                it.sourceId == viewModel.threadId &&
                it.targetUserId == viewModel.currentUserId
        } == true
        when {
            peekStoryGroup != null -> peekStoryGroup = null
            profilePeekUserId != null -> profilePeekUserId = null
            photoLongPressMessage != null -> photoLongPressMessage = null
            showQuickVolumeControl -> showQuickVolumeControl = false
            activeViewOnceSnapMessage != null -> activeViewOnceSnapMessage = null
            activeQuickVideoMessage != null -> activeQuickVideoMessage = null
            showQuickSnapCameraMenu -> showQuickSnapCameraMenu = false
            fullScreenPhotoBase64 != null -> fullScreenPhotoBase64 = null
            showUserListDrawer -> showUserListDrawer = false
            showTopActionsPanel -> showTopActionsPanel = false
            showQuickThumbEmojiPicker -> showQuickThumbEmojiPicker = false
            reactStripMessageId != null -> reactStripMessageId = null
            replyingToMessage != null -> replyingToMessage = null
            isCamActive && !isOwnVideoFloating -> showActiveVideoBackGuardDialog = true
            else -> onBack()
        }
    }

    BackHandler {
        handleDmBack()
    }

    // Live Walkie-Talkie PTT state (synced across both users via Firestore + LivePttSessionManager)
    val pttActiveThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val pttIsConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val pttIsConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val pttIsTransmitting by LivePttSessionManager.isTransmitting.collectAsStateWithLifecycle()
    val pttRemoteSpeaker by LivePttSessionManager.remoteSpeakingName.collectAsStateWithLifecycle()
    val pttElapsedSec by LivePttSessionManager.transmittingElapsedSec.collectAsStateWithLifecycle()
    val pttMaxSec by LivePttSessionManager.maxPttSeconds.collectAsStateWithLifecycle()
    val isFloatingPttEnabled by LivePttSessionManager.isFloatingPttEnabled.collectAsStateWithLifecycle()
    val isLockScreenPttEnabled by LivePttSessionManager.isLockScreenPttEnabled.collectAsStateWithLifecycle()
    val isVolumeDownPttEnabled by LivePttSessionManager.isVolumeDownPttEnabled.collectAsStateWithLifecycle()
    val floatingDockedThreadId by LivePttSessionManager.floatingButtonDockedThreadId.collectAsStateWithLifecycle()
    val activePttTheme by LivePttSessionManager.activePttTheme.collectAsStateWithLifecycle()
    val isGlobalPttVttEnabled by LivePttSessionManager.isPttVoiceToTextEnabled.collectAsStateWithLifecycle()
    val volumeDownVttTargetThreadId by LivePttSessionManager.volumeDownVttTargetThreadId.collectAsStateWithLifecycle()
    val isVolumeDownVoiceNoteEnabledGlobal by LivePttSessionManager.isVolumeDownVoiceNoteEnabled.collectAsStateWithLifecycle()
    val volumeDownVoiceNoteTargetThreadId by LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.collectAsStateWithLifecycle()
    val livePttTranscript by LivePttSessionManager.livePttTranscript.collectAsStateWithLifecycle()
    val lastPttTranscriptFeedback by LivePttSessionManager.lastPttTranscriptFeedback.collectAsStateWithLifecycle()
    val pttVttTargetThreadId by LivePttSessionManager.vttTargetThreadId.collectAsStateWithLifecycle()
    val isVoiceToTextOnlyTransmitting by LivePttSessionManager.isVoiceToTextOnlyTransmitting.collectAsStateWithLifecycle()
    val isVttFinalizing by LivePttSessionManager.isVttFinalizing.collectAsStateWithLifecycle()
    val isSpeechRecognizerReady by LivePttSessionManager.isSpeechRecognizerReady.collectAsStateWithLifecycle()
    val speechRmsLevel by LivePttSessionManager.speechRmsLevel.collectAsStateWithLifecycle()
    val remoteCallSpeakerName by viewModel.remoteCallSpeakerName.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        LivePttSessionManager.syncAudioPrefs(context)
    }

    LaunchedEffect(lastPttTranscriptFeedback) {
        val feedback = lastPttTranscriptFeedback
        if (!feedback.isNullOrBlank()) {
            // Do not pop a top notification overlay during DM PTT Voice-to-Text;
            // the transcript and sent message appear directly inside the chat.
            LivePttSessionManager.clearPttTranscriptFeedback()
        }
    }
    val pttActiveSessions by LivePttSessionManager.activePttSessions.collectAsStateWithLifecycle()
    val thisThreadPttSession = remember(pttActiveSessions, viewModel.threadId) {
        pttActiveSessions.firstOrNull { it.threadId == viewModel.threadId }
    }
    val myEffectiveName = userProfile.effectiveDisplayName().ifBlank { "Member" }
    val myDisplayedStaffTier = userProfile.displayedStaffTier(myStaffTier)
    val myMaxPttSeconds = userProfile.pttMaxDurationSeconds(myStaffTier)
    val myMaxVoiceNoteSeconds: Int? = userProfile.voiceNoteMaxDurationSeconds(myStaffTier)
    val myVoiceNoteBadgeLabel = userProfile.voiceNoteDurationBadgeLabel(myStaffTier)
    val isThisThreadLivePttConnected = (pttActiveThreadId == viewModel.threadId && pttIsConnected) ||
        (thisThreadPttSession?.isConnected == true)
    val isThisThreadLivePttConnecting = (pttActiveThreadId == viewModel.threadId && pttIsConnecting) ||
        (thisThreadPttSession?.isConnecting == true)
    val isThisThreadTransmitting = pttIsTransmitting &&
        (pttActiveThreadId == viewModel.threadId || pttVttTargetThreadId == viewModel.threadId)
    val isThisThreadVttFinalizing = isVttFinalizing &&
        (pttVttTargetThreadId == viewModel.threadId || pttActiveThreadId == viewModel.threadId)
    val thisThreadRemoteSpeaker = if (pttActiveThreadId == viewModel.threadId) {
        pttRemoteSpeaker
    } else {
        thisThreadPttSession?.remoteSpeakerName
    }

    var canDrawFloatingOverlay by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawFloatingOverlay =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Voice Note Recording & Playback State
    val voiceRecorder = remember { VoiceNoteRecorder(context) }
    val voicePlayer = remember { VoiceNotePlayer(context) }
    val heardClipIds by remember(viewModel.currentUserId) {
        com.example.media.PttReplayPrefs.heardClipIdsFlow(context, viewModel.currentUserId)
    }.collectAsStateWithLifecycle()
    var isRecordingVoiceNote by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    val playingVoiceMessageId by voicePlayer.playingMessageId.collectAsStateWithLifecycle()
    val playingVoiceDurationMs by voicePlayer.playingDurationMs.collectAsStateWithLifecycle()
    val voicePlaybackProgress by voicePlayer.progressFraction.collectAsStateWithLifecycle()

    fun cancelVoiceNoteRecording() {
        voiceRecorder.cancel()
        isRecordingVoiceNote = false
        recordingSeconds = 0
    }

    fun stopAndSendVoiceNote() {
        if (!isRecordingVoiceNote) return
        isRecordingVoiceNote = false
        recordingSeconds = 0
        scope.launch {
            val note = voiceRecorder.stopAndEncode()
            if (note != null) {
                val caption = composerText.trim()
                composerText = ""
                viewModel.sendMessage(
                    senderName = myEffectiveName,
                    senderTier = myStaffTier,
                    text = caption,
                    audioBase64 = note.audioBase64,
                    audioDurationSec = note.durationSec,
                    hideSenderName = hideMyNameInGroup && ((threadState as? UiState.Success)?.data?.let { it.isGroup && !it.anonymousModeDisabled } == true),
                    displayedSenderTier = myDisplayedStaffTier
                )
            } else {
                snackbarHostState.showTopMessage("Recording was too short or could not be saved.")
            }
        }
    }

    fun startVoiceNoteRecording() {
        val (canSendVn, vnReason) = com.example.media.UsageQuotaManager.canSendVoiceNote(triggerPrompt = true)
        if (!canSendVn) {
            scope.launch {
                snackbarHostState.showTopMessage(vnReason ?: "You've reached your monthly voice note limit.")
            }
            return
        }
        voicePlayer.stop()
        com.example.media.VoiceNoteAutoPlayManager.stopCurrentPlayback(clearQueue = false)
        if (voiceRecorder.startRecording(
                maxDurationSeconds = myMaxVoiceNoteSeconds,
                onMaxLimitReached = { stopAndSendVoiceNote() }
            )
        ) {
            recordingSeconds = 0
            isRecordingVoiceNote = true
        } else {
            scope.launch {
                snackbarHostState.showTopMessage("Could not start voice note recording.")
            }
        }
    }

    LaunchedEffect(isRecordingVoiceNote) {
        com.example.media.VoiceNoteAutoPlayManager.setUiRecordingVoiceNote(isRecordingVoiceNote)
    }
    DisposableEffect(Unit) {
        onDispose {
            com.example.media.VoiceNoteAutoPlayManager.setUiRecordingVoiceNote(false)
        }
    }

    LaunchedEffect(isRecordingVoiceNote, myMaxVoiceNoteSeconds) {
        if (isRecordingVoiceNote) {
            val maxSec = myMaxVoiceNoteSeconds
            while (isRecordingVoiceNote && (maxSec == null || recordingSeconds < maxSec)) {
                delay(1000L)
                if (isRecordingVoiceNote) {
                    recordingSeconds += 1
                }
            }
            if (isRecordingVoiceNote && maxSec != null) {
                when {
                    maxSec <= UserProfile.FREE_VOICE_NOTE_MAX_SECONDS -> {
                        snackbarHostState.showTopMessage("Free members have 15s voice notes (500/mo). Upgrade to VOX Pro for 1-min or VIP Pro for 2-min unlimited voice notes!")
                    }
                    maxSec <= UserProfile.PRO_VOICE_NOTE_MAX_SECONDS -> {
                        snackbarHostState.showTopMessage("VOX Pro voice notes are up to 1 minute (1,500/mo). Upgrade to VIP Pro for 2-minute unlimited voice notes!")
                    }
                    else -> {
                        snackbarHostState.showTopMessage("2-minute VIP Pro voice note limit reached — sending now.")
                    }
                }
                stopAndSendVoiceNote()
            }
        }
    }

    val cameraSnapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                isEncodingSnap = true
                val encoded = encodeBitmapToBase64Jpeg(bitmap)
                isEncodingSnap = false
                if (!encoded.isNullOrBlank()) {
                    draftSnapBase64 = encoded
                } else {
                    snackbarHostState.showTopMessage("Could not prepare snapped photo.")
                }
            }
        }
    }

    val galleryPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingSnap = true
                val encoded = encodeImageUriToBase64Jpeg(
                    context = context,
                    uri = uri,
                    squareCrop = false,
                    maxBase64Chars = 440_000
                )
                isEncodingSnap = false
                if (!encoded.isNullOrBlank()) {
                    draftSnapBase64 = encoded
                }
            }
        }
    }

    DisposableEffect(
        viewModel.threadId,
        myEffectiveName,
        myStaffTier,
        myDisplayedStaffTier,
        hideMyNameInGroup
    ) {
        val activeTid = viewModel.threadId
        LivePttSessionManager.onDeliverVttMessage = { targetTid, spoken ->
            if (targetTid == activeTid) {
                val activeThread = (threadState as? UiState.Success)?.data
                viewModel.sendMessage(
                    senderName = myEffectiveName,
                    senderTier = myStaffTier,
                    text = "🎙️ $spoken".take(490),
                    hideSenderName = activeThread != null &&
                        activeThread.isGroup &&
                        !activeThread.anonymousModeDisabled &&
                        hideMyNameInGroup,
                    displayedSenderTier = myDisplayedStaffTier
                )
                true
            } else {
                false
            }
        }
        onDispose {
            LivePttSessionManager.onDeliverVttMessage = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingMicAction ?: "VOICE_CALL"
        pendingMicAction = null
        if (granted) {
            when (action) {
                "VOICE_NOTE" -> startVoiceNoteRecording()
                "VOL_DOWN_VOICE_NOTE" -> {
                    scope.launch {
                        snackbarHostState.showTopMessage("Microphone ready! Press or hold Volume Down to record a voice note.")
                    }
                }
                "PTT_VTT" -> {
                    scope.launch {
                        snackbarHostState.showTopMessage("Microphone ready! Tap or hold the PTT button to send Voice-to-Text.")
                    }
                }
                "LOCK_SCREEN_PTT" -> {
                    val activeThread = (threadState as? UiState.Success)?.data
                    if (activeThread != null) {
                        LivePttSessionManager.armLockScreenPttStandby(
                            context = context,
                            threadId = activeThread.id,
                            peerName = activeThread.displayTitle(viewModel.currentUserId),
                            myUserId = viewModel.currentUserId,
                            myDisplayName = myEffectiveName,
                            hasOtherLiveListener = activeThread.hasAnyLiveAudioListenerOtherThan(viewModel.currentUserId),
                            senderSelfVttOn = activeThread.isPttVoiceToTextEnabledFor(viewModel.currentUserId)
                        )
                    }
                    scope.launch {
                        snackbarHostState.showTopMessage("Lock-Screen PTT armed! Lock your screen to use PTT controls.")
                    }
                }
                "PTT" -> {
                    val activeThread = (threadState as? UiState.Success)?.data
                    val optedIn = activeThread != null &&
                        LivePttSessionManager.isUserOptedInPttForThread(activeThread.id)
                    if (activeThread != null && optedIn && activeThread.isMutualPttActive(viewModel.currentUserId)) {
                        LivePttSessionManager.ensureConnected(
                            context = context,
                            threadId = activeThread.id,
                            peerName = activeThread.displayTitle(viewModel.currentUserId),
                            myUserId = viewModel.currentUserId,
                            myDisplayName = myEffectiveName
                        )
                    } else if (activeThread != null && optedIn && isLockScreenPttEnabled) {
                        LivePttSessionManager.armLockScreenPttStandby(
                            context = context,
                            threadId = activeThread.id,
                            peerName = activeThread.displayTitle(viewModel.currentUserId),
                            myUserId = viewModel.currentUserId,
                            myDisplayName = myEffectiveName,
                            hasOtherLiveListener = activeThread.hasAnyLiveAudioListenerOtherThan(viewModel.currentUserId),
                            senderSelfVttOn = activeThread.isPttVoiceToTextEnabledFor(viewModel.currentUserId)
                        )
                    }
                    scope.launch {
                        snackbarHostState.showTopMessage("Microphone ready! Tap or hold Push to Talk to start.")
                    }
                }
                "VIDEO_AUDIO_ACCEPT" -> viewModel.acceptVideoCallAudioTransmit(myEffectiveName)
                "PEER_AUDIO_JOIN_ACCEPT" -> viewModel.clearPendingPeerAudioJoinPromptAndAccept(myEffectiveName)
                "PREJOIN_VIDEO_AND_AUDIO" -> {
                    val req = pendingPreJoinMicRequest
                    pendingPreJoinMicRequest = null
                    if (req != null) {
                        val (uid, name, modeFlag) = req
                        if (modeFlag == "FLOAT") {
                            com.example.media.GlobalFloatingVideoManager.clearFloatingStateOnly(viewModel.threadId)
                        }
                        if (uid !in dmViewedCameraUserIds && dmViewedCameraUserIds.size < MAX_VIEWED_CAMERAS) {
                            dmViewedCameraUserIds = dmViewedCameraUserIds + uid
                        }
                        dmStageExpanded = true
                        viewModel.startWatchingVideo(
                            broadcasterUid = uid,
                            broadcasterName = name,
                            viewerName = myEffectiveName,
                            viewerTier = myStaffTier,
                            displayedTier = myDisplayedStaffTier,
                            isAlreadyInPttLive = false,
                            keepPttActive = false,
                            joinMode = DmVideoJoinMode.VIDEO_AND_AUDIO
                        )
                    }
                }
                "PREJOIN_AUDIO_ONLY" -> {
                    pendingPreJoinMicRequest = null
                    viewModel.joinAudioOnlyOnThread(myEffectiveName)
                }
                else -> viewModel.toggleCallMic(myEffectiveName)
            }
        } else {
            if (action == "VIDEO_AUDIO_ACCEPT") {
                viewModel.declineVideoCallAudioTransmit(
                    customNotice = "Microphone permission denied — staying in listen-only mode."
                )
            } else if (action == "PEER_AUDIO_JOIN_ACCEPT") {
                viewModel.clearPendingPeerAudioJoinPromptListenOnly()
            } else if (action == "PREJOIN_VIDEO_AND_AUDIO") {
                val req = pendingPreJoinMicRequest
                pendingPreJoinMicRequest = null
                if (req != null) {
                    val (uid, name, _) = req
                    if (uid !in dmViewedCameraUserIds && dmViewedCameraUserIds.size < MAX_VIEWED_CAMERAS) {
                        dmViewedCameraUserIds = dmViewedCameraUserIds + uid
                    }
                    dmStageExpanded = true
                    viewModel.startWatchingVideo(
                        broadcasterUid = uid,
                        broadcasterName = name,
                        viewerName = myEffectiveName,
                        viewerTier = myStaffTier,
                        displayedTier = myDisplayedStaffTier,
                        isAlreadyInPttLive = false,
                        keepPttActive = false,
                        joinMode = DmVideoJoinMode.VIDEO_ONLY
                    )
                }
                scope.launch {
                    snackbarHostState.showTopMessage("Microphone permission denied — watching video with audio off.")
                }
            } else if (action == "PREJOIN_AUDIO_ONLY") {
                pendingPreJoinMicRequest = null
                scope.launch {
                    snackbarHostState.showTopMessage("Microphone permission is needed to join audio.")
                }
            } else {
                scope.launch {
                    snackbarHostState.showTopMessage(
                        when (action) {
                            "VOICE_NOTE" -> "Microphone permission is needed to send voice notes."
                            "PTT", "PTT_VTT", "LOCK_SCREEN_PTT" -> "Microphone permission is needed for Push to Talk."
                            else -> "Microphone permission is needed for private voice calls."
                        }
                    )
                }
            }
        }
    }

    fun launchSystemVoiceToTextPrompt() {
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            pendingMicAction = "PTT_VTT"
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        val activeThread = (threadState as? UiState.Success)?.data
        val targetThreadId = activeThread?.id?.ifBlank { viewModel.threadId } ?: viewModel.threadId
        val targetPeerName = activeThread?.displayTitle(viewModel.currentUserId) ?: "Private Chat"
        if (LivePttSessionManager.isTransmitting.value &&
            LivePttSessionManager.isVoiceToTextOnlyTransmitting.value
        ) {
            LivePttSessionManager.setTransmitting(
                context = context,
                transmitting = false,
                threadId = targetThreadId,
                peerName = targetPeerName,
                myUserId = viewModel.currentUserId,
                myDisplayName = myEffectiveName,
                forceVoiceToTextOnly = true,
                keepListeningIfNotReady = false
            )
            return
        }
        if (LivePttSessionManager.isInlineSpeechRecognitionAvailable(context)) {
            LivePttSessionManager.setTransmitting(
                context = context,
                transmitting = true,
                threadId = targetThreadId,
                peerName = targetPeerName,
                myUserId = viewModel.currentUserId,
                myDisplayName = myEffectiveName,
                forceVoiceToTextOnly = true
            )
        } else {
            scope.launch {
                snackbarHostState.showTopMessage("On-device voice-to-text is not available on this device.")
            }
        }
    }

    fun launchOneTapVoiceToText() {
        launchSystemVoiceToTextPrompt()
    }

    var pendingVideoAutoConnectVoice by remember { mutableStateOf(false) }
    var pendingVideoKeepPttActive by remember { mutableStateOf(false) }

    val videoCallPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val wantAutoVoice = pendingVideoAutoConnectVoice
        val keepPtt = pendingVideoKeepPttActive
        pendingVideoAutoConnectVoice = false
        pendingVideoKeepPttActive = false
        val camGranted = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (camGranted) {
            if (wantAutoVoice && !keepPtt && !micGranted) {
                scope.launch {
                    snackbarHostState.showTopMessage("Microphone permission denied — starting video without live voice audio.")
                }
            }
            viewModel.toggleCallVideo(
                myName = myEffectiveName,
                myTier = myStaffTier,
                displayedTier = myDisplayedStaffTier,
                autoConnectVoiceAudio = !keepPtt && wantAutoVoice && micGranted,
                keepPttActive = keepPtt
            )
        } else {
            scope.launch { snackbarHostState.showTopMessage("Camera permission is required for video calls.") }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingCameraAction
        pendingCameraAction = null
        if (granted) {
            when (action) {
                "VIDEO_CALL" -> viewModel.toggleCallVideo(
                    myName = myEffectiveName,
                    myTier = myStaffTier,
                    displayedTier = myDisplayedStaffTier,
                    autoConnectVoiceAudio = false
                )
                "SNAP_PHOTO" -> cameraSnapLauncher.launch(null)
            }
        } else {
            scope.launch { snackbarHostState.showTopMessage("Camera permission is required for video calls and snaps.") }
        }
    }

    val subPttDisabled = userProfile.companySubAccount && myCompanySubAccount?.pttEnabled == false
    val subMsgDisabled = userProfile.companySubAccount && myCompanySubAccount?.messagingEnabled == false
    val subMicDisabled = userProfile.companySubAccount && myCompanySubAccount?.micEnabled == false
    val subVideoDisabled = userProfile.companySubAccount && myCompanySubAccount?.videoEnabled == false

    LaunchedEffect(subMicDisabled, subVideoDisabled, subPttDisabled) {
        viewModel.forceStopDisabledSubAccountMedia(
            micDisabled = subMicDisabled,
            videoDisabled = subVideoDisabled
        )
        if ((subPttDisabled || subMicDisabled) && LivePttSessionManager.activeThreadId.value == viewModel.threadId) {
            LivePttSessionManager.disconnect(context)
        }
    }

    fun requestMicCallToggle() {
        if (subMicDisabled) {
            scope.launch { snackbarHostState.showTopMessage("Your microphone has been disabled by your company owner.") }
            return
        }
        if (!myStaffTier.isAdmin() && userProfile.disableMic) {
            scope.launch { snackbarHostState.showTopMessage("Microphone access is disabled on your account.") }
            return
        }
        if (!isMicActive) {
            val (callAllowed, blockReason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(viewModel.threadId)
            if (!callAllowed) {
                scope.launch {
                    snackbarHostState.showTopMessage(blockReason ?: "You can only be in 1 phone voice call at a time.")
                }
                return
            }
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.toggleCallMic(myEffectiveName)
        } else {
            pendingMicAction = "VOICE_CALL"
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestVoiceNoteStart() {
        if (subPttDisabled) {
            scope.launch { snackbarHostState.showTopMessage("Push-to-Talk has been disabled on your sub-account by your company owner.") }
            return
        }
        if (subMicDisabled) {
            scope.launch { snackbarHostState.showTopMessage("Your microphone has been disabled by your company owner.") }
            return
        }
        if (subMsgDisabled) {
            scope.launch { snackbarHostState.showTopMessage("Messaging has been disabled on your sub-account by your company owner.") }
            return
        }
        val currentThread = (threadState as? UiState.Success)?.data
        if (currentThread != null && (currentThread.isGroup || currentThread.participantIds.size > 2) &&
            !currentThread.isPttAllowedInGroup(viewModel.currentUserId, myStaffTier == StaffTier.ADMIN)
        ) {
            scope.launch {
                snackbarHostState.showTopMessage(
                    "Push-to-Talk in groups over ${DirectThread.PTT_ADMIN_SELECTION_THRESHOLD} users is restricted to speakers selected by the Group DM Admin."
                )
            }
            return
        }
        if (!myStaffTier.isAdmin() && userProfile.disableMic) {
            scope.launch { snackbarHostState.showTopMessage("Microphone access is disabled on your account.") }
            return
        }
        if (isInCall && isMicActive) {
            scope.launch { snackbarHostState.showTopMessage("Mute your live call mic first to record a voice note.") }
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceNoteRecording()
        } else {
            pendingMicAction = "VOICE_NOTE"
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun startDmVideoBroadcastNow(keepPttVideoOnly: Boolean) {
        // Start live video WITH user's audio when microphone is permitted on the account.
        val shouldAutoConnectVoice = !keepPttVideoOnly &&
            !subMicDisabled &&
            (myStaffTier.isAdmin() || !userProfile.disableMic)

        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

        if (camGranted && (!shouldAutoConnectVoice || micGranted)) {
            viewModel.toggleCallVideo(
                myName = myEffectiveName,
                myTier = myStaffTier,
                displayedTier = myDisplayedStaffTier,
                autoConnectVoiceAudio = shouldAutoConnectVoice,
                keepPttActive = keepPttVideoOnly
            )
        } else {
            val missingPermissions = buildList {
                if (!camGranted) add(Manifest.permission.CAMERA)
                if (shouldAutoConnectVoice && !micGranted) add(Manifest.permission.RECORD_AUDIO)
            }
            pendingVideoAutoConnectVoice = shouldAutoConnectVoice
            pendingVideoKeepPttActive = keepPttVideoOnly
            videoCallPermissionsLauncher.launch(missingPermissions.toTypedArray())
        }
    }

    fun requestVideoCallToggle() {
        if (subVideoDisabled) {
            scope.launch { snackbarHostState.showTopMessage("Video / camera access has been disabled on your sub-account by your company owner.") }
            return
        }
        if (!myStaffTier.isAdmin() && userProfile.disableVideo) {
            scope.launch { snackbarHostState.showTopMessage("Video calling is disabled on your account.") }
            return
        }
        if (isCamActive) {
            viewModel.toggleCallVideo(
                myName = myEffectiveName,
                myTier = myStaffTier,
                displayedTier = myDisplayedStaffTier,
                autoConnectVoiceAudio = false
            )
            return
        }
        val (callAllowed, blockReason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(viewModel.threadId)
        if (!callAllowed) {
            scope.launch {
                snackbarHostState.showTopMessage(blockReason ?: "You're already in another video/audio session. End that session first.")
            }
            return
        }
        val activeThreadNow = (threadState as? UiState.Success)?.data
        val isPttLiveWithThisDm = (pttActiveThreadIdGlobal == viewModel.threadId && (pttIsConnectedGlobal || pttIsConnectingGlobal)) ||
            isThisThreadLivePttConnected ||
            isThisThreadLivePttConnecting ||
            (LivePttSessionManager.isUserOptedInPttForThread(viewModel.threadId) &&
                activeThreadNow?.isPttEnabledFor(viewModel.currentUserId) == true &&
                activeThreadNow.hasAnyLiveAudioListenerOtherThan(viewModel.currentUserId))
        if (isAnyPttLiveActive || isPttLiveWithThisDm) {
            val targetPttTid = pttActiveThreadIdGlobal?.takeIf { it.isNotBlank() } ?: viewModel.threadId
            LivePttSessionManager.endPttSessionAndDisableInThread(
                context = context,
                threadId = targetPttTid,
                disconnectAllDmThreads = true,
                notifyDmUsers = true,
                senderDisplayNameOverride = myEffectiveName,
                senderTierOverride = myDisplayedStaffTier
            )
            if (isPttLiveWithThisDm) {
                viewModel.setPttEnabled(false, isAdmin = myStaffTier == StaffTier.ADMIN)
            }
        }
        startDmVideoBroadcastNow(keepPttVideoOnly = false)
    }

    fun requestCameraSnap() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraSnapLauncher.launch(null)
        } else {
            pendingCameraAction = "SNAP_PHOTO"
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val isAdminUpdated = androidx.compose.runtime.rememberUpdatedState(myStaffTier == StaffTier.ADMIN)
    DisposableEffect(viewModel.threadId) {
        VoxStageNotificationState.activeDmThreadId = viewModel.threadId
        DirectMessageNotificationHelper.cancelThreadNotification(context, viewModel.threadId)
        onDispose {
            voiceRecorder.cancel()
            voicePlayer.release()
            viewModel.purgeReadExpiredMessagesOnExit(isAdmin = isAdminUpdated.value)
            if (VoxStageNotificationState.activeDmThreadId == viewModel.threadId) {
                VoxStageNotificationState.activeDmThreadId = null
            }
        }
    }

    val thread = (threadState as? UiState.Success)?.data
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val pinnedMessageIds = remember(thread?.pinnedMessageId, thread?.pinnedMessageIds) {
        thread?.allPinnedMessageIds().orEmpty()
    }
    val pinnedMessageIdSet = remember(pinnedMessageIds) { pinnedMessageIds.toSet() }
    var showPinnedMessagesDialog by remember(viewModel.threadId) { mutableStateOf(false) }
    val hasMessages = messages.isNotEmpty()
    val hasDisappearingMessages = remember(messages) { messages.any { it.isDisappearing() } }
    var expiryClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Snapshot the first loaded thread metadata BEFORE markReadIfNeeded clears the user's unread flag,
    // so the last 5 unread messages stay visible while the user reads them during this open chat session.
    val entryThreadRef = remember(viewModel.threadId) { arrayOfNulls<DirectThread>(1) }
    if (entryThreadRef[0] == null && thread != null) {
        entryThreadRef[0] = thread
    }
    var sessionRetainedUnreadIds by remember(viewModel.threadId) { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(thread?.id, messages) {
        if (messages.isNotEmpty()) {
            val fromEntry = DirectMessage.computeUnreadProtectedTailIds(
                messages = messages,
                thread = entryThreadRef[0] ?: thread,
                currentUserId = viewModel.currentUserId,
                nowMs = System.currentTimeMillis(),
                includeRemoteReadGrace = false
            )
            if (fromEntry.isNotEmpty() && !sessionRetainedUnreadIds.containsAll(fromEntry)) {
                sessionRetainedUnreadIds = sessionRetainedUnreadIds + fromEntry
            }
        }
    }

    val unreadProtectedMessageIds = remember(
        thread?.id,
        thread?.participantIds,
        thread?.unreadByUserIds,
        thread?.readTimestampsByUserId,
        messages,
        expiryClockMs,
        viewModel.currentUserId,
        sessionRetainedUnreadIds
    ) {
        val currentProtected = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = thread,
            currentUserId = viewModel.currentUserId,
            nowMs = expiryClockMs,
            includeRemoteReadGrace = true
        )
        val entryProtected = DirectMessage.computeUnreadProtectedTailIds(
            messages = messages,
            thread = entryThreadRef[0],
            currentUserId = viewModel.currentUserId,
            nowMs = expiryClockMs,
            includeRemoteReadGrace = false
        )
        currentProtected + entryProtected + sessionRetainedUnreadIds
    }

    LaunchedEffect(hasMessages, hasDisappearingMessages) {
        if (hasMessages) {
            val tickMs = if (hasDisappearingMessages) 1000L else 15_000L
            while (true) {
                expiryClockMs = System.currentTimeMillis()
                delay(tickMs)
            }
        }
    }

    LaunchedEffect(thread?.id, messages, pinnedMessageIdSet, unreadProtectedMessageIds, myStaffTier, expiryClockMs) {
        if (thread != null && messages.isNotEmpty()) {
            viewModel.purgeExpiredSentMessages(
                messages = messages,
                pinnedMessageIds = pinnedMessageIdSet,
                sessionProtectedIds = unreadProtectedMessageIds,
                isAdmin = myStaffTier == StaffTier.ADMIN,
                nowMs = expiryClockMs
            )
        }
    }

    LaunchedEffect(thread?.id, messages) {
        if (thread != null && messages.isNotEmpty()) {
            viewModel.purgeConsumedViewOnceSnapsIfNeeded(
                messages = messages,
                isGroup = thread.isGroup
            )
        }
    }

    val visibleMessages = remember(
        thread?.id,
        thread?.isGroup,
        messages,
        pinnedMessageIdSet,
        unreadProtectedMessageIds,
        expiryClockMs,
        viewModel.currentUserId
    ) {
        val isGroupThread = thread?.isGroup == true
        messages.filterNot { msg ->
            val isPinned = pinnedMessageIdSet.contains(msg.id)
            val isUnreadProtected = unreadProtectedMessageIds.contains(msg.id)
            val shouldHideExpired = thread != null && !isUnreadProtected && msg.isExpired(expiryClockMs, isPinned = isPinned)
            val isConsumedOwnViewOnce = msg.senderId == viewModel.currentUserId &&
                msg.isViewOnceConsumedForSender(isGroupThread)
            val trimmedText = msg.text.trim()
            val isStaffHelpPresenceNotice = msg.isSupportHandoffNotice() && (
                trimmedText.contains("(admin)", ignoreCase = true) ||
                    trimmedText.contains("(support)", ignoreCase = true)
                )
            msg.isHiddenFor(viewModel.currentUserId) ||
                isConsumedOwnViewOnce ||
                shouldHideExpired ||
                (msg.isSystemNotice() && !isStaffHelpPresenceNotice && (
                    trimmedText.endsWith("entered the chat", ignoreCase = true) ||
                        trimmedText.endsWith("exited the chat", ignoreCase = true)
                    ))
        }
    }

    val isMyChatReadReceiptsEnabled = globalReadReceiptsEnabled &&
        (thread?.isReadReceiptsEnabledFor(viewModel.currentUserId) != false)

    LaunchedEffect(
        thread?.id,
        messagesState !is UiState.Loading,
        thread?.unreadByUserIds,
        thread?.updatedAt,
        thread?.lastPriorityChirpAtMillis,
        thread?.lastPriorityChirpAcknowledgedBy,
        thread?.lastAlertAtMillis,
        thread?.lastBeepAtMillis,
        thread?.lastGroupAlertAtMillis,
        isMyChatReadReceiptsEnabled
    ) {
        if (thread != null) {
            DirectMessageNotificationHelper.clearChirpForThread(
                context = context,
                userId = viewModel.currentUserId,
                thread = thread
            )
        }
        if (messagesState !is UiState.Loading) {
            viewModel.markReadIfNeeded(thread, sendReadReceipt = isMyChatReadReceiptsEnabled)
        }
    }

    var hasInitialMessageScroll by remember(viewModel.threadId) { mutableStateOf(false) }
    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            if (!hasInitialMessageScroll) {
                hasInitialMessageScroll = true
                listState.scrollToItem(visibleMessages.lastIndex)
            } else {
                listState.animateScrollToItem(visibleMessages.lastIndex)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showTopMessage(msg)
        }
    }

    val isGroup = thread?.isGroupConversation() == true
    val isVoxOfficial = thread?.voxOfficial == true
    val isGiftReceived = thread?.isGiftReceivedThread() == true
    val isCompanyOwnerMonitor = thread?.isCompanySubOneOnOne() == true &&
        thread.companyOwnerId == viewModel.currentUserId &&
        !thread.participantIds.contains(viewModel.currentUserId)
    val otherUid = if (isCompanyOwnerMonitor || isVoxOfficial) "" else thread?.otherUserId(viewModel.currentUserId).orEmpty()

    LaunchedEffect(
        thread?.id,
        isInvisibleOwnerMode,
        isCompanyOwnerMonitor,
        userProfile.effectiveDisplayName(),
        myStaffTier
    ) {
        viewModel.announceEnterIfNeeded(
            thread = thread,
            displayName = userProfile.effectiveDisplayName(),
            displayedTier = userProfile.displayedStaffTier(myStaffTier),
            isInvisible = isInvisibleOwnerMode || isCompanyOwnerMonitor || initialInvisibleOwnerMode
        )
    }
    val nowMillis = rememberPresenceClockMillis()
    val otherDirectoryEntry = remember(directoryEntries, otherUid) {
        directoryEntries.firstOrNull { it.userId == otherUid }
    }
    val resolvedOtherPhotoBase64 = remember(otherPhotoBase64, otherDirectoryEntry?.photoBase64) {
        otherDirectoryEntry?.photoBase64?.takeIf { it.isNotBlank() } ?: otherPhotoBase64
    }
    LaunchedEffect(Unit) {
        com.example.notifications.FriendCustomizationPrefs.ensureLoaded(context)
    }
    val friendNicknames by com.example.notifications.FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
    val friendCallRingtones by com.example.notifications.FriendCustomizationPrefs.callRingtones.collectAsStateWithLifecycle()
    val friendAlertChimes by com.example.notifications.FriendCustomizationPrefs.alertChimes.collectAsStateWithLifecycle()
    val _liveNames = com.example.ui.components.LocalLiveDisplayNamesByUserId.current
    val baseOtherName = when {
        isGiftReceived -> DirectThread.GIFT_RECEIVED_TITLE
        isVoxOfficial -> "VOX"
        isCompanyOwnerMonitor && thread != null -> {
            val nameA = com.example.ui.components.resolveLiveDisplayName(
                thread.userAId,
                thread.userAName.ifBlank { "Employee 1" }
            )
            val nameB = com.example.ui.components.resolveLiveDisplayName(
                thread.userBId,
                thread.userBName.ifBlank { "Employee 2" }
            )
            "$nameA & $nameB"
        }
        !isGroup && otherDirectoryEntry != null && otherDirectoryEntry.effectiveDisplayName().isNotBlank() ->
            otherDirectoryEntry.effectiveDisplayName()
        else -> thread?.displayTitle(viewModel.currentUserId) ?: "Private Chat"
    }
    val otherName = if (!isGroup && !isVoxOfficial && !isCompanyOwnerMonitor && otherUid.isNotBlank()) {
        com.example.notifications.FriendCustomizationPrefs.resolveDisplayName(
            nicknamesMap = friendNicknames,
            friendUserId = otherUid,
            fallbackName = baseOtherName
        )
    } else {
        baseOtherName
    }
    val hasFriendCustomization = !isGroup && otherUid.isNotBlank() && (
        friendNicknames.containsKey(otherUid) ||
            friendCallRingtones.containsKey(otherUid) ||
            friendAlertChimes.containsKey(otherUid)
        )
    val otherColorHex = thread?.otherColorHex(viewModel.currentUserId) ?: "#0088FF"
    val otherTierFromMessages = remember(messages, otherUid, isGroup, isCompanyOwnerMonitor, isVoxOfficial) {
        if (isGroup || isCompanyOwnerMonitor || isVoxOfficial || otherUid.isBlank()) {
            StaffTier.USER
        } else {
            messages.asReversed().firstNotNullOfOrNull { msg ->
                if (msg.senderId == otherUid) {
                    val t = msg.senderTierEnum()
                    if (t != StaffTier.USER) t else null
                } else {
                    null
                }
            } ?: StaffTier.USER
        }
    }
    val otherTier = when {
        isGroup || isCompanyOwnerMonitor || isVoxOfficial -> StaffTier.USER
        otherDirectoryEntry != null && otherDirectoryEntry.tierEnum() != StaffTier.USER -> otherDirectoryEntry.tierEnum()
        thread != null && thread.otherTier(viewModel.currentUserId) != StaffTier.USER -> thread.otherTier(viewModel.currentUserId)
        otherTierFromMessages != StaffTier.USER -> otherTierFromMessages
        otherDirectoryEntry != null -> otherDirectoryEntry.tierEnum()
        else -> thread?.otherTier(viewModel.currentUserId) ?: StaffTier.USER
    }
    val otherDisplayedStatus = if (!isGroup) {
        otherDirectoryEntry?.displayedStatusFor(
            viewerIsStaff = myStaffTier.isStaff(),
            nowMillis = nowMillis
        ) ?: PresenceStatus.OFFLINE
    } else {
        PresenceStatus.OFFLINE
    }
    val otherHidingTrueOnline = !isGroup && myStaffTier.isStaff() &&
        (otherDirectoryEntry?.isHidingTrueOnlineStatus(nowMillis) == true)
    val amIKicked = thread?.isUserKicked(viewModel.currentUserId) == true
    val directoryByUid = remember(directoryEntries) { directoryEntries.associateBy { it.userId } }
    val isAppStaff = myStaffTier.isStaff()
    val isGroupAdmin = thread?.isGroupAdmin(viewModel.currentUserId) == true
    val isGroupSupervisor = isGroup && (thread?.isGroupSupervisor(viewModel.currentUserId) == true)
    val isGroupSupport = isGroup && (thread?.isGroupSupport(viewModel.currentUserId) == true)
    val isGroupAdminOrAppAdmin = isGroup && (isGroupAdmin || myStaffTier == StaffTier.ADMIN)
    val isGroupDisabledByStaff = isGroup && (thread?.groupDisabled == true)
    val isStaffModMonitor = isAppStaff &&
        thread != null &&
        !thread.participantIds.contains(viewModel.currentUserId) &&
        !isCompanyOwnerMonitor &&
        !isVoxOfficial

    LaunchedEffect(thread?.id, thread?.staffHelpRequested, thread?.reportStaffAccessOpen, isInvisibleOwnerMode, isAppStaff, myStaffTier) {
        if (isStaffModMonitor && !isInvisibleOwnerMode && thread?.hasStaffAccessOpen() == true) {
            viewModel.recordVisibleStaffJoinIfNeeded(
                thread = thread,
                staffName = userProfile.effectiveDisplayName(),
                staffTier = myStaffTier,
                isStaff = isAppStaff
            )
        }
    }

    var sawStaffAccessOpen by remember(viewModel.threadId) { mutableStateOf(false) }
    LaunchedEffect(thread?.id, thread?.staffHelpRequested, thread?.reportStaffAccessOpen) {
        if (thread?.hasStaffAccessOpen() == true) {
            sawStaffAccessOpen = true
        }
    }

    var closedForResolvedHelp by remember(viewModel.threadId) { mutableStateOf(false) }
    LaunchedEffect(
        thread?.id,
        thread?.staffHelpRequested,
        thread?.reportStaffAccessOpen,
        isStaffModMonitor,
        hasServerVerifiedThreadSnapshot,
        sawStaffAccessOpen
    ) {
        if (isStaffModMonitor &&
            thread != null &&
            !thread.hasStaffAccessOpen() &&
            (hasServerVerifiedThreadSnapshot || sawStaffAccessOpen) &&
            !closedForResolvedHelp
        ) {
            closedForResolvedHelp = true
            Toast.makeText(
                context,
                "This DM help request is marked Resolved. Admin access is closed.",
                Toast.LENGTH_SHORT
            ).show()
            onBack()
        }
    }

    var wasActiveParticipant by remember(viewModel.threadId) { mutableStateOf(false) }
    LaunchedEffect(thread?.id, thread?.participantIds, viewModel.currentUserId) {
        if (thread != null && thread.participantIds.contains(viewModel.currentUserId)) {
            wasActiveParticipant = true
        }
    }

    var closedForRemoval by remember(viewModel.threadId) { mutableStateOf(false) }
    LaunchedEffect(
        threadState,
        thread?.id,
        thread?.participantIds,
        hasServerVerifiedThreadSnapshot,
        wasActiveParticipant,
        isStaffModMonitor,
        isCompanyOwnerMonitor,
        isVoxOfficial
    ) {
        if (closedForRemoval || isVoxOfficial || isCompanyOwnerMonitor || isStaffModMonitor) {
            return@LaunchedEffect
        }
        val removedFromParticipants = thread != null &&
            !thread.participantIds.contains(viewModel.currentUserId) &&
            (hasServerVerifiedThreadSnapshot || wasActiveParticipant)
        val lostAccessAfterMembership = wasActiveParticipant &&
            (threadState is UiState.Error || (threadState is UiState.Success && thread == null))
        if (removedFromParticipants || lostAccessAfterMembership) {
            closedForRemoval = true
            runCatching { LivePttSessionManager.disconnectThread(context, viewModel.threadId) }
            runCatching { com.example.media.PrivateVoiceCallSessionManager.endCallForThread(context, viewModel.threadId) }
            runCatching { viewModel.endCall() }
            runCatching { com.example.media.GlobalFloatingVideoManager.clearFloatingStateOnly(viewModel.threadId) }
            runCatching { com.example.data.DirectChatFastCache.removeThread(viewModel.currentUserId, viewModel.threadId) }
            runCatching { com.example.notifications.DirectMessageNotificationHelper.cancelThreadNotification(context, viewModel.threadId) }
            if (com.example.notifications.DirectMessageNotificationHelper.recentDmForLockScreen.value?.threadId == viewModel.threadId) {
                runCatching { com.example.notifications.DirectMessageNotificationHelper.clearRecentDm(context) }
            }
            Toast.makeText(
                context,
                "You were removed from this DM.",
                Toast.LENGTH_SHORT
            ).show()
            onBack()
        }
    }

    val canManageWorkOrders = false
    val canManageGroupDm = isGroup && (isGroupAdmin || isGroupSupport || isGroupSupervisor || isAppStaff)
    val requiresGroupPttSelection = isGroup && (thread?.requiresAdminPttSelection() == true)
    val canUseGroupPtt = !isGroup || thread == null ||
        thread.isPttAllowedInGroup(viewModel.currentUserId, myStaffTier == StaffTier.ADMIN)
    val amIBannedInGroup = isGroup && (thread?.isBannedInGroup(viewModel.currentUserId) == true)
    val amIBouncedInGroup = isGroup && (thread?.isBouncedInGroup(viewModel.currentUserId, nowMillis) == true)
    val amIMutedInGroup = isGroup && (thread?.isMutedInGroup(viewModel.currentUserId) == true)
    val isMessagingDisabledByStaff =
        userProfile.isFeatureRestricted(com.example.data.RestrictableFeature.DM, nowMillis)
    val localPttSuspendedUntilMs by LivePttSessionManager.pttSuspendedUntilMillis.collectAsStateWithLifecycle()
    val isPttDisabledByStaff = myStaffTier != StaffTier.ADMIN &&
        (userProfile.isFeatureRestricted(com.example.data.RestrictableFeature.PTT, nowMillis) ||
            localPttSuspendedUntilMs > nowMillis)
    val isGroupLockedOut = amIBannedInGroup || amIBouncedInGroup
    val iBlockedOther = !isGroup && (
        thread?.isBlockedBy(viewModel.currentUserId) == true ||
            (otherUid.isNotBlank() && userProfile.blockedUserIds.contains(otherUid))
        )
    val isBlockedThread = !isGroup && (thread?.hasAnyBlock() == true || iBlockedOther)
    val otherPaidPass = remember(paidDmMembersForMe, otherUid, isGroup) {
        if (!isGroup && otherUid.isNotBlank()) {
            paidDmMembersForMe.firstOrNull { it.senderId == otherUid && it.isCurrentlyAllowed() }
        } else null
    }
    val canKickOtherPaidMember = !isGroup && otherUid.isNotBlank() && !isBlockedThread &&
        (otherPaidPass != null || (userProfile.dmPolicyEnum() == DmPolicy.PAID && thread?.isUserKicked(otherUid) != true))
    val pendingDisablePttThreadIds by LivePttSessionManager.pendingDisablePttThreadIds.collectAsStateWithLifecycle()
    val isPttDisablingHere = thread?.id?.let { it in pendingDisablePttThreadIds } == true
    val userOptedInPttThreadIds by LivePttSessionManager.userOptedInPttThreadIds.collectAsStateWithLifecycle()
    val isUserOptedInPttHere = thread != null && thread.id in userOptedInPttThreadIds
    val isMyPttEnabled = !isPttDisablingHere && isUserOptedInPttHere && thread?.isPttEnabledFor(viewModel.currentUserId) == true
    val isOtherPttEnabled = !isPttDisablingHere && thread?.isOtherPttEnabled(viewModel.currentUserId) == true
    val isMyLiveAudioListenOn = !isPttDisablingHere && isUserOptedInPttHere && thread?.isPttListenOnlyEnabledFor(viewModel.currentUserId) == true
    val hasOtherLiveListener = thread?.hasAnyLiveAudioListenerOtherThan(viewModel.currentUserId) == true
    val blockedByGroupAdminTalking = thread?.isBlockedByGroupAdminTalking(
        uid = viewModel.currentUserId,
        isAppAdmin = myStaffTier == StaffTier.ADMIN
    ) == true
    val canMyAccountUsePtt = !isVoxOfficial && !amIKicked && !isBlockedThread && !isGroupLockedOut && !amIMutedInGroup &&
        !subPttDisabled && !subMicDisabled && !isPttDisabledByStaff && !(isGroupDisabledByStaff && !isAppStaff) &&
        canUseGroupPtt
    val canUseListenOnlyLiveAudio = !isVoxOfficial && !amIKicked && !isBlockedThread && !isGroupLockedOut &&
        !(isGroupDisabledByStaff && !isAppStaff)
    val isMutualPttActive = canMyAccountUsePtt && isMyPttEnabled && (
        hasOtherLiveListener ||
            isOtherPttEnabled ||
            (isGroupAdmin && isMyPttEnabled)
        )
    val watchingVideoUserId by viewModel.watchingVideoUserId.collectAsStateWithLifecycle()
    val globalFloatingVideo by com.example.media.GlobalFloatingVideoManager.activeSession.collectAsStateWithLifecycle()
    val pendingGlobalDockTarget by com.example.media.GlobalFloatingVideoManager.pendingDockTarget.collectAsStateWithLifecycle()
    val dmFloatingCameraUserIds = remember(globalFloatingVideo, viewModel.threadId) {
        globalFloatingVideo
            ?.takeIf {
                it.sourceType == com.example.media.FloatingVideoSourceType.DM &&
                    it.sourceId == viewModel.threadId
            }
            ?.floatingUserIds()
            .orEmpty()
    }
    LaunchedEffect(pendingGlobalDockTarget, viewModel.threadId) {
        val dockedUids = com.example.media.GlobalFloatingVideoManager.consumePendingDockListFor(viewModel.threadId)
        if (dockedUids.isNotEmpty()) {
            var updated = dmViewedCameraUserIds
            dockedUids.forEach { dockedUid ->
                if (dockedUid.isNotBlank() && dockedUid !in updated) {
                    updated = if (updated.size >= MAX_VIEWED_CAMERAS) {
                        updated.drop(1) + dockedUid
                    } else {
                        updated + dockedUid
                    }
                }
            }
            dmViewedCameraUserIds = updated
            dmStageExpanded = true
        }
    }

    val remoteVideoStreams by viewModel.remoteVideoStreams.collectAsStateWithLifecycle()

    val dmVideoStreamEntries = remember(
        thread,
        directoryByUid,
        userProfile,
        myEffectiveName,
        myStaffTier,
        viewModel.currentUserId,
        isCamActive,
        isMicActive,
        useFrontCamera,
        localVideoTrack,
        remoteVideoTracks,
        remoteVideoStreams
    ) {
        resolveDmVideoStreamEntries(
            thread = thread,
            directoryByUid = directoryByUid,
            userProfile = userProfile,
            myEffectiveName = myEffectiveName,
            myStaffTier = myStaffTier,
            currentUserId = viewModel.currentUserId,
            isCamActive = isCamActive,
            isMicActive = isMicActive,
            useFrontCamera = useFrontCamera,
            localVideoTrack = localVideoTrack,
            remoteVideoTracks = remoteVideoTracks,
            remoteVideoStreams = remoteVideoStreams
        )
    }

    val activeVideoBroadcasterIds = remember(dmVideoStreamEntries) {
        dmVideoStreamEntries.mapTo(mutableSetOf()) { it.userId }
    }

    fun closeSingleDmVideoCamera(targetUid: String? = null) {
        val closingUid = targetUid
            ?: dmViewedCameraUserIds.lastOrNull()
            ?: dmFloatingCameraUserIds.lastOrNull()
            ?: watchingVideoUserId
        val closingEntry = dmVideoStreamEntries.firstOrNull { it.userId == closingUid }
        val wasSingleSelf = closingUid == viewModel.currentUserId && dmViewedCameraUserIds.size <= 1
        if (closingUid != null) {
            dmViewedCameraUserIds = dmViewedCameraUserIds - closingUid
            if (closingUid in dmFloatingCameraUserIds) {
                com.example.media.GlobalFloatingVideoManager.removeCameraFromFloating(viewModel.threadId, closingUid)
            }
        }
        val remainingRemoteViewed = dmViewedCameraUserIds.any { it != viewModel.currentUserId } ||
            dmFloatingCameraUserIds.any { it != viewModel.currentUserId && it != closingUid }
        if (wasSingleSelf) {
            if (isCamActive) {
                viewModel.toggleCallVideo(
                    myName = myEffectiveName,
                    myTier = myStaffTier,
                    displayedTier = myDisplayedStaffTier
                )
            }
        } else if (!remainingRemoteViewed && ((closingUid != null && closingUid != viewModel.currentUserId) || watchingVideoUserId != null)) {
            viewModel.stopWatchingVideo(
                notifyStopped = true,
                viewerName = myEffectiveName,
                viewerTier = myStaffTier,
                displayedTier = myDisplayedStaffTier,
                broadcasterName = closingEntry?.displayName ?: otherName
            )
        }
    }

    fun closeAllDmVideoWindows() {
        val hadRemote = dmViewedCameraUserIds.any { it != viewModel.currentUserId } ||
            dmFloatingCameraUserIds.any { it != viewModel.currentUserId } ||
            watchingVideoUserId != null
        val closingName = dmVideoStreamEntries.firstOrNull { it.userId == watchingVideoUserId }?.displayName ?: otherName
        dmViewedCameraUserIds = emptyList()
        com.example.media.GlobalFloatingVideoManager.clearFloatingStateOnly(viewModel.threadId)
        if (hadRemote) {
            viewModel.stopWatchingVideo(
                notifyStopped = true,
                viewerName = myEffectiveName,
                viewerTier = myStaffTier,
                displayedTier = myDisplayedStaffTier,
                broadcasterName = closingName
            )
        }
    }

    fun openDmMiniVideoNow(
        uid: String,
        displayName: String,
        keepPttActive: Boolean,
        joinMode: DmVideoJoinMode = if (isMicActive) DmVideoJoinMode.VIDEO_AND_AUDIO else if (isListenOnlyVoiceCall) DmVideoJoinMode.LISTEN_ONLY else DmVideoJoinMode.VIDEO_ONLY
    ) {
        if (uid in dmFloatingCameraUserIds) {
            com.example.media.GlobalFloatingVideoManager.removeCameraFromFloating(viewModel.threadId, uid)
        }
        if (uid !in dmViewedCameraUserIds) {
            if (dmViewedCameraUserIds.size >= MAX_VIEWED_CAMERAS) {
                scope.launch {
                    snackbarHostState.showTopMessage("You can only view $MAX_VIEWED_CAMERAS cameras at a time. Close one first.")
                }
                return
            }
            dmViewedCameraUserIds = dmViewedCameraUserIds + uid
        }
        dmStageExpanded = true
        if (uid != viewModel.currentUserId) {
            viewModel.startWatchingVideo(
                broadcasterUid = uid,
                broadcasterName = displayName,
                viewerName = myEffectiveName,
                viewerTier = myStaffTier,
                displayedTier = myDisplayedStaffTier,
                isAlreadyInPttLive = keepPttActive,
                keepPttActive = keepPttActive,
                joinMode = joinMode
            )
        } else if (watchingVideoUserId != null && dmViewedCameraUserIds.none { it != viewModel.currentUserId }) {
            viewModel.stopWatchingVideo()
        }
    }

    fun popOutDmFloatingVideoNow(
        uid: String,
        displayName: String,
        keepPttActive: Boolean,
        joinMode: DmVideoJoinMode = if (isMicActive) DmVideoJoinMode.VIDEO_AND_AUDIO else if (isListenOnlyVoiceCall) DmVideoJoinMode.LISTEN_ONLY else DmVideoJoinMode.VIDEO_ONLY
    ) {
        if (uid != viewModel.currentUserId && watchingVideoUserId != uid) {
            viewModel.startWatchingVideo(
                broadcasterUid = uid,
                broadcasterName = displayName,
                viewerName = myEffectiveName,
                viewerTier = myStaffTier,
                displayedTier = myDisplayedStaffTier,
                isAlreadyInPttLive = keepPttActive,
                keepPttActive = keepPttActive,
                joinMode = joinMode
            )
        } else if (uid == viewModel.currentUserId && watchingVideoUserId != null && dmViewedCameraUserIds.none { it != viewModel.currentUserId }) {
            viewModel.stopWatchingVideo()
        }
        val targetEntry = dmVideoStreamEntries.firstOrNull { it.userId == uid }
        val matchedStreamId = targetEntry?.remoteTrack?.let { targetTrack ->
            remoteVideoStreams.firstOrNull { it.track === targetTrack }?.identity
        }.orEmpty()
        com.example.media.GlobalFloatingVideoManager.startFloatingFromDm(
            com.example.media.FloatingVideoSession(
                sourceType = com.example.media.FloatingVideoSourceType.DM,
                sourceId = viewModel.threadId,
                sourceTitle = otherName,
                targetUserId = uid,
                matchedStreamIdentity = matchedStreamId,
                displayName = targetEntry?.displayName ?: displayName,
                avatarColorHex = targetEntry?.avatarColorHex ?: "#0088FF",
                staffTier = targetEntry?.staffTier ?: StaffTier.USER,
                isSelf = uid == viewModel.currentUserId,
                viewerUserId = viewModel.currentUserId,
                viewerDisplayName = myEffectiveName,
                viewerStaffTier = myStaffTier,
                viewerDisplayedTier = myDisplayedStaffTier,
                useFrontCamera = useFrontCamera
            )
        )
        dmViewedCameraUserIds = dmViewedCameraUserIds - uid
        dmStageExpanded = true
    }

    fun popOutDmFloatingBlockNow(blockEntries: List<RoomVideoStreamEntry>) {
        val capped = blockEntries.take(MAX_VIEWED_CAMERAS)
        if (capped.isEmpty()) return
        if (capped.size == 1) {
            val single = capped.first()
            popOutDmFloatingVideoNow(
                uid = single.userId,
                displayName = single.displayName,
                keepPttActive = false
            )
            return
        }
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
        com.example.media.GlobalFloatingVideoManager.startFloatingFromDm(
            com.example.media.FloatingVideoSession(
                sourceType = com.example.media.FloatingVideoSourceType.DM,
                sourceId = viewModel.threadId,
                sourceTitle = otherName,
                targetUserId = primary.userId,
                matchedStreamIdentity = primary.matchedStreamIdentity,
                displayName = primary.displayName,
                avatarColorHex = primary.avatarColorHex,
                staffTier = primary.staffTier,
                isSelf = primary.isSelf,
                viewerUserId = viewModel.currentUserId,
                viewerDisplayName = myEffectiveName,
                viewerStaffTier = myStaffTier,
                viewerDisplayedTier = myDisplayedStaffTier,
                useFrontCamera = useFrontCamera,
                cameraEntries = floatingEntries
            )
        )
        val floatedIds = floatingEntries.mapTo(mutableSetOf()) { it.userId }
        dmViewedCameraUserIds = dmViewedCameraUserIds.filterNot { it in floatedIds }
        dmStageExpanded = true
    }

    LaunchedEffect(viewModel.threadId, pendingExternalJoinReq) {
        val req = PendingDmVideoJoinStore.consumeForThread(viewModel.threadId) ?: return@LaunchedEffect
        if (req.popOutFloating) {
            popOutDmFloatingVideoNow(
                uid = req.broadcasterUid,
                displayName = req.broadcasterName,
                keepPttActive = false,
                joinMode = req.joinMode
            )
        } else {
            openDmMiniVideoNow(
                uid = req.broadcasterUid,
                displayName = req.broadcasterName,
                keepPttActive = false,
                joinMode = req.joinMode
            )
        }
    }

    LaunchedEffect(viewModel.threadId, pendingExternalVoiceCallThreadId, threadState) {
        if (pendingExternalVoiceCallThreadId != viewModel.threadId) return@LaunchedEffect
        if (threadState !is UiState.Success) return@LaunchedEffect
        if (!PendingDmVoiceCallStore.consumeForThread(viewModel.threadId)) return@LaunchedEffect
        LivePttSessionManager.clearVolumeDownVttTarget()
        LivePttSessionManager.clearVolumeDownVoiceNoteTarget()
        if (!PrivateVoiceCallSessionManager.isVoiceCallActiveFor(viewModel.threadId) && !isOutgoingRinging) {
            requestMicCallToggle()
        }
    }

    fun toggleDmVideoForUser(uid: String, displayName: String, fromUserList: Boolean = false) {
        val isMiniOpen = uid in dmViewedCameraUserIds
        val isFloating = uid in dmFloatingCameraUserIds
        when {
            isFloating && !fromUserList -> {
                com.example.media.GlobalFloatingVideoManager.removeCameraFromFloating(viewModel.threadId, uid)
                if (uid !in dmViewedCameraUserIds) {
                    if (dmViewedCameraUserIds.size >= MAX_VIEWED_CAMERAS) {
                        scope.launch {
                            snackbarHostState.showTopMessage("You can only view $MAX_VIEWED_CAMERAS cameras at a time. Close one first.")
                        }
                        return
                    }
                    dmViewedCameraUserIds = dmViewedCameraUserIds + uid
                }
                dmStageExpanded = true
            }
            isMiniOpen || isFloating -> {
                closeSingleDmVideoCamera(uid)
            }
            dmViewedCameraUserIds.size >= MAX_VIEWED_CAMERAS -> {
                scope.launch {
                    snackbarHostState.showTopMessage("You can only view $MAX_VIEWED_CAMERAS cameras at a time. Close one first.")
                }
            }
            else -> {
                if (uid != viewModel.currentUserId) {
                    val (callAllowed, blockReason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(viewModel.threadId)
                    if (!callAllowed) {
                        scope.launch {
                            snackbarHostState.showTopMessage(blockReason ?: "You can only be in 1 phone voice call at a time.")
                        }
                        return
                    }
                    val alreadyWatchingAnyRemote = dmViewedCameraUserIds.any { it != viewModel.currentUserId } ||
                        watchingVideoUserId != null
                    if (isAnyPttLiveActive && !alreadyWatchingAnyRemote) {
                        pendingDmPttViewVideoTarget = Triple(uid, displayName, false)
                        return
                    }
                    if (!isInCall && !isMicActive && !isListenOnlyVoiceCall && !alreadyWatchingAnyRemote) {
                        pendingPreJoinVideoChoice = Triple(uid, displayName, false)
                        return
                    }
                }
                openDmMiniVideoNow(uid = uid, displayName = displayName, keepPttActive = false)
            }
        }
    }

    fun floatDmVideoForUser(uid: String, displayName: String) {
        val alreadyWatchingAnyRemote = dmViewedCameraUserIds.any { it != viewModel.currentUserId } ||
            watchingVideoUserId != null
        if (uid != viewModel.currentUserId && !alreadyWatchingAnyRemote) {
            val (callAllowed, blockReason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(viewModel.threadId)
            if (!callAllowed) {
                scope.launch {
                    snackbarHostState.showTopMessage(blockReason ?: "You can only be in 1 phone voice call at a time.")
                }
                return
            }
            if (isAnyPttLiveActive) {
                pendingDmPttViewVideoTarget = Triple(uid, displayName, true)
                return
            }
            if (!isInCall && !isMicActive && !isListenOnlyVoiceCall) {
                pendingPreJoinVideoChoice = Triple(uid, displayName, true)
                return
            }
        }
        popOutDmFloatingVideoNow(uid = uid, displayName = displayName, keepPttActive = false)
    }

    LaunchedEffect(thread?.videoBroadcasterIds, isCamActive, isConnectingCall, localVideoTrack) {
        if (!isCamActive && !isConnectingCall && localVideoTrack == null &&
            thread?.videoBroadcasterIds?.contains(viewModel.currentUserId) == true
        ) {
            viewModel.clearStaleSelfVideoBroadcasterIfNeeded()
        }
    }

    LaunchedEffect(dmViewedCameraUserIds, dmFloatingCameraUserIds, isCamActive, localVideoTrack) {
        val viewingSelf = viewModel.currentUserId in dmViewedCameraUserIds ||
            viewModel.currentUserId in dmFloatingCameraUserIds
        if (viewingSelf && isCamActive && localVideoTrack == null) {
            viewModel.ensureLocalVideoTrackReady()
        }
    }

    LaunchedEffect(isCamActive, localVideoTrack) {
        if (isCamActive || localVideoTrack != null) {
            dmStageExpanded = true
        } else {
            if (viewModel.currentUserId in dmViewedCameraUserIds) {
                dmViewedCameraUserIds = dmViewedCameraUserIds - viewModel.currentUserId
            }
            if (viewModel.currentUserId in dmFloatingCameraUserIds) {
                com.example.media.GlobalFloatingVideoManager.removeCameraFromFloating(viewModel.threadId, viewModel.currentUserId)
            }
        }
    }

    LaunchedEffect(dmVideoStreamEntries) {
        val activeIds = dmVideoStreamEntries.mapTo(mutableSetOf()) { it.userId }
        if (dmViewedCameraUserIds.any { it !in activeIds }) {
            dmViewedCameraUserIds = dmViewedCameraUserIds.filter { it in activeIds }
        }
        if (dmFloatingCameraUserIds.any { it !in activeIds }) {
            com.example.media.GlobalFloatingVideoManager.pruneInactiveCameras(viewModel.threadId, activeIds)
        }
        if (watchingVideoUserId != null && watchingVideoUserId !in activeIds &&
            dmViewedCameraUserIds.none { it != viewModel.currentUserId } &&
            dmFloatingCameraUserIds.none { it != viewModel.currentUserId }
        ) {
            viewModel.stopWatchingVideo()
        }
        if (dmVideoStreamEntries.isEmpty()) {
            dmStageExpanded = false
        }
    }

    // Notify broadcaster / peer with a live top alert when a new video broadcast or viewer notice arrives
    var videoNoticeInitialized by remember(viewModel.threadId) { mutableStateOf(false) }
    var lastAlertedVideoNoticeId by remember(viewModel.threadId) { mutableStateOf("") }
    LaunchedEffect(messages) {
        val latestVideoNotice = messages.lastOrNull { msg ->
            msg.isSystemNotice() &&
                msg.senderId != viewModel.currentUserId && (
                msg.text.contains("started live video", ignoreCase = true) ||
                    msg.text.contains("stopped live video", ignoreCase = true) ||
                    msg.text.contains("broadcasting live video", ignoreCase = true)
                )
        }
        if (!videoNoticeInitialized) {
            if (messagesState is UiState.Success) {
                videoNoticeInitialized = true
                lastAlertedVideoNoticeId = latestVideoNotice?.id.orEmpty()
            }
        } else if (latestVideoNotice != null && latestVideoNotice.id != lastAlertedVideoNoticeId) {
            lastAlertedVideoNoticeId = latestVideoNotice.id
            snackbarHostState.showTopMessage(latestVideoNotice.text)
        }
    }

    val isBlockedForComposer = isBlockedThread && !isStaffModMonitor
    val canSend = !isVoxOfficial && !amIKicked && !isBlockedForComposer && !isGroupLockedOut && !amIMutedInGroup &&
        !isMessagingDisabledByStaff && !subMsgDisabled && !(isGroupDisabledByStaff && !isAppStaff) &&
        (composerText.isNotBlank() || draftSnapBase64.isNotBlank()) && !isSending && !isEncodingSnap
    val remainingPictureQuota = remember(userProfile.pictureUploadTimestamps) {
        userProfile.remainingPictureUploads()
    }

    val isVolVoiceNoteActiveForThisDm = thread != null && (
        volumeDownVoiceNoteTargetThreadId == thread.id ||
            (isVolumeDownVoiceNoteEnabledGlobal && volumeDownVoiceNoteTargetThreadId.isNullOrBlank())
    )
    val isMyPttVttOn = !isVolVoiceNoteActiveForThisDm && (
        (thread?.isPttVoiceToTextEnabledFor(viewModel.currentUserId) == true) ||
            (thread != null && volumeDownVttTargetThreadId == thread.id)
    )
    val isLockScreenDndOn by LivePttSessionManager.isLockScreenDndEnabled.collectAsStateWithLifecycle()
    val isIncomingPttMutedToVtt by LivePttSessionManager.isIncomingPttMutedToVtt.collectAsStateWithLifecycle()
    val isMyThreadDndOn = (thread?.isPttDndEnabledFor(viewModel.currentUserId) == true) ||
        isLockScreenDndOn ||
        isIncomingPttMutedToVtt
    val isPeerOnDnd = !isGroup && !isVoxOfficial && !isCompanyOwnerMonitor && otherUid.isNotBlank() &&
        (otherDirectoryEntry?.doNotDisturb == true || thread?.isPttDndEnabledFor(otherUid) == true)
    val isMyGroupDndOn = isGroup && isMyThreadDndOn
    val isPttSilentMode by LivePttSessionManager.isPttSilentMode.collectAsStateWithLifecycle()
    val hasAnyLivePeer = thread?.hasAnyLiveAudioListenerOtherThan(viewModel.currentUserId) == true
    val forceVttBecausePeerMuted = isMyPttEnabled &&
        thread != null &&
        thread.isOtherPttEnabled(viewModel.currentUserId) &&
        !hasAnyLivePeer
    val isVttOnlyPttMode = isMyPttVttOn || forceVttBecausePeerMuted || (isMyPttEnabled && isPttSilentMode)
    val isAnyThreadVttActive = thread?.shouldAutoTranscribePttFrom(viewModel.currentUserId) == true || isPttSilentMode

    val suppressTypingBroadcast = isInvisibleOwnerMode ||
        (isGroup && (thread?.anonymousModeDisabled != true) && hideMyNameInGroup) ||
        isMessagingDisabledByStaff || subMsgDisabled
    LaunchedEffect(suppressTypingBroadcast) {
        if (suppressTypingBroadcast) {
            viewModel.clearTypingNow()
        }
    }
    DisposableEffect(viewModel.threadId) {
        onDispose {
            viewModel.clearTypingNow(useExternalScope = true)
            viewModel.leaveVisibleStaffSessionIfNeeded(useExternalScope = true)
        }
    }
    LaunchedEffect(
        isThisThreadTransmitting,
        isVoiceToTextOnlyTransmitting,
        isVttOnlyPttMode,
        isThisThreadVttFinalizing,
        isRecordingVoiceNote,
        suppressTypingBroadcast
    ) {
        val isDoingVtt = (isThisThreadTransmitting && (isVoiceToTextOnlyTransmitting || isVttOnlyPttMode)) ||
            isThisThreadVttFinalizing
        val isDoingPttAudioOrVoiceNote = (isThisThreadTransmitting && !isVoiceToTextOnlyTransmitting && !isVttOnlyPttMode) ||
            isRecordingVoiceNote
        viewModel.setVoiceToTextActivity(
            active = isDoingVtt,
            suppressed = suppressTypingBroadcast
        )
        viewModel.setRecordingPttActivity(
            active = isDoingPttAudioOrVoiceNote,
            suppressed = suppressTypingBroadcast
        )
    }
    LaunchedEffect(playingVoiceMessageId, playingVoiceDurationMs, messages, suppressTypingBroadcast) {
        val activeMsgId = playingVoiceMessageId
        val isListeningToPeerClip = !activeMsgId.isNullOrBlank() &&
            messages.firstOrNull { it.id == activeMsgId }?.let { msg ->
                msg.senderId.isNotBlank() && msg.senderId != viewModel.currentUserId
            } == true
        viewModel.setListeningClipActivity(
            active = isListeningToPeerClip,
            suppressed = suppressTypingBroadcast,
            clipDurationMs = if (isListeningToPeerClip) playingVoiceDurationMs else 0L
        )
    }
    val hasRemoteTypingEntry = thread?.typingByUserId?.any { (uid, _) ->
        uid.isNotBlank() && uid != viewModel.currentUserId
    } == true
    var typingClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasRemoteTypingEntry, thread?.typingByUserId) {
        typingClockMs = System.currentTimeMillis()
        if (!hasRemoteTypingEntry) return@LaunchedEffect
        while (true) {
            delay(350L)
            typingClockMs = System.currentTimeMillis()
        }
    }
    val remoteSpeakerActivity = thisThreadRemoteSpeaker
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?.let { speaker ->
            DmLiveActivity(
                type = DmLiveActivityType.RECORDING_PTT,
                label = "$speaker is recording PTT..."
            )
        }
    val liveHeaderActivity: DmLiveActivity? = remoteSpeakerActivity ?: thread?.formatLiveActivity(
        myUid = viewModel.currentUserId,
        nowMs = typingClockMs,
        nameLookup = { uid -> directoryByUid[uid]?.effectiveDisplayName() }
    )
    val typingIndicatorLabel = liveHeaderActivity?.label

    LaunchedEffect(
        thread?.id,
        thread?.pttEnabledUserIds,
        thread?.pttListenOnlyUserIds,
        isUserOptedInPttHere,
        isThisThreadLivePttConnected,
        isThisThreadLivePttConnecting
    ) {
        val currentThread = thread ?: return@LaunchedEffect
        if (!isUserOptedInPttHere &&
            !isThisThreadLivePttConnected &&
            !isThisThreadLivePttConnecting &&
            (currentThread.isPttEnabledFor(viewModel.currentUserId) ||
                currentThread.isPttListenOnlyEnabledFor(viewModel.currentUserId) ||
                LivePttSessionManager.activeThreadId.value == currentThread.id)
        ) {
            viewModel.clearStalePttEnrollmentIfNeeded()
        }
    }

    DmChatPttSyncEffects(
        viewModel = viewModel,
        thread = thread,
        userProfile = userProfile,
        myStaffTier = myStaffTier,
        myDisplayedStaffTier = myDisplayedStaffTier,
        myEffectiveName = myEffectiveName,
        otherName = otherName,
        isVoxOfficial = isVoxOfficial,
        isGroupAdmin = isGroupAdmin,
        amIKicked = amIKicked,
        isBlockedThread = isBlockedThread,
        isUserOptedInPttHere = isUserOptedInPttHere,
        isMutualPttActive = isMutualPttActive,
        isMyLiveAudioListenOn = isMyLiveAudioListenOn,
        canUseListenOnlyLiveAudio = canUseListenOnlyLiveAudio,
        canMyAccountUsePtt = canMyAccountUsePtt,
        isVttOnlyPttMode = isVttOnlyPttMode,
        isLockScreenPttEnabled = isLockScreenPttEnabled,
        isVolumeDownPttEnabled = isVolumeDownPttEnabled,
        isMyPttEnabled = isMyPttEnabled,
        hasOtherLiveListener = hasOtherLiveListener,
        isMyPttVttOn = isMyPttVttOn,
        isGlobalPttVttEnabled = isGlobalPttVttEnabled,
        isAnyThreadVttActive = isAnyThreadVttActive,
        isInCall = isInCall,
        isPttPausedForCall = isPttPausedForCall,
        blockedByGroupAdminTalking = blockedByGroupAdminTalking,
        pttActiveThreadId = pttActiveThreadId,
        hideMyNameInGroup = hideMyNameInGroup,
        onClearHideMyNameInGroup = { hideMyNameInGroup = false },
        snackbarHostState = snackbarHostState
    )

    val canUseVolumeDownDmVtt = thread != null &&
        isVolumeDownPttEnabled &&
        !isMutualPttActive &&
        !isThisThreadLivePttConnected &&
        !isThisThreadLivePttConnecting &&
        !isInCall &&
        !isAnyAppVoiceCallActive &&
        !isVoxOfficial &&
        !amIKicked &&
        !isBlockedForComposer &&
        !isGroupLockedOut &&
        !amIMutedInGroup &&
        !isMessagingDisabledByStaff &&
        !subMsgDisabled &&
        !subMicDisabled &&
        !(isGroupDisabledByStaff && !isAppStaff) &&
        !((isCompanyOwnerMonitor || isStaffModMonitor) && isInvisibleOwnerMode) &&
        !(!myStaffTier.isAdmin() && userProfile.disableMic)
    val latestCanUseVolumeDownDmVtt by rememberUpdatedState(canUseVolumeDownDmVtt)
    val latestOtherNameForVtt by rememberUpdatedState(otherName)
    val latestMyEffectiveNameForVtt by rememberUpdatedState(myEffectiveName)
    val latestRequestMicForVtt by rememberUpdatedState {
        pendingMicAction = "PTT_VTT"
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    DisposableEffect(viewModel.threadId) {
        val targetId = "dm_volume_vtt_${viewModel.threadId}"
        var vttPressDownAtMs = 0L
        var stoppedVttOnDown = false
        LivePttSessionManager.registerForegroundPttTarget(
            LivePttSessionManager.ForegroundPttTarget(
                id = targetId,
                canTransmit = {
                    val pinnedVttTid = LivePttSessionManager.volumeDownVttTargetThreadId.value
                    val pinnedVnTid = LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.value
                    latestCanUseVolumeDownDmVtt &&
                        !LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive() &&
                        (pinnedVttTid.isNullOrBlank() || pinnedVttTid == viewModel.threadId) &&
                        (pinnedVnTid.isNullOrBlank() || pinnedVnTid == viewModel.threadId)
                },
                onSetTransmitting = { pressed ->
                    if (pressed) {
                        if (LivePttSessionManager.isTransmitting.value &&
                            LivePttSessionManager.isVoiceToTextOnlyTransmitting.value
                        ) {
                            stoppedVttOnDown = true
                            LivePttSessionManager.setTransmitting(
                                context = context,
                                transmitting = false,
                                threadId = viewModel.threadId,
                                peerName = latestOtherNameForVtt,
                                myUserId = viewModel.currentUserId,
                                myDisplayName = latestMyEffectiveNameForVtt,
                                forceVoiceToTextOnly = true,
                                keepListeningIfNotReady = false
                            )
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                stoppedVttOnDown = false
                                vttPressDownAtMs = android.os.SystemClock.elapsedRealtime()
                                LivePttSessionManager.setTransmitting(
                                    context = context,
                                    transmitting = true,
                                    threadId = viewModel.threadId,
                                    peerName = latestOtherNameForVtt,
                                    myUserId = viewModel.currentUserId,
                                    myDisplayName = latestMyEffectiveNameForVtt,
                                    forceVoiceToTextOnly = true
                                )
                            } else {
                                stoppedVttOnDown = true
                                latestRequestMicForVtt()
                            }
                        }
                    } else {
                        if (stoppedVttOnDown) {
                            stoppedVttOnDown = false
                        } else if (LivePttSessionManager.isVoiceToTextOnlyTransmitting.value) {
                            val heldMs = android.os.SystemClock.elapsedRealtime() - vttPressDownAtMs
                            if (heldMs >= 300L) {
                                LivePttSessionManager.setTransmitting(
                                    context = context,
                                    transmitting = false,
                                    threadId = viewModel.threadId,
                                    peerName = latestOtherNameForVtt,
                                    myUserId = viewModel.currentUserId,
                                    myDisplayName = latestMyEffectiveNameForVtt,
                                    forceVoiceToTextOnly = true,
                                    keepListeningIfNotReady = true
                                )
                            }
                        }
                    }
                },
                dmThreadId = viewModel.threadId,
                voiceNoteLabel = latestOtherNameForVtt
            )
        )
        onDispose {
            LivePttSessionManager.clearForegroundPttTarget(targetId)
        }
    }

    fun toggleDmPtt() {
        val next = !isMyPttEnabled
        if (next && isPttDisabledByStaff) {
            scope.launch {
                snackbarHostState.showTopMessage(
                    userProfile.featureRestrictionNotice(com.example.data.RestrictableFeature.PTT, nowMillis)
                        ?: "PTT Live is currently suspended on your account. A Staff member or Admin can lift it."
                )
            }
            return
        }
        if (next && !LivePttSessionManager.checkLivePttAntiSpam(context, viewModel.currentUserId, viewModel.threadId)) {
            return
        }
        if (next && isGroupDisabledByStaff && !isAppStaff) {
            scope.launch {
                snackbarHostState.showTopMessage("This Group DM has been disabled by VOX Staff.")
            }
            return
        }
        if (next && subPttDisabled) {
            scope.launch {
                snackbarHostState.showTopMessage("Push-to-Talk has been disabled on your sub-account by your company owner.")
            }
            return
        }
        if (next && subMicDisabled) {
            scope.launch {
                snackbarHostState.showTopMessage("Your microphone has been disabled by your company owner.")
            }
            return
        }
        if (next && !canUseGroupPtt) {
            scope.launch {
                snackbarHostState.showTopMessage(
                    "Only speakers selected by the Group DM Admin can use Push-to-Talk in groups over ${DirectThread.PTT_ADMIN_SELECTION_THRESHOLD} users."
                )
            }
            return
        }
        if (next) {
            val isUnlimitedStaffOrAdmin = isAppStaff || myStaffTier.isStaff()
            if (!isUnlimitedStaffOrAdmin && LivePttSessionManager.hasAnotherActivePttSession(viewModel.threadId)) {
                val activeLabel = LivePttSessionManager.activePttConflictPeerName(viewModel.threadId)
                scope.launch {
                    snackbarHostState.showTopMessage(
                        "You are already in a PTT session ($activeLabel). Disconnect it first — regular users can only be in 1 PTT session at a time."
                    )
                }
                return
            }
            val (pttQuotaOk, pttQuotaMsg) = com.example.media.UsageQuotaManager.canUsePttLive(triggerPrompt = true)
            if (!pttQuotaOk) {
                scope.launch {
                    snackbarHostState.showTopMessage(
                        pttQuotaMsg ?: "Free PTT Live monthly limit reached (500 min/month). Upgrade to VOX Pro for unlimited PTT Live!"
                    )
                }
                return
            }
            val micGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!micGranted) {
                pendingMicAction = "PTT"
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        viewModel.setPttEnabled(
            enabled = next,
            isAdmin = myStaffTier == StaffTier.ADMIN,
            isStaffOrAdmin = isAppStaff || myStaffTier.isStaff()
        )
    }

    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val imeBottomPx by remember(density) {
        derivedStateOf { imeInsets.getBottom(density) }
    }
    val isKeyboardOpen by remember(density) {
        derivedStateOf { imeBottomPx > 0 }
    }
    var composerFocused by remember(viewModel.threadId) { mutableStateOf(false) }
    var prevImeBottomPx by remember(viewModel.threadId) { mutableIntStateOf(0) }
    LaunchedEffect(imeBottomPx) {
        val grew = imeBottomPx > prevImeBottomPx
        prevImeBottomPx = imeBottomPx
        if (imeBottomPx > 0 && grew && visibleMessages.isNotEmpty()) {
            // Keep tracking the exact bottom of the last message during the IME slide-up animation
            listState.scrollToItem(visibleMessages.lastIndex, scrollOffset = 10_000)
        }
    }
    LaunchedEffect(isKeyboardOpen, composerFocused) {
        if ((isKeyboardOpen || composerFocused) && visibleMessages.isNotEmpty()) {
            listState.scrollToItem(visibleMessages.lastIndex, scrollOffset = 10_000)
            // Re-scroll after IME animation and AnimatedVisibility banner/button hiding settle
            delay(140L)
            if (visibleMessages.isNotEmpty()) {
                listState.scrollToItem(visibleMessages.lastIndex, scrollOffset = 10_000)
            }
            delay(220L)
            if (visibleMessages.isNotEmpty()) {
                listState.animateScrollToItem(visibleMessages.lastIndex, scrollOffset = 10_000)
            }
        }
    }

    val canShowDmUserList = thread != null && (!isVoxOfficial || isAppStaff)
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.pointerInput(canShowDmUserList, showUserListDrawer) {
                if (!canShowDmUserList || showUserListDrawer) return@pointerInput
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
                            showUserListDrawer = true
                        }
                        cumulativeDx = 0f
                        triggered = false
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (triggered) return@detectHorizontalDragGestures
                        cumulativeDx += dragAmount
                        if (cumulativeDx <= -triggerThresholdPx) {
                            showUserListDrawer = true
                            triggered = true
                            cumulativeDx = 0f
                        }
                    }
                )
            },
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        DmChatTopHeaderBar(
                            thread = thread,
                            currentUserId = viewModel.currentUserId,
                            isVoxOfficial = isVoxOfficial,
                            isAppStaff = isAppStaff,
                            isGroup = isGroup,
                            isGroupAdmin = isGroupAdmin,
                            amIKicked = amIKicked,
                            isBlockedThread = isBlockedThread,
                            otherUid = otherUid,
                            otherName = otherName,
                            otherColorHex = otherColorHex,
                            otherPhotoBase64 = resolvedOtherPhotoBase64,
                            otherTier = otherTier,
                            otherDisplayedStatus = otherDisplayedStatus,
                            otherHidingTrueOnline = otherHidingTrueOnline,
                            directoryByUid = directoryByUid,
                            isInCall = isInCall,
                            isMicActive = isMicActive,
                            isCamActive = isCamActive,
                            isConnectingCall = isConnectingCall,
                            isListenOnlyVoiceCall = isListenOnlyVoiceCall,
                            isOutgoingRinging = isOutgoingRinging,
                            isMutualPttActive = isMutualPttActive,
                            isMyPttEnabled = isMyPttEnabled,
                            isOtherPttEnabled = isOtherPttEnabled,
                            canUseGroupPtt = canUseGroupPtt,
                            isThisThreadTransmitting = isThisThreadTransmitting,
                            isVolumeDownPttEnabled = isVolumeDownPttEnabled,
                            showTopActionsPanel = showTopActionsPanel,
                            showQuickVolumeControl = showQuickVolumeControl,
                            onBack = { handleDmBack() },
                            onHeaderProfileClick = {
                                if (isGroup || (isVoxOfficial && isAppStaff)) {
                                    showUserListDrawer = true
                                } else if (otherUid.isNotBlank()) {
                                    profilePeekUserId = otherUid
                                }
                            },
                            onHeaderProfileLongClick = if (
                                isAppStaff &&
                                !isGroup &&
                                !isVoxOfficial &&
                                otherUid.isNotBlank() &&
                                otherUid != viewModel.currentUserId
                            ) {
                                {
                                    longPressDmMember = DmUserListMember(
                                        uid = otherUid,
                                        displayName = otherName,
                                        colorHex = otherColorHex,
                                        photoBase64 = resolvedOtherPhotoBase64,
                                        staffTier = otherTier,
                                        status = otherDisplayedStatus,
                                        isSelf = false,
                                        isGroupAdmin = thread?.isGroupAdmin(otherUid) == true,
                                        isSupervisor = thread?.isGroup == true && thread.isGroupSupervisor(otherUid),
                                        isSupport = thread?.isGroup == true && thread.isGroupSupport(otherUid),
                                        isMuted = thread?.isMutedInGroup(otherUid) == true,
                                        isOnMic = false,
                                        isPttEnabled = thread?.isPttEnabledFor(otherUid) == true
                                    )
                                }
                            } else null,
                            onOpenUserList = { showUserListDrawer = true },
                            onSendPingKnock = {
                                viewModel.sendPingKnock(
                                    context = context,
                                    senderName = myEffectiveName,
                                    senderTier = myStaffTier,
                                    displayedSenderTier = myDisplayedStaffTier
                                )
                            },
                            onOpenPriorityChirp = { showPriorityChirpDialog = true },
                            onOpenAddPersonSheet = { showAddPersonSheet = true },
                            onToggleTopActions = {
                                val nextOpen = !showTopActionsPanel
                                if (nextOpen) {
                                    keyboardController?.hide()
                                }
                                showTopActionsPanel = nextOpen
                            },
                            onMicCallToggle = ::requestMicCallToggle,
                            onVideoCallToggle = ::requestVideoCallToggle,
                            onToggleDmPtt = ::toggleDmPtt,
                            onAudioRouteSwitched = { label ->
                                scope.launch {
                                    snackbarHostState.showTopMessage("Audio output: $label")
                                }
                            },
                            onToggleVolumeControl = { showQuickVolumeControl = !showQuickVolumeControl },
                            isSupportOnly = myStaffTier == StaffTier.SUPPORT,
                            onRequestHelpOrAdmin = {
                                staffHelpReasonDraft = ""
                                showRequestStaffHelpDialog = true
                            }
                        )

                        DmChatTopBannersAndPanel(
                            viewModel = viewModel,
                            thread = thread,
                            messages = messages,
                            visibleMessages = visibleMessages,
                            userProfile = userProfile,
                            myStaffTier = myStaffTier,
                            myEffectiveName = myEffectiveName,
                            otherUid = otherUid,
                            otherName = otherName,
                            isGroup = isGroup,
                            isVoxOfficial = isVoxOfficial,
                            isAppStaff = isAppStaff,
                            isGroupAdminOrAppAdmin = isGroupAdminOrAppAdmin,
                            amIKicked = amIKicked,
                            isBlockedThread = isBlockedThread,
                            isGroupLockedOut = isGroupLockedOut,
                            isGroupDisabledByStaff = isGroupDisabledByStaff,
                            isCompanyOwnerMonitor = isCompanyOwnerMonitor,
                            isInvisibleOwnerMode = isInvisibleOwnerMode,
                            isKeyboardOpen = isKeyboardOpen,
                            isInCall = isInCall,
                            isListenOnlyVoiceCall = isListenOnlyVoiceCall,
                            isMutualPttActive = isMutualPttActive,
                            isOutgoingRinging = isOutgoingRinging,
                            isFloatingPttEnabled = isFloatingPttEnabled,
                            isLockScreenPttEnabled = isLockScreenPttEnabled,
                            isVolumeDownPttEnabled = isVolumeDownPttEnabled,
                            canDrawFloatingOverlay = canDrawFloatingOverlay,
                            isMyPttVttOn = isMyPttVttOn,
                            isMyLiveAudioListenOn = isMyLiveAudioListenOn,
                            isMyGroupDndOn = isMyGroupDndOn,
                            isMyThreadDndOn = isMyThreadDndOn,
                            isPeerOnDnd = isPeerOnDnd,
                            canUseListenOnlyLiveAudio = canUseListenOnlyLiveAudio,
                            hasOtherLiveListener = hasOtherLiveListener,
                            canManageGroupDm = canManageGroupDm,
                            canKickOtherPaidMember = canKickOtherPaidMember,
                            hasFriendCustomization = hasFriendCustomization,
                            subPttDisabled = subPttDisabled,
                            subMsgDisabled = subMsgDisabled,
                            subMicDisabled = subMicDisabled,
                            subVideoDisabled = subVideoDisabled,
                            pinnedMessageIds = pinnedMessageIds,
                            closedBannerKey = closedBannerKey,
                            showQuickVolumeControl = showQuickVolumeControl,
                            showTopActionsPanel = showTopActionsPanel,
                            dmPanelCategory = dmPanelCategory,
                            listState = listState,
                            snackbarHostState = snackbarHostState,
                            onOpenPinnedMessagesDialog = { showPinnedMessagesDialog = true },
                            onDismissQuickVolumeControl = { showQuickVolumeControl = false },
                            onSetShowTopActionsPanel = { showTopActionsPanel = it },
                            onSelectDmPanelCategory = { dmPanelCategory = it },
                            onRequestMicPermissionFor = { action ->
                                pendingMicAction = action
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onOpenFriendCustomization = { showFriendCustomizationDialog = true },
                            onOpenAddPersonSheet = { showAddPersonSheet = true },
                            onOpenDmBannerDialog = { editingOwn ->
                                isEditingOwnDmBanner = editingOwn
                                showDmBannerDialog = true
                            },
                            onOpenPriorityChirpDialog = { showPriorityChirpDialog = true },
                            onOpenSendGroupAlertDialog = { showSendGroupAlertDialog = true },
                            onOpenChatPrivacyDialog = { showChatPrivacyDialog = true },
                            onOpenGroupAdminSheet = { showGroupAdminSheet = true },
                            onOpenRequestStaffHelpDialog = {
                                staffHelpReasonDraft = ""
                                showRequestStaffHelpDialog = true
                            },
                            onOpenReportUserPickerDialog = { showReportUserPickerDialog = true },
                            onOpenKickPaidMemberDialog = { showKickPaidMemberDialog = true },
                            onOpenBlockContactDialog = { showBlockContactDialog = true },
                            onOpenDmBannerAuthorMenu = { showDmBannerAuthorMenu = true },
                            onBack = onBack
                        )
                        if (showPinnedMessagesDialog && thread != null) {
                            com.example.ui.components.DmPinnedMessagesDialog(
                                thread = thread,
                                messages = messages,
                                canUnpin = !amIKicked && !isBlockedThread,
                                onJumpToMessage = { targetMsgId ->
                                    val idx = visibleMessages.indexOfFirst { it.id == targetMsgId }
                                    scope.launch {
                                        if (idx >= 0) {
                                            listState.animateScrollToItem(idx)
                                        } else {
                                            snackbarHostState.showTopMessage("That pinned message is further up in chat history.")
                                        }
                                    }
                                },
                                onUnpinMessage = { targetMsgId ->
                                    viewModel.unpinMessage(
                                        messageId = targetMsgId,
                                        actorName = myEffectiveName
                                    )
                                },
                                onDismiss = { showPinnedMessagesDialog = false }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            },
            bottomBar = {
                DmChatBottomBar(
                    viewModel = viewModel,
                    thread = thread,
                    userProfile = userProfile,
                    myStaffTier = myStaffTier,
                    myDisplayedStaffTier = myDisplayedStaffTier,
                    myEffectiveName = myEffectiveName,
                    otherUid = otherUid,
                    otherName = otherName,
                    isVoxOfficial = isVoxOfficial,
                    isGroup = isGroup,
                    isGroupAdmin = isGroupAdmin,
                    isGroupAdminOrAppAdmin = isGroupAdminOrAppAdmin,
                    isGroupLockedOut = isGroupLockedOut,
                    isGroupDisabledByStaff = isGroupDisabledByStaff,
                    isAppStaff = isAppStaff,
                    isCompanyOwnerMonitor = isCompanyOwnerMonitor,
                    isStaffModMonitor = isStaffModMonitor,
                    isInvisibleOwnerMode = isInvisibleOwnerMode,
                    amIKicked = amIKicked,
                    isBlockedThread = isBlockedThread,
                    iBlockedOther = iBlockedOther,
                    amIBannedInGroup = amIBannedInGroup,
                    amIBouncedInGroup = amIBouncedInGroup,
                    amIMutedInGroup = amIMutedInGroup,
                    isMessagingDisabledByStaff = isMessagingDisabledByStaff,
                    subMsgDisabled = subMsgDisabled,
                    subPttDisabled = subPttDisabled,
                    subMicDisabled = subMicDisabled,
                    typingIndicatorLabel = typingIndicatorLabel,
                    liveActivity = liveHeaderActivity,
                    suppressTypingBroadcast = suppressTypingBroadcast,
                    isKeyboardOpen = isKeyboardOpen,
                    requiresGroupPttSelection = requiresGroupPttSelection,
                    canUseGroupPtt = canUseGroupPtt,
                    canMyAccountUsePtt = canMyAccountUsePtt,
                    canUseListenOnlyLiveAudio = canUseListenOnlyLiveAudio,
                    isMyPttEnabled = isMyPttEnabled,
                    isOtherPttEnabled = isOtherPttEnabled,
                    isMutualPttActive = isMutualPttActive,
                    isMyPttVttOn = isMyPttVttOn,
                    isMyLiveAudioListenOn = isMyLiveAudioListenOn,
                    isVttOnlyPttMode = isVttOnlyPttMode,
                    isAnyThreadVttActive = isAnyThreadVttActive,
                    forceVttBecausePeerMuted = forceVttBecausePeerMuted,
                    hasOtherLiveListener = hasOtherLiveListener,
                    blockedByGroupAdminTalking = blockedByGroupAdminTalking,
                    isThisThreadLivePttConnected = isThisThreadLivePttConnected,
                    isThisThreadLivePttConnecting = isThisThreadLivePttConnecting,
                    isThisThreadTransmitting = isThisThreadTransmitting,
                    isVoiceToTextOnlyTransmitting = isVoiceToTextOnlyTransmitting,
                    isThisThreadVttFinalizing = isThisThreadVttFinalizing,
                    thisThreadRemoteSpeaker = thisThreadRemoteSpeaker,
                    isFloatingPttEnabled = isFloatingPttEnabled,
                    isVolumeDownPttEnabled = isVolumeDownPttEnabled,
                    isInCall = isInCall,
                    isMicActive = isMicActive,
                    pttElapsedSec = pttElapsedSec,
                    pttMaxSec = pttMaxSec,
                    myMaxPttSeconds = myMaxPttSeconds,
                    myMaxVoiceNoteSeconds = myMaxVoiceNoteSeconds,
                    myVoiceNoteBadgeLabel = myVoiceNoteBadgeLabel,
                    livePttTranscript = livePttTranscript,
                    isSpeechRecognizerReady = isSpeechRecognizerReady,
                    speechRmsLevel = speechRmsLevel,
                    nowMillis = nowMillis,
                    canSend = canSend,
                    isSending = isSending,
                    isEncodingSnap = isEncodingSnap,
                    remainingPictureQuota = remainingPictureQuota,
                    isRecordingVoiceNote = isRecordingVoiceNote,
                    recordingSeconds = recordingSeconds,
                    composerText = composerText,
                    onComposerTextChange = { composerText = it },
                    onComposerFocusedChange = { composerFocused = it },
                    composerFocusRequester = composerFocusRequester,
                    draftSnapBase64 = draftSnapBase64,
                    onDraftSnapBase64Change = { draftSnapBase64 = it },
                    hideMyNameInGroup = hideMyNameInGroup,
                    onHideMyNameInGroupChange = { hideMyNameInGroup = it },
                    replyingToMessage = replyingToMessage,
                    onReplyingToMessageChange = { replyingToMessage = it },
                    snackbarHostState = snackbarHostState,
                    onUnblockContact = onUnblockContact,
                    onOpenGroupAdminSheet = { showGroupAdminSheet = true },
                    onRequestMicPermissionFor = { action ->
                        pendingMicAction = action
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onLaunchSystemVoiceToTextPrompt = ::launchSystemVoiceToTextPrompt,
                    onRequestCameraSnap = ::requestCameraSnap,
                    onLaunchGalleryPhoto = {
                        galleryPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRequestVoiceNoteStart = ::requestVoiceNoteStart,
                    onCancelVoiceNoteRecording = ::cancelVoiceNoteRecording,
                    onStopAndSendVoiceNote = ::stopAndSendVoiceNote,
                    onOpenQuickThumbEmojiPicker = { showQuickThumbEmojiPicker = true }
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val dropdownMaxHeight = (maxHeight - 8.dp).coerceAtLeast(160.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // CHATROOM-STYLE DM LIVE STAGE (Expand/Collapse Arrow + Toggleable Self/Peer Mini Video)
                if (dmVideoStreamEntries.isNotEmpty() && !isVoxOfficial && !isGroupLockedOut && !amIKicked && !isBlockedThread) {
                    DmLiveStageSection(
                        liveKitRoom = viewModel.liveKitRoom,
                        videoStreamEntries = dmVideoStreamEntries,
                        viewedCameraUserIds = dmViewedCameraUserIds,
                        floatingCameraUserIds = dmFloatingCameraUserIds,
                        expanded = dmStageExpanded,
                        onToggleExpand = { dmStageExpanded = !dmStageExpanded },
                        onToggleMiniVideoUser = { entry ->
                            toggleDmVideoForUser(entry.userId, entry.displayName, fromUserList = false)
                        },
                        onPopOutFloatingVideo = { uid ->
                            val targetEntry = dmVideoStreamEntries.firstOrNull { it.userId == uid }
                            floatDmVideoForUser(uid, targetEntry?.displayName ?: myEffectiveName)
                        },
                        onCloseMiniVideo = { closeAllDmVideoWindows() },
                        onFlipCamera = { viewModel.flipCamera() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                    )
                }

                // COMPACT LIVE CALL BAR (suppressed whenever the single PersistentActiveSessionPill is active for this DM)
                val showFloatingVoiceCallPillForThisDm = PrivateVoiceCallSessionManager.isActiveOnThread(viewModel.threadId) &&
                    (isAnyAppVoiceCallActive || isCamActive || isInCall)
                if (!showFloatingVoiceCallPillForThisDm &&
                    (isInCall || isMicActive || isListenOnlyVoiceCall || (isConnectingCall && !isCamActive && watchingVideoUserId == null))
                ) {
                    DmCompactLiveCallBar(
                        otherName = otherName,
                        otherColorHex = otherColorHex,
                        otherPhotoBase64 = resolvedOtherPhotoBase64,
                        isConnectingCall = isConnectingCall,
                        isCamActive = isCamActive,
                        isMicActive = isMicActive,
                        isListenOnlyVoiceCall = isListenOnlyVoiceCall,
                        onAudioRouteSwitched = { label ->
                            scope.launch {
                                snackbarHostState.showTopMessage("Audio output: $label")
                            }
                        },
                        onToggleMic = ::requestMicCallToggle,
                        onToggleCam = ::requestVideoCallToggle,
                        onEndCall = {
                            dmViewedCameraUserIds = emptyList()
                            com.example.media.GlobalFloatingVideoManager.clearFloatingStateOnly(viewModel.threadId)
                            viewModel.endCall(endedByName = myEffectiveName)
                        }
                    )
                }

                // MESSAGES LIST (or Group DM Bounce / Ban Lockout)
                DmMessagesAreaBox(
                    viewModel = viewModel,
                    thread = thread,
                    messagesState = messagesState,
                    visibleMessages = visibleMessages,
                    listState = listState,
                    snackbarHostState = snackbarHostState,
                    isGroup = isGroup,
                    isVoxOfficial = isVoxOfficial,
                    isGroupLockedOut = isGroupLockedOut,
                    amIBannedInGroup = amIBannedInGroup,
                    amIKicked = amIKicked,
                    isBlockedThread = isBlockedThread,
                    amIMutedInGroup = amIMutedInGroup,
                    otherUid = otherUid,
                    otherName = otherName,
                    otherColorHex = otherColorHex,
                    otherPhotoBase64 = resolvedOtherPhotoBase64,
                    otherTier = otherTier,
                    userProfile = userProfile,
                    myStaffTier = myStaffTier,
                    myEffectiveName = myEffectiveName,
                    directoryByUid = directoryByUid,
                    globalReadReceiptsEnabled = globalReadReceiptsEnabled,
                    expiryClockMs = expiryClockMs,
                    heardClipIds = heardClipIds,
                    playingVoiceMessageId = playingVoiceMessageId,
                    voicePlaybackProgress = voicePlaybackProgress,
                    voicePlayer = voicePlayer,
                    reactStripMessageId = reactStripMessageId,
                    isMyPttEnabled = isMyPttEnabled,
                    canMyAccountUsePtt = canMyAccountUsePtt,
                    isVolumeDownPttEnabled = isVolumeDownPttEnabled,
                    isFloatingPttEnabled = isFloatingPttEnabled,
                    floatingDockedThreadId = floatingDockedThreadId,
                    isThisThreadTransmitting = isThisThreadTransmitting,
                    isVttOnlyPttMode = isVttOnlyPttMode,
                    thisThreadRemoteSpeaker = thisThreadRemoteSpeaker,
                    blockedByGroupAdminTalking = blockedByGroupAdminTalking,
                    isInCall = isInCall,
                    subPttDisabled = subPttDisabled,
                    subMicDisabled = subMicDisabled,
                    activeVideoBroadcasterIds = activeVideoBroadcasterIds,
                    dmVideoStreamEntries = dmVideoStreamEntries,
                    dmViewedCameraUserIds = dmViewedCameraUserIds,
                    dmFloatingCameraUserIds = dmFloatingCameraUserIds,
                    onBack = onBack,
                    onOpenPhoto = { photo -> fullScreenPhotoBase64 = photo },
                    onLongPressPhoto = { msg ->
                        reactStripMessageId = null
                        photoLongPressMessage = msg
                    },
                    onProfilePeek = { uid -> profilePeekUserId = uid },
                    onToggleReactStrip = { msgId ->
                        reactStripMessageId = if (reactStripMessageId == msgId) null else msgId
                    },
                    onDismissReactStrip = { reactStripMessageId = null },
                    onOpenMessageOptions = { msg ->
                        reactStripMessageId = null
                        actionTargetMessage = msg
                    },
                    onQuickReply = { msg ->
                        reactStripMessageId = null
                        replyingToMessage = msg
                        runCatching { composerFocusRequester.requestFocus() }
                    },
                    onLongPressReaction = { emoji, uids -> reactionUsersTarget = emoji to uids },
                    onTapVideoBroadcastNotice = { broadcasterUid, broadcasterName ->
                        if (activeVideoBroadcasterIds.contains(broadcasterUid)) {
                            toggleDmVideoForUser(broadcasterUid, broadcasterName, fromUserList = false)
                        } else {
                            scope.launch {
                                snackbarHostState.showTopMessage("$broadcasterName is no longer broadcasting live video.")
                            }
                        }
                    },
                    onRequestMicCallToggle = ::requestMicCallToggle,
                    onLaunchOneTapVoiceToText = ::launchOneTapVoiceToText,
                    onRequestMicPermissionForPtt = {
                        pendingMicAction = "PTT"
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onPopOutFloatingVideo = { uid, displayName ->
                        floatDmVideoForUser(uid, displayName)
                    },
                    onPopOutFloatingBlock = { blockEntries ->
                        popOutDmFloatingBlockNow(blockEntries)
                    },
                    onCloseDmVideoCamera = { uid -> closeSingleDmVideoCamera(uid) },
                    onCloseAllDmVideoWindows = { closeAllDmVideoWindows() },
                    canOpenQuickSnapCamera = !isVoxOfficial &&
                        !isGroupLockedOut &&
                        !amIKicked &&
                        !isBlockedThread &&
                        !amIMutedInGroup &&
                        !isMessagingDisabledByStaff &&
                        !subMsgDisabled &&
                        !isCompanyOwnerMonitor &&
                        !isStaffModMonitor &&
                        !isGroupDisabledByStaff,
                    onOpenQuickSnapCamera = {
                        if (remainingPictureQuota <= 0 && !myStaffTier.isStaff()) {
                            scope.launch {
                                snackbarHostState.showTopMessage("Picture quota reached for now. Please try again shortly.")
                            }
                        } else {
                            showQuickSnapCameraMenu = true
                        }
                    },
                    onOpenViewOnceSnap = { snapMsg ->
                        activeViewOnceSnapMessage = snapMsg
                    },
                    onOpenQuickVideo = { videoMsg ->
                        activeQuickVideoMessage = videoMsg
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }

            DmChatTopActionsDropdownOverlay(
                visible = showTopActionsPanel && !isVoxOfficial && !amIKicked && !isBlockedThread && thread != null,
                maxMenuHeight = dropdownMaxHeight,
                viewModel = viewModel,
                thread = thread,
                userProfile = userProfile,
                myStaffTier = myStaffTier,
                myEffectiveName = myEffectiveName,
                otherUid = otherUid,
                otherName = otherName,
                isGroup = isGroup,
                isVoxOfficial = isVoxOfficial,
                isAppStaff = isAppStaff,
                isGroupAdminOrAppAdmin = isGroupAdminOrAppAdmin,
                isGroupLockedOut = isGroupLockedOut,
                isCompanyOwnerMonitor = isCompanyOwnerMonitor,
                isFloatingPttEnabled = isFloatingPttEnabled,
                isLockScreenPttEnabled = isLockScreenPttEnabled,
                isVolumeDownPttEnabled = isVolumeDownPttEnabled,
                canDrawFloatingOverlay = canDrawFloatingOverlay,
                isMyPttVttOn = isMyPttVttOn,
                isMyLiveAudioListenOn = isMyLiveAudioListenOn,
                isMyGroupDndOn = isMyGroupDndOn,
                canUseListenOnlyLiveAudio = canUseListenOnlyLiveAudio,
                hasOtherLiveListener = hasOtherLiveListener,
                canManageGroupDm = canManageGroupDm,
                canKickOtherPaidMember = canKickOtherPaidMember,
                hasFriendCustomization = hasFriendCustomization,
                dmPanelCategory = dmPanelCategory,
                snackbarHostState = snackbarHostState,
                onDismiss = { showTopActionsPanel = false },
                onSelectDmPanelCategory = { dmPanelCategory = it },
                onRequestMicPermissionFor = { action ->
                    pendingMicAction = action
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onOpenFriendCustomization = { showFriendCustomizationDialog = true },
                onOpenAddPersonSheet = { showAddPersonSheet = true },
                onOpenDmBannerDialog = { editingOwn ->
                    isEditingOwnDmBanner = editingOwn
                    showDmBannerDialog = true
                },
                onOpenPriorityChirpDialog = { showPriorityChirpDialog = true },
                onOpenSendGroupAlertDialog = { showSendGroupAlertDialog = true },
                onOpenChatPrivacyDialog = { showChatPrivacyDialog = true },
                onOpenGroupAdminSheet = { showGroupAdminSheet = true },
                onOpenRequestStaffHelpDialog = {
                    staffHelpReasonDraft = ""
                    showRequestStaffHelpDialog = true
                },
                onOpenReportUserPickerDialog = { showReportUserPickerDialog = true },
                onOpenKickPaidMemberDialog = { showKickPaidMemberDialog = true },
                onOpenBlockContactDialog = { showBlockContactDialog = true }
            )
            }
        }

        // Right-side slide-over Private / Group / Mass DM User List Drawer (styled like Chat Room User List)
        DmUserListDrawerOverlay(
            visible = showUserListDrawer && canShowDmUserList,
            thread = thread,
            messages = messages,
            currentUserId = viewModel.currentUserId,
            userProfile = userProfile,
            myStaffTier = myStaffTier,
            isAppStaff = isAppStaff,
            directoryByUid = directoryByUid,
            isLocalOnMic = isMicActive || isThisThreadTransmitting,
            remoteSpeakingName = thisThreadRemoteSpeaker ?: remoteCallSpeakerName,
            activeVideoBroadcasterIds = activeVideoBroadcasterIds,
            viewingVideoUserIds = (dmViewedCameraUserIds + dmFloatingCameraUserIds).toSet(),
            canManageGroup = canManageGroupDm,
            nowMillis = nowMillis,
            onSelectUser = { uid ->
                showUserListDrawer = false
                profilePeekUserId = uid
            },
            onToggleViewVideo = { member ->
                toggleDmVideoForUser(member.uid, member.displayName, fromUserList = true)
            },
            onLongPressUser = { member ->
                if (!member.isSelf) {
                    longPressDmMember = member
                }
            },
            onOpenGroupControls = {
                showGroupAdminSheet = true
            },
            onRemoveMember = { uid, name ->
                viewModel.removeGroupMember(
                    targetUserId = uid,
                    targetName = name,
                    actorName = myEffectiveName,
                    actorTier = myStaffTier
                )
            },
            onReportUser = { uid, name -> reportTargetUser = uid to name },
            onClose = { showUserListDrawer = false }
        )

        TopSnackbarOverlay(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    DmChatModalsPartOne(
        viewModel = viewModel,
        thread = thread,
        messages = messages,
        userProfile = userProfile,
        myStaffTier = myStaffTier,
        myDisplayedStaffTier = myDisplayedStaffTier,
        myEffectiveName = myEffectiveName,
        isAppStaff = isAppStaff,
        isGroup = isGroup,
        isGroupAdmin = isGroupAdmin,
        isGroupSupervisor = isGroupSupervisor,
        isGroupSupport = isGroupSupport,
        isVoxOfficial = isVoxOfficial,
        isCamActive = isCamActive,
        subMicDisabled = subMicDisabled,
        otherUid = otherUid,
        otherName = otherName,
        otherColorHex = otherColorHex,
        otherPhotoBase64 = resolvedOtherPhotoBase64,
        otherTier = otherTier,
        nowMillis = nowMillis,
        pttActiveThreadIdGlobal = pttActiveThreadIdGlobal,
        pttActivePeerNameGlobal = pttActivePeerNameGlobal,
        directoryByUid = directoryByUid,
        friendships = friendships,
        activeStories = activeStories,
        recentPosts = recentPosts,
        onLoadUserRecentPosts = onLoadUserRecentPosts,
        onOpenPost = onOpenPost,
        snackbarHostState = snackbarHostState,
        showActiveVideoBackGuardDialog = showActiveVideoBackGuardDialog,
        onDismissActiveVideoBackGuard = { showActiveVideoBackGuardDialog = false },
        reactionUsersTarget = reactionUsersTarget,
        onDismissReactionUsers = { reactionUsersTarget = null },
        longPressDmMember = longPressDmMember,
        onSetLongPressDmMember = { longPressDmMember = it },
        onDismissLongPressDmMember = { longPressDmMember = null },
        viewReportTarget = viewReportTarget,
        onSetViewReportTarget = { viewReportTarget = it },
        warningTarget = warningTarget,
        onSetWarningTarget = { warningTarget = it },
        fullScreenPhotoBase64 = fullScreenPhotoBase64,
        onDismissFullScreenPhoto = { fullScreenPhotoBase64 = null },
        photoLongPressMessage = photoLongPressMessage,
        onDismissPhotoLongPress = { photoLongPressMessage = null },
        profilePeekUserId = profilePeekUserId,
        onSetProfilePeekUserId = { profilePeekUserId = it },
        peekStoryGroup = peekStoryGroup,
        onSetPeekStoryGroup = { peekStoryGroup = it },
        showDmPttBroadcastVideoDialog = showDmPttBroadcastVideoDialog,
        onDismissDmPttBroadcastVideo = { showDmPttBroadcastVideoDialog = false },
        pendingDmPttViewVideoTarget = pendingDmPttViewVideoTarget,
        onDismissPendingDmPttViewVideo = { pendingDmPttViewVideoTarget = null },
        pendingPreJoinVideoChoice = pendingPreJoinVideoChoice,
        onDismissPendingPreJoinVideoChoice = { pendingPreJoinVideoChoice = null },
        onSetShowUserListDrawer = { showUserListDrawer = it },
        onSetReportTargetMessage = { reportTargetMessage = it },
        onSetReportTargetUser = { reportTargetUser = it },
        onSetPendingPreJoinMicRequest = { pendingPreJoinMicRequest = it },
        onRequestMicPermissionFor = { action ->
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onStartDmVideoBroadcastNow = { keepPtt -> startDmVideoBroadcastNow(keepPttVideoOnly = keepPtt) },
        onOpenDmMiniVideoNow = { uid, displayName, keepPtt, mode ->
            if (mode != null) {
                openDmMiniVideoNow(uid = uid, displayName = displayName, keepPttActive = keepPtt, joinMode = mode)
            } else {
                openDmMiniVideoNow(uid = uid, displayName = displayName, keepPttActive = keepPtt)
            }
        },
        onPopOutDmFloatingVideoNow = { uid, displayName, keepPtt, mode ->
            if (mode != null) {
                popOutDmFloatingVideoNow(uid = uid, displayName = displayName, keepPttActive = keepPtt, joinMode = mode)
            } else {
                popOutDmFloatingVideoNow(uid = uid, displayName = displayName, keepPttActive = keepPtt)
            }
        },
        onSendFriendRequest = onSendFriendRequest,
        onAcceptFriendRequest = onAcceptFriendRequest,
        onOpenPrivateMessage = onOpenPrivateMessage,
        onOpenUserProfile = onOpenUserProfile,
        onSendWarning = onSendWarning,
        onBlockContact = onBlockContact,
        onUnblockContact = onUnblockContact,
        onReactToStory = onReactToStory,
        onLikeStory = onLikeStory,
        onDeleteStory = onDeleteStory,
        onLoadStoryVideoChunks = onLoadStoryVideoChunks,
        onObserveStoryComments = onObserveStoryComments,
        onAddStoryComment = onAddStoryComment,
        onReplyStoryComment = onReplyStoryComment,
        onToggleStoryCommentReaction = onToggleStoryCommentReaction,
        onEditStoryComment = onEditStoryComment,
        onDeleteStoryComment = onDeleteStoryComment,
        onReportStoryContent = onReportStoryContent,
        onQuickReplyToStoryAuthor = onQuickReplyToStoryAuthor,
        onBack = onBack
    )

    if (showQuickSnapCameraMenu) {
        com.example.ui.components.DmQuickSnapCameraDialog(
            peerName = otherName,
            onSendViewOnceSnap = { base64 ->
                showQuickSnapCameraMenu = false
                viewModel.sendViewOnceSnap(
                    senderName = myEffectiveName,
                    senderTier = myStaffTier,
                    imageBase64 = base64,
                    hideSenderName = hideMyNameInGroup && (thread?.let { it.isGroup && !it.anonymousModeDisabled } == true),
                    displayedSenderTier = myDisplayedStaffTier
                )
            },
            onSendQuickVideo = { chunk1, chunk2, durationSec ->
                showQuickSnapCameraMenu = false
                viewModel.sendQuickVideo(
                    senderName = myEffectiveName,
                    senderTier = myStaffTier,
                    videoChunk1Base64 = chunk1,
                    videoChunk2Base64 = chunk2,
                    durationSec = durationSec,
                    hideSenderName = hideMyNameInGroup && (thread?.let { it.isGroup && !it.anonymousModeDisabled } == true),
                    displayedSenderTier = myDisplayedStaffTier
                )
            },
            onDismiss = { showQuickSnapCameraMenu = false }
        )
    }

    activeViewOnceSnapMessage?.let { snapMsg ->
        com.example.ui.components.DmViewOnceSnapViewerDialog(
            message = snapMsg,
            onFinishViewing = { selectedReaction ->
                activeViewOnceSnapMessage = null
                viewModel.consumeViewOnceSnap(
                    message = snapMsg,
                    reactionEmoji = selectedReaction,
                    myDisplayName = myEffectiveName,
                    myStaffTier = myStaffTier,
                    myDisplayedTier = myDisplayedStaffTier,
                    hideSenderName = hideMyNameInGroup && (thread?.let { it.isGroup && !it.anonymousModeDisabled } == true)
                )
            }
        )
    }

    activeQuickVideoMessage?.let { videoMsg ->
        com.example.ui.components.DmQuickVideoPlayerDialog(
            message = videoMsg,
            onFinishViewing = { selectedReaction ->
                activeQuickVideoMessage = null
                viewModel.consumeViewOnceSnap(
                    message = videoMsg,
                    reactionEmoji = selectedReaction,
                    myDisplayName = myEffectiveName,
                    myStaffTier = myStaffTier,
                    myDisplayedTier = myDisplayedStaffTier,
                    hideSenderName = hideMyNameInGroup && (thread?.let { it.isGroup && !it.anonymousModeDisabled } == true)
                )
            }
        )
    }

    DmChatModalsPartTwo(
        viewModel = viewModel,
        thread = thread,
        userProfile = userProfile,
        myStaffTier = myStaffTier,
        myDisplayedStaffTier = myDisplayedStaffTier,
        myEffectiveName = myEffectiveName,
        isGroup = isGroup,
        isVoxOfficial = isVoxOfficial,
        isAppStaff = isAppStaff,
        isGroupAdminOrAppAdmin = isGroupAdminOrAppAdmin,
        canManageGroupDm = canManageGroupDm,
        canManageWorkOrders = canManageWorkOrders,
        amIKicked = amIKicked,
        isBlockedThread = isBlockedThread,
        isSending = isSending,
        otherUid = otherUid,
        otherName = otherName,
        baseOtherName = baseOtherName,
        hideMyNameInGroup = hideMyNameInGroup,
        globalReadReceiptsEnabled = globalReadReceiptsEnabled,
        directoryEntries = directoryEntries,
        directoryByUid = directoryByUid,
        allDirectThreads = allDirectThreads,
        snackbarHostState = snackbarHostState,
        showDmBannerAuthorMenu = showDmBannerAuthorMenu,
        onSetShowDmBannerAuthorMenu = { showDmBannerAuthorMenu = it },
        showDmBannerDialog = showDmBannerDialog,
        onSetShowDmBannerDialog = { showDmBannerDialog = it },
        isEditingOwnDmBanner = isEditingOwnDmBanner,
        onSetIsEditingOwnDmBanner = { isEditingOwnDmBanner = it },
        onSetClosedBannerKey = { closedBannerKey = it },
        showPriorityChirpDialog = showPriorityChirpDialog,
        onDismissPriorityChirp = { showPriorityChirpDialog = false },
        showKickPaidMemberDialog = showKickPaidMemberDialog,
        onDismissKickPaidMember = { showKickPaidMemberDialog = false },
        showBlockContactDialog = showBlockContactDialog,
        onDismissBlockContact = { showBlockContactDialog = false },
        showAddPersonSheet = showAddPersonSheet,
        onDismissAddPersonSheet = { showAddPersonSheet = false },
        showFriendCustomizationDialog = showFriendCustomizationDialog,
        onDismissFriendCustomization = { showFriendCustomizationDialog = false },
        showChatPrivacyDialog = showChatPrivacyDialog,
        onDismissChatPrivacy = { showChatPrivacyDialog = false },
        showQuickThumbEmojiPicker = showQuickThumbEmojiPicker,
        onDismissQuickThumbEmojiPicker = { showQuickThumbEmojiPicker = false },
        actionTargetMessage = actionTargetMessage,
        onDismissActionTargetMessage = { actionTargetMessage = null },
        editingVoxMessage = editingVoxMessage,
        onSetEditingVoxMessage = { editingVoxMessage = it },
        editingOwnMessage = editingOwnMessage,
        onSetEditingOwnMessage = { editingOwnMessage = it },
        deletingVoxMessage = deletingVoxMessage,
        onSetDeletingVoxMessage = { deletingVoxMessage = it },
        reportTargetMessage = reportTargetMessage,
        onSetReportTargetMessage = { reportTargetMessage = it },
        showGroupAdminSheet = showGroupAdminSheet,
        onSetShowGroupAdminSheet = { showGroupAdminSheet = it },
        showSendGroupAlertDialog = showSendGroupAlertDialog,
        onSetShowSendGroupAlertDialog = { showSendGroupAlertDialog = it },
        workOrderTarget = workOrderTarget,
        onSetWorkOrderTarget = { workOrderTarget = it },
        showEmployeeRequestDialog = showEmployeeRequestDialog,
        onDismissEmployeeRequest = { showEmployeeRequestDialog = false },
        showRequestStaffHelpDialog = showRequestStaffHelpDialog,
        onDismissRequestStaffHelp = { showRequestStaffHelpDialog = false },
        staffHelpReasonDraft = staffHelpReasonDraft,
        onStaffHelpReasonDraftChange = { staffHelpReasonDraft = it },
        showReportUserPickerDialog = showReportUserPickerDialog,
        onDismissReportUserPicker = { showReportUserPickerDialog = false },
        reportTargetUser = reportTargetUser,
        onSetReportTargetUser = { reportTargetUser = it },
        onOpenBuyPoints = onOpenBuyPoints,
        onKickPaidMember = onKickPaidMember,
        onBlockContact = onBlockContact,
        onAddUserToChat = onAddUserToChat
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ChatPrivacyOptionsDialog(
    currentDurationSec: Long,
    isReadReceiptsEnabledForMe: Boolean,
    globalReadReceiptsEnabled: Boolean,
    isOtherReadReceiptsEnabled: Boolean,
    otherName: String,
    isGroup: Boolean,
    onSelectDisappearingDuration: (Long) -> Unit,
    onToggleReadReceipts: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Chat Privacy Options",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Disappearing Messages",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "When enabled, new messages sent in this chat automatically disappear after the chosen timer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DirectThread.DISAPPEARING_OPTIONS_SEC.forEach { sec ->
                            val selected = currentDurationSec == sec
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDisappearingDuration(sec) },
                                label = {
                                    Text(
                                        text = DirectThread.formatDisappearingDuration(sec),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (sec > 0L) ModAmber else MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = (if (sec > 0L) ModAmber else MaterialTheme.colorScheme.primary).contrastingForeground()
                                ),
                                modifier = Modifier.testTag("dm_disappearing_option_$sec")
                            )
                        }
                    }
                }

                if (!isGroup) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Read Receipts",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    !globalReadReceiptsEnabled ->
                                        "Turned off globally in Profile Settings."
                                    !isReadReceiptsEnabledForMe ->
                                        "You disabled read receipts for this chat — neither of you will see Read status."
                                    !isOtherReadReceiptsEnabled ->
                                        "$otherName has read receipts turned off for this chat."
                                    else ->
                                        "Show when you and $otherName have read each other's messages."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isReadReceiptsEnabledForMe && globalReadReceiptsEnabled,
                            enabled = globalReadReceiptsEnabled,
                            onCheckedChange = onToggleReadReceipts,
                            modifier = Modifier.testTag("dm_read_receipts_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("dm_privacy_options_done")
            ) {
                Text("Done")
            }
        }
    )
}

private fun resolveDmVideoStreamEntries(
    thread: DirectThread?,
    directoryByUid: Map<String, DirectoryEntry>,
    userProfile: UserProfile,
    myEffectiveName: String,
    myStaffTier: StaffTier,
    currentUserId: String,
    isCamActive: Boolean,
    isMicActive: Boolean,
    useFrontCamera: Boolean,
    localVideoTrack: io.livekit.android.room.track.LocalVideoTrack?,
    remoteVideoTracks: Map<String, io.livekit.android.room.track.RemoteVideoTrack>,
    remoteVideoStreams: List<com.example.media.RemoteVideoStream>
): List<RoomVideoStreamEntry> {
    val entries = mutableListOf<RoomVideoStreamEntry>()
    val addedIds = mutableSetOf<String>()
    if (isCamActive || localVideoTrack != null) {
        entries += RoomVideoStreamEntry(
            userId = currentUserId,
            displayName = myEffectiveName.ifBlank { userProfile.handle.ifBlank { "You" } },
            avatarColorHex = userProfile.avatarColorHex,
            staffTier = myStaffTier,
            isSelf = true,
            mirror = useFrontCamera,
            localTrack = localVideoTrack,
            isMicActive = isMicActive
        )
        addedIds += currentUserId
    }

    val myCompanionVidIdentity = "${currentUserId}_vid"
    val availableStreams = if (remoteVideoStreams.isNotEmpty()) {
        remoteVideoStreams
            .filter { it.identity != currentUserId && it.identity != myCompanionVidIdentity }
            .toMutableList()
    } else {
        remoteVideoTracks
            .filterKeys { it != currentUserId && it != myCompanionVidIdentity }
            .map { (id, track) ->
                com.example.media.RemoteVideoStream(identity = id, participantName = "", track = track)
            }.toMutableList()
    }

    fun resolvePeerMeta(uid: String): Triple<String, String, StaffTier> {
        val dir = directoryByUid[uid]
        val resolvedName = when {
            !dir?.effectiveDisplayName().isNullOrBlank() -> dir!!.effectiveDisplayName()
            !thread?.participantNamesById?.get(uid).isNullOrBlank() -> thread!!.participantNamesById[uid].orEmpty()
            uid == thread?.userAId -> thread.userAName.ifBlank { "Member" }
            uid == thread?.userBId -> thread.userBName.ifBlank { "Member" }
            else -> "Member"
        }
        val resolvedColor = when {
            !dir?.avatarColorHex.isNullOrBlank() -> dir!!.avatarColorHex
            uid == thread?.userAId -> thread.userAColorHex
            uid == thread?.userBId -> thread.userBColorHex
            else -> "#0088FF"
        }
        val resolvedTier = when {
            dir != null -> dir.tierEnum()
            uid == thread?.userAId -> StaffTier.fromRaw(thread.userATier)
            uid == thread?.userBId -> StaffTier.fromRaw(thread.userBTier)
            else -> StaffTier.USER
        }
        return Triple(resolvedName, resolvedColor, resolvedTier)
    }

    fun consumeBestStreamFor(uid: String, displayName: String): com.example.media.RemoteVideoStream? {
        val byIdentity = availableStreams.indexOfFirst {
            it.identity == uid || it.identity.removeSuffix("_vid") == uid
        }
        if (byIdentity >= 0) return availableStreams.removeAt(byIdentity)
        val cleanName = displayName.trim()
        if (cleanName.isNotEmpty() && !cleanName.equals("Member", ignoreCase = true)) {
            val byName = availableStreams.indexOfFirst {
                it.participantName.equals(cleanName, ignoreCase = true) ||
                    it.identity.equals(cleanName, ignoreCase = true)
            }
            if (byName >= 0) return availableStreams.removeAt(byName)
        }
        return null
    }

    val remoteEntriesWithoutTrackIndices = mutableListOf<Int>()
    val firestoreBroadcasterUids = thread?.videoBroadcasterIds
        .orEmpty()
        .filter { it.isNotBlank() && it != currentUserId }
        .distinct()

    firestoreBroadcasterUids.forEach { uid ->
        val (resolvedName, resolvedColor, resolvedTier) = resolvePeerMeta(uid)
        val directMatch = consumeBestStreamFor(uid, resolvedName)
        val idx = entries.size
        entries += RoomVideoStreamEntry(
            userId = uid,
            displayName = resolvedName,
            avatarColorHex = resolvedColor,
            staffTier = resolvedTier,
            isSelf = false,
            mirror = false,
            remoteTrack = directMatch?.track,
            isMicActive = false
        )
        addedIds += uid
        if (directMatch == null) {
            remoteEntriesWithoutTrackIndices += idx
        }
    }

    for (idx in remoteEntriesWithoutTrackIndices) {
        if (availableStreams.isEmpty()) break
        val fallbackStream = availableStreams.removeAt(0)
        entries[idx] = entries[idx].copy(remoteTrack = fallbackStream.track)
    }

    val otherDirectUid = if (thread != null && !thread.isGroup) {
        thread.otherUserId(currentUserId).takeIf { it.isNotBlank() }
    } else {
        null
    }
    val groupOtherUids = thread?.participantIds
        .orEmpty()
        .filter { it.isNotBlank() && it != currentUserId && it !in addedIds }

    availableStreams.forEach { stream ->
        val matchedUid: String? = when {
            thread?.participantIds?.contains(stream.identity) == true && stream.identity != currentUserId ->
                stream.identity
            otherDirectUid != null && otherDirectUid !in addedIds ->
                otherDirectUid
            stream.participantName.isNotBlank() ->
                groupOtherUids.firstOrNull { candidateUid ->
                    val (candName, _, _) = resolvePeerMeta(candidateUid)
                    candName.equals(stream.participantName.trim(), ignoreCase = true)
                }
            else -> null
        }

        if (matchedUid != null && matchedUid !in addedIds) {
            val (resolvedName, resolvedColor, resolvedTier) = resolvePeerMeta(matchedUid)
            entries += RoomVideoStreamEntry(
                userId = matchedUid,
                displayName = resolvedName,
                avatarColorHex = resolvedColor,
                staffTier = resolvedTier,
                isSelf = false,
                mirror = false,
                remoteTrack = stream.track,
                isMicActive = false
            )
            addedIds += matchedUid
        } else if (otherDirectUid != null && otherDirectUid in addedIds) {
            val existingIdx = entries.indexOfFirst { it.userId == otherDirectUid }
            if (existingIdx >= 0 && entries[existingIdx].remoteTrack == null) {
                entries[existingIdx] = entries[existingIdx].copy(remoteTrack = stream.track)
            }
        } else if (stream.identity.isNotBlank() && stream.identity !in addedIds) {
            val fallbackName = stream.participantName.trim().ifBlank { "Member" }
            entries += RoomVideoStreamEntry(
                userId = stream.identity,
                displayName = fallbackName,
                avatarColorHex = "#0088FF",
                staffTier = StaffTier.USER,
                isSelf = false,
                mirror = false,
                remoteTrack = stream.track,
                isMicActive = false
            )
            addedIds += stream.identity
        }
    }

    return entries
}

@Composable
private fun DmChatPttSyncEffects(
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myDisplayedStaffTier: StaffTier,
    myEffectiveName: String,
    otherName: String,
    isVoxOfficial: Boolean,
    isGroupAdmin: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    isUserOptedInPttHere: Boolean,
    isMutualPttActive: Boolean,
    isMyLiveAudioListenOn: Boolean,
    canUseListenOnlyLiveAudio: Boolean,
    canMyAccountUsePtt: Boolean,
    isVttOnlyPttMode: Boolean,
    isLockScreenPttEnabled: Boolean,
    isVolumeDownPttEnabled: Boolean,
    isMyPttEnabled: Boolean,
    hasOtherLiveListener: Boolean,
    isMyPttVttOn: Boolean,
    isGlobalPttVttEnabled: Boolean,
    isAnyThreadVttActive: Boolean,
    isInCall: Boolean,
    isPttPausedForCall: Boolean,
    blockedByGroupAdminTalking: Boolean,
    pttActiveThreadId: String?,
    hideMyNameInGroup: Boolean,
    onClearHideMyNameInGroup: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    var lastHandledPttMicOverrideMs by remember(thread?.id) { mutableLongStateOf(-1L) }
    var lastScreenshotNotifiedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(
        thread?.id,
        isGroupAdmin,
        blockedByGroupAdminTalking,
        thread?.pttEnabledUserIds,
        thread?.pttListenOnlyUserIds,
        thread?.pttVoiceToTextUserIds,
        thread?.pttDndUserIds,
        pttActiveThreadId
    ) {
        val activeTid = thread?.id
        if (!activeTid.isNullOrBlank() && !isVoxOfficial) {
            LivePttSessionManager.setThreadGroupAdminState(
                threadId = activeTid,
                isGroupAdmin = isGroupAdmin,
                blockedByAdmin = blockedByGroupAdminTalking,
                context = context
            )
            LivePttSessionManager.syncActiveThreadPttFlags(
                context = context,
                thread = thread,
                currentUserId = viewModel.currentUserId
            )
        }
        if (blockedByGroupAdminTalking) {
            if (LivePttSessionManager.isTransmitting.value) {
                LivePttSessionManager.setTransmitting(context, false)
            }
            viewModel.forceMuteForGroupAdminOverride()
        }
    }

    LaunchedEffect(thread?.id, thread?.pttMicOverrideAtMillis) {
        val activeTid = thread?.id ?: return@LaunchedEffect
        val overrideAt = thread.pttMicOverrideAtMillis
        if (lastHandledPttMicOverrideMs < 0L) {
            lastHandledPttMicOverrideMs = overrideAt
            return@LaunchedEffect
        }
        if (overrideAt > lastHandledPttMicOverrideMs) {
            lastHandledPttMicOverrideMs = overrideAt
            val by = thread.pttMicOverrideByName.ifBlank { "Staff" }
            LivePttSessionManager.forceReleaseMicFocus(
                context = context,
                threadId = activeTid,
                actorName = by
            )
            viewModel.forceMuteForGroupAdminOverride()
            snackbarHostState.showTopMessage(
                "🎙️ PTT mic was force-released by $by — audio focus reset."
            )
        }
    }

    DisposableEffect(isGroupAdmin, thread?.id) {
        val activeTid = thread?.id
        if (isGroupAdmin && !activeTid.isNullOrBlank()) {
            LivePttSessionManager.onTransmittingStateChanged = { tid, transmitting ->
                if (tid == activeTid) {
                    viewModel.setGroupAdminTalking(transmitting)
                }
            }
            onDispose {
                LivePttSessionManager.onTransmittingStateChanged = null
                if (thread?.groupAdminTalking == true) {
                    viewModel.setGroupAdminTalking(false)
                }
            }
        } else {
            onDispose { }
        }
    }

    DisposableEffect(context, thread?.id, amIKicked, isBlockedThread, myEffectiveName, myStaffTier, myDisplayedStaffTier) {
        val activeThreadId = thread?.id
        val activity = context.findActivity()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            activity != null &&
            !activeThreadId.isNullOrBlank() &&
            !amIKicked &&
            !isBlockedThread
        ) {
            val callback = Activity.ScreenCaptureCallback {
                val now = System.currentTimeMillis()
                if (now - lastScreenshotNotifiedMs >= 3_000L) {
                    lastScreenshotNotifiedMs = now
                    viewModel.sendScreenshotNotice(
                        userName = myEffectiveName,
                        senderTier = myStaffTier,
                        displayedSenderTier = myDisplayedStaffTier
                    )
                }
            }
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.DETECT_SCREEN_CAPTURE
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                runCatching {
                    activity.registerScreenCaptureCallback(activity.mainExecutor, callback)
                }
            }
            onDispose {
                runCatching {
                    activity.unregisterScreenCaptureCallback(callback)
                }
            }
        } else {
            onDispose { }
        }
    }

    LaunchedEffect(
        isUserOptedInPttHere,
        isMutualPttActive,
        isMyLiveAudioListenOn,
        canUseListenOnlyLiveAudio,
        canMyAccountUsePtt,
        isVttOnlyPttMode,
        isLockScreenPttEnabled,
        isVolumeDownPttEnabled,
        isMyPttEnabled,
        hasOtherLiveListener,
        isMyPttVttOn,
        isInCall,
        isPttPausedForCall,
        thread?.id,
        otherName,
        myEffectiveName
    ) {
        if (isPttPausedForCall) return@LaunchedEffect
        if (LivePttSessionManager.isAppInBackground.value) return@LaunchedEffect
        val currentThread = thread ?: return@LaunchedEffect
        val pttQuotaAllowed = com.example.media.UsageQuotaManager.canUsePttLive().first
        if (isUserOptedInPttHere && pttQuotaAllowed && isMutualPttActive && !isVttOnlyPttMode && !isInCall && !(!myStaffTier.isAdmin() && userProfile.disableMic)) {
            val micGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (micGranted) {
                LivePttSessionManager.ensureConnected(
                    context = context,
                    threadId = currentThread.id,
                    peerName = otherName,
                    myUserId = viewModel.currentUserId,
                    myDisplayName = myEffectiveName
                )
            }
        } else if (isUserOptedInPttHere && pttQuotaAllowed && canUseListenOnlyLiveAudio && isMyLiveAudioListenOn && !isInCall) {
            LivePttSessionManager.ensureConnectedListenOnly(
                context = context,
                threadId = currentThread.id,
                peerName = otherName,
                myUserId = viewModel.currentUserId,
                myDisplayName = myEffectiveName
            )
        } else if (isUserOptedInPttHere &&
            isMyPttEnabled &&
            isLockScreenPttEnabled &&
            canMyAccountUsePtt &&
            !isVoxOfficial &&
            !isInCall &&
            !LivePttSessionManager.hasActiveLivePttSession(excludeThreadId = currentThread.id)
        ) {
            LivePttSessionManager.armLockScreenPttStandby(
                context = context,
                threadId = currentThread.id,
                peerName = otherName,
                myUserId = viewModel.currentUserId,
                myDisplayName = myEffectiveName,
                hasOtherLiveListener = hasOtherLiveListener,
                senderSelfVttOn = isMyPttVttOn || !isMyPttEnabled
            )
        } else if (LivePttSessionManager.isThreadActiveOrConnected(currentThread.id) &&
            LivePttSessionManager.isListenOnlyMode.value &&
            !isMyLiveAudioListenOn
        ) {
            LivePttSessionManager.disconnectThread(context, currentThread.id)
        }
    }

    val isVolumeDownPttEnabledForWarmup by LivePttSessionManager.isVolumeDownPttEnabled.collectAsStateWithLifecycle()
    LaunchedEffect(
        thread?.id,
        isUserOptedInPttHere,
        isVttOnlyPttMode,
        isMyPttVttOn,
        isInCall,
        isVolumeDownPttEnabledForWarmup
    ) {
        if (thread != null &&
            !isInCall &&
            !LivePttSessionManager.isAppInBackground.value &&
            !LivePttSessionManager.hasActiveLivePttSession(excludeThreadId = thread.id) &&
            (isVolumeDownPttEnabledForWarmup ||
                isVttOnlyPttMode ||
                isMyPttVttOn ||
                isUserOptedInPttHere ||
                LivePttSessionManager.volumeDownVttTargetThreadId.value == thread.id)
        ) {
            LivePttSessionManager.warmUpPttSpeechRecognizer(context)
        }
    }

    LaunchedEffect(thread?.anonymousModeDisabled) {
        if (thread?.anonymousModeDisabled == true && hideMyNameInGroup) {
            onClearHideMyNameInGroup()
        }
    }
}

@Composable
private fun DmChatModalsPartOne(
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    messages: List<DirectMessage>,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myDisplayedStaffTier: StaffTier,
    myEffectiveName: String,
    isAppStaff: Boolean,
    isGroup: Boolean,
    isGroupAdmin: Boolean,
    isGroupSupervisor: Boolean,
    isGroupSupport: Boolean,
    isVoxOfficial: Boolean,
    isCamActive: Boolean,
    subMicDisabled: Boolean,
    otherUid: String,
    otherName: String,
    otherColorHex: String,
    otherPhotoBase64: String,
    otherTier: StaffTier,
    nowMillis: Long,
    pttActiveThreadIdGlobal: String?,
    pttActivePeerNameGlobal: String,
    directoryByUid: Map<String, DirectoryEntry>,
    friendships: List<Friendship>,
    activeStories: List<ProfilePost>,
    recentPosts: List<ProfilePost>,
    onLoadUserRecentPosts: (suspend (String) -> List<ProfilePost>)?,
    onOpenPost: ((ProfilePost) -> Unit)? = null,
    snackbarHostState: SnackbarHostState,
    showActiveVideoBackGuardDialog: Boolean,
    onDismissActiveVideoBackGuard: () -> Unit,
    reactionUsersTarget: Pair<String, List<String>>?,
    onDismissReactionUsers: () -> Unit,
    longPressDmMember: DmUserListMember?,
    onSetLongPressDmMember: (DmUserListMember?) -> Unit,
    onDismissLongPressDmMember: () -> Unit,
    viewReportTarget: Pair<String, String>?,
    onSetViewReportTarget: (Pair<String, String>?) -> Unit,
    warningTarget: Pair<String, String>?,
    onSetWarningTarget: (Pair<String, String>?) -> Unit,
    fullScreenPhotoBase64: String?,
    onDismissFullScreenPhoto: () -> Unit,
    photoLongPressMessage: DirectMessage?,
    onDismissPhotoLongPress: () -> Unit,
    profilePeekUserId: String?,
    onSetProfilePeekUserId: (String?) -> Unit,
    peekStoryGroup: UserStoryGroup?,
    onSetPeekStoryGroup: (UserStoryGroup?) -> Unit,
    showDmPttBroadcastVideoDialog: Boolean,
    onDismissDmPttBroadcastVideo: () -> Unit,
    pendingDmPttViewVideoTarget: Triple<String, String, Boolean>?,
    onDismissPendingDmPttViewVideo: () -> Unit,
    pendingPreJoinVideoChoice: Triple<String, String, Boolean>?,
    onDismissPendingPreJoinVideoChoice: () -> Unit,
    onSetShowUserListDrawer: (Boolean) -> Unit,
    onSetReportTargetMessage: (DirectMessage?) -> Unit,
    onSetReportTargetUser: (Pair<String, String>?) -> Unit,
    onSetPendingPreJoinMicRequest: (Triple<String, String, String>?) -> Unit,
    onRequestMicPermissionFor: (String) -> Unit,
    onStartDmVideoBroadcastNow: (Boolean) -> Unit,
    onOpenDmMiniVideoNow: (String, String, Boolean, DmVideoJoinMode?) -> Unit,
    onPopOutDmFloatingVideoNow: (String, String, Boolean, DmVideoJoinMode?) -> Unit,
    onSendFriendRequest: (DirectoryEntry) -> Unit,
    onAcceptFriendRequest: (Friendship) -> Unit,
    onOpenPrivateMessage: (String, String, String, StaffTier) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onSendWarning: (String, String, String) -> Unit,
    onBlockContact: (String, String) -> Unit,
    onUnblockContact: (String) -> Unit,
    onReactToStory: (ProfilePost, String) -> Unit,
    onLikeStory: ((ProfilePost) -> Unit)?,
    onDeleteStory: (ProfilePost) -> Unit,
    onLoadStoryVideoChunks: suspend (String) -> Result<List<ReelChunk>>,
    onObserveStoryComments: ((String) -> Flow<List<PostComment>>)?,
    onAddStoryComment: ((ProfilePost, String, () -> Unit) -> Unit)?,
    onReplyStoryComment: ((ProfilePost, String, PostComment, () -> Unit) -> Unit)?,
    onToggleStoryCommentReaction: ((String, String, String) -> Unit)?,
    onEditStoryComment: ((String, PostComment, String, () -> Unit) -> Unit)?,
    onDeleteStoryComment: ((String, String) -> Unit)?,
    onReportStoryContent: ((ProfilePost, String, ReportCategory, String, PostComment?, () -> Unit) -> Unit)?,
    onQuickReplyToStoryAuthor: ((String, String, String, StaffTier, String, String, (Boolean, String?) -> Unit) -> Unit)?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val openSafetyReportsByUserId = LocalOpenSafetyReportsByUserId.current
    val pendingVideoAudioConsent by viewModel.pendingVideoAudioConsent.collectAsStateWithLifecycle()
    val pendingPeerAudioJoinPrompt by viewModel.pendingPeerAudioJoinPrompt.collectAsStateWithLifecycle()

    if (showActiveVideoBackGuardDialog) {
        AlertDialog(
            onDismissRequest = onDismissActiveVideoBackGuard,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Your video is live",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Float your camera while navigating back, or end your live video before leaving this chat?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissActiveVideoBackGuard()
                        onPopOutDmFloatingVideoNow(viewModel.currentUserId, myEffectiveName, false, null)
                        onBack()
                    },
                    modifier = Modifier.testTag("dm_back_guard_float_video_button")
                ) {
                    Text("Float & Back")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onDismissActiveVideoBackGuard,
                        modifier = Modifier.testTag("dm_back_guard_stay_button")
                    ) {
                        Text("Stay")
                    }
                    TextButton(
                        onClick = {
                            onDismissActiveVideoBackGuard()
                            if (isCamActive) {
                                viewModel.toggleCallVideo(
                                    myName = myEffectiveName,
                                    myTier = myStaffTier,
                                    displayedTier = myDisplayedStaffTier
                                )
                            }
                            onBack()
                        },
                        modifier = Modifier.testTag("dm_back_guard_end_video_button")
                    ) {
                        Text("End Video", color = LiveCoral)
                    }
                }
            }
        )
    }

    reactionUsersTarget?.let { (emoji, uids) ->
        val fallbackNames = remember(thread, messages) {
            buildMap {
                thread?.participantNamesById?.forEach { (k, v) ->
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
                messages.forEach { m ->
                    if (m.senderId.isNotBlank() && m.senderName.isNotBlank()) {
                        putIfAbsent(m.senderId, m.senderName)
                    }
                }
            }
        }
        val reactors = remember(emoji, uids, directoryByUid, userProfile, fallbackNames) {
            resolveReactionReactors(
                userIds = uids,
                currentUserId = viewModel.currentUserId,
                myProfile = userProfile,
                directoryByUid = directoryByUid,
                fallbackNamesByUid = fallbackNames
            )
        }
        ReactionUsersDialog(
            emoji = emoji,
            reactors = reactors,
            currentUserId = viewModel.currentUserId,
            onDismiss = onDismissReactionUsers,
            onOpenUserProfile = { uid ->
                onDismissReactionUsers()
                onSetProfilePeekUserId(uid)
            }
        )
    }

    var pendingLongPressRemove by remember(thread?.id) { mutableStateOf<Pair<String, String>?>(null) }

    val lpMember = longPressDmMember
    if (lpMember != null && thread != null) {
        val targetUid = lpMember.uid
        val targetDirEntry = directoryByUid[targetUid]
        val targetFriendship = remember(friendships, targetUid, viewModel.currentUserId) {
            friendships.firstOrNull { it.otherUserId(viewModel.currentUserId) == targetUid }
        }
        val canUseGroupAdminOrStaffWrite = isGroup && (
            isGroupAdmin ||
                myStaffTier == StaffTier.ADMIN ||
                (isAppStaff && thread.hasStaffAccessOpen())
            )
        val canUseGroupSupportMod = isGroup &&
            (isGroupSupport || isGroupSupervisor) &&
            !lpMember.isGroupAdmin &&
            !lpMember.isSupport &&
            !lpMember.isSupervisor
        val targetAllowedForGroupMod = lpMember.staffTier != StaffTier.ADMIN &&
            (!lpMember.staffTier.isStaff() || myStaffTier == StaffTier.ADMIN) &&
            !lpMember.isGroupAdmin
        val canMuteInGroup = (canUseGroupAdminOrStaffWrite || canUseGroupSupportMod) && targetAllowedForGroupMod
        val canBounceInGroup = (canUseGroupAdminOrStaffWrite || canUseGroupSupportMod) && targetAllowedForGroupMod
        val canBanInGroup = canUseGroupAdminOrStaffWrite && targetAllowedForGroupMod
        val canMakeRoomAdminInGroup = canUseGroupAdminOrStaffWrite && targetAllowedForGroupMod && !lpMember.staffTier.isStaff()
        val targetRealTier = targetDirEntry?.tierEnum()?.takeIf { it != StaffTier.USER }
            ?: lpMember.staffTier
        val canRemoveFromGroup = isGroup && thread.canRemoveMember(
            actorUid = viewModel.currentUserId,
            targetUid = targetUid,
            actorTier = myStaffTier,
            targetTier = targetRealTier
        )
        val removeFromGroupSubtitle = when {
            myStaffTier == StaffTier.ADMIN -> "Admin: remove user from this group DM"
            myStaffTier == StaffTier.SUPPORT -> "Staff: remove user from this group DM"
            isGroupAdmin -> "Group Admin: remove user from this group DM"
            thread.wasInvitedBy(targetUid, viewModel.currentUserId) -> "Remove user you invited to this DM"
            else -> "Remove this user from the group DM"
        }
        val targetIsBlockedByMe = userProfile.blockedUserIds.contains(targetUid) ||
            (!isGroup && thread.isBlockedBy(viewModel.currentUserId))
        val roleSubtitle = when {
            lpMember.staffTier == StaffTier.ADMIN -> "App Owner Administrator"
            lpMember.staffTier == StaffTier.SUPPORT -> "Support Staff"
            lpMember.isGroupAdmin -> "Group Administrator"
            lpMember.isSupervisor -> if (thread.isCompanyThread()) "Supervisor" else "Room Admin"
            lpMember.isSupport -> "Group Support"
            isVoxOfficial -> "Mass DM Recipient"
            isGroup && thread.wasInvitedBy(targetUid, viewModel.currentUserId) -> "Group Member · Invited by you"
            isGroup -> "Group Member"
            else -> "Private DM"
        }

        UserListLongPressMenuDialog(
            targetUserId = targetUid,
            targetDisplayName = lpMember.displayName,
            targetColorHex = lpMember.colorHex,
            targetPhotoBase64 = lpMember.photoBase64,
            targetTier = lpMember.staffTier,
            targetRoleSubtitle = roleSubtitle,
            lastSeenLabel = targetDirEntry?.lastSeenText(viewerIsStaff = isAppStaff, nowMillis = nowMillis),
            isTargetRoomLeader = lpMember.isGroupAdmin || lpMember.isSupervisor || lpMember.isSupport,
            currentUserId = viewModel.currentUserId,
            friendship = targetFriendship,
            onAddFriend = {
                val entry = targetDirEntry ?: DirectoryEntry(
                    userId = targetUid,
                    displayName = lpMember.displayName,
                    avatarColorHex = lpMember.colorHex,
                    photoBase64 = lpMember.photoBase64,
                    staffTier = lpMember.staffTier.name
                )
                onSendFriendRequest(entry)
            },
            onAcceptFriendRequest = { friendship ->
                onAcceptFriendRequest(friendship)
            },
            onPrivateMessage = {
                onSetShowUserListDrawer(false)
                if (isGroup || isVoxOfficial) {
                    onOpenPrivateMessage(
                        targetUid,
                        lpMember.displayName,
                        lpMember.colorHex,
                        lpMember.staffTier
                    )
                }
            },
            onViewProfile = {
                onSetShowUserListDrawer(false)
                onSetProfilePeekUserId(targetUid)
            },
            isTargetMuted = lpMember.isMuted,
            isTargetRoomAdmin = lpMember.isSupervisor,
            modSectionTitle = if (isAppStaff || isGroupAdmin || isGroupSupport || isGroupSupervisor) {
                "Admin, Staff & Room Admin Controls"
            } else {
                "Group DM Controls"
            },
            banActionLabel = "Ban from Group",
            makeRoomAdminLabel = "Make Room Admin",
            removeRoomAdminLabel = "Remove Room Admin",
            openReportCount = openSafetyReportsByUserId[targetUid]?.size ?: 0,
            onViewReport = if (isAppStaff) {
                { onSetViewReportTarget(targetUid to lpMember.displayName) }
            } else null,
            onSendWarning = if (isAppStaff) {
                { onSetWarningTarget(targetUid to lpMember.displayName) }
            } else null,
            onRemoveFromGroup = if (canRemoveFromGroup) {
                {
                    pendingLongPressRemove = targetUid to lpMember.displayName
                }
            } else null,
            removeFromGroupLabel = "Remove User",
            removeFromGroupSubtitle = removeFromGroupSubtitle,
            onMuteToggle = if (canMuteInGroup) {
                { mute ->
                    viewModel.setGroupMemberMuted(targetUid, lpMember.displayName, mute)
                }
            } else null,
            onBounce = if (canBounceInGroup) {
                {
                    viewModel.bounceGroupMember(targetUid, lpMember.displayName)
                }
            } else null,
            onBan = if (canBanInGroup) {
                {
                    viewModel.banGroupMember(
                        targetUserId = targetUid,
                        targetName = lpMember.displayName,
                        alsoRemoveFromParticipants = isAppStaff
                    )
                }
            } else null,
            onToggleRoomAdmin = if (canMakeRoomAdminInGroup) {
                {
                    viewModel.setGroupSupervisor(
                        targetUserId = targetUid,
                        targetName = lpMember.displayName,
                        makeSupervisor = !lpMember.isSupervisor
                    )
                }
            } else null,
            isTargetBlocked = targetIsBlockedByMe,
            onBlockToggle = if (!isVoxOfficial && targetUid != viewModel.currentUserId && lpMember.staffTier != StaffTier.ADMIN) {
                {
                    onSetShowUserListDrawer(false)
                    if (targetIsBlockedByMe) {
                        onUnblockContact(targetUid)
                    } else {
                        onBlockContact(targetUid, lpMember.displayName)
                    }
                }
            } else null,
            onReportUser = if (!isVoxOfficial && !isAppStaff && targetUid != viewModel.currentUserId) {
                {
                    onSetShowUserListDrawer(false)
                    onSetReportTargetUser(targetUid to lpMember.displayName)
                }
            } else null,
            hasExternalSubWindowOpen = viewReportTarget != null || warningTarget != null,
            onDismiss = onDismissLongPressDmMember
        )
    }

    pendingLongPressRemove?.let { (targetUid, targetName) ->
        AlertDialog(
            onDismissRequest = { pendingLongPressRemove = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PersonRemove,
                    contentDescription = "Remove user from DM",
                    tint = LiveCoral
                )
            },
            title = {
                Text(
                    text = "Remove $targetName from this DM?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "$targetName will be removed from this DM and immediately disconnected from any active Live PTT or voice session."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingLongPressRemove = null
                        viewModel.removeGroupMember(
                            targetUserId = targetUid,
                            targetName = targetName,
                            actorName = myEffectiveName,
                            actorTier = myStaffTier
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("dm_longpress_confirm_remove_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingLongPressRemove = null },
                    modifier = Modifier.testTag("dm_longpress_cancel_remove_button")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("dm_longpress_remove_confirm_dialog")
        )
    }

    viewReportTarget?.let { (targetUid, targetName) ->
        StaffUserReportsDialog(
            targetName = targetName,
            reports = openSafetyReportsByUserId[targetUid].orEmpty(),
            onDismiss = { onSetViewReportTarget(null) }
        )
    }

    warningTarget?.let { (targetUid, targetName) ->
        StaffSendWarningDialog(
            targetName = targetName,
            onSendWarning = { warningMessage ->
                onSendWarning(targetUid, targetName, warningMessage)
            },
            onDismiss = { onSetWarningTarget(null) }
        )
    }

    fullScreenPhotoBase64?.let { photo ->
        FullScreenPhotoDialog(
            photoBase64 = photo,
            contentDescription = "Snapped photo",
            onDismiss = onDismissFullScreenPhoto
        )
    }

    photoLongPressMessage?.let { targetPhotoMsg ->
        val isOwnPhoto = targetPhotoMsg.senderId == viewModel.currentUserId
        DmPhotoLongPressDialog(
            senderName = targetPhotoMsg.senderName.ifBlank { "Member" },
            isOwnPhoto = isOwnPhoto,
            onSavePhoto = {
                val res = DmPhotoActionsHelper.savePhotoToGallery(
                    context = context,
                    base64 = targetPhotoMsg.imageBase64,
                    senderName = targetPhotoMsg.senderName
                )
                scope.launch {
                    snackbarHostState.showTopMessage(
                        res.getOrElse { it.message ?: "Could not save photo." }
                    )
                }
            },
            onSharePhoto = {
                val res = DmPhotoActionsHelper.sharePhoto(
                    context = context,
                    base64 = targetPhotoMsg.imageBase64,
                    senderName = targetPhotoMsg.senderName
                )
                if (res.isFailure) {
                    scope.launch {
                        snackbarHostState.showTopMessage(
                            res.exceptionOrNull()?.message ?: "Could not share photo."
                        )
                    }
                }
            },
            onReportPhoto = if (targetPhotoMsg.senderId.isNotBlank()) {
                {
                    if (isOwnPhoto) {
                        onSetReportTargetMessage(targetPhotoMsg)
                    } else {
                        onSetReportTargetUser(targetPhotoMsg.senderId to targetPhotoMsg.senderName.ifBlank { "Member" })
                    }
                }
            } else null,
            onDeleteOwnPhoto = if (isOwnPhoto) {
                { viewModel.deleteOwnMessage(targetPhotoMsg) }
            } else null,
            onDismiss = onDismissPhotoLongPress
        )
    }

    profilePeekUserId?.let { peekUid ->
        val peekDir = directoryByUid[peekUid]
        val peekFriendship = remember(friendships, peekUid, viewModel.currentUserId) {
            friendships.firstOrNull { it.otherUserId(viewModel.currentUserId) == peekUid }
        }
        val fallbackName = when {
            peekUid == viewModel.currentUserId -> userProfile.effectiveDisplayName()
            peekUid == otherUid -> otherName
            else -> thread?.participantNamesById?.get(peekUid)?.ifBlank { null }
                ?: peekDir?.effectiveDisplayName()
                ?: "Member"
        }
        val fallbackColor = when {
            peekUid == viewModel.currentUserId -> userProfile.avatarColorHex
            peekUid == otherUid -> otherColorHex
            else -> peekDir?.avatarColorHex ?: "#0088FF"
        }
        val fallbackPhoto = when {
            peekUid == viewModel.currentUserId -> userProfile.photoBase64
            peekUid == otherUid -> otherPhotoBase64
            else -> peekDir?.photoBase64.orEmpty()
        }
        val fallbackTier = when {
            peekUid == viewModel.currentUserId -> myStaffTier
            peekUid == otherUid -> otherTier
            else -> peekDir?.tierEnum() ?: StaffTier.USER
        }
        val peekRoleSubtitle = when {
            fallbackTier == StaffTier.ADMIN -> "App Owner Administrator"
            fallbackTier == StaffTier.SUPPORT -> "Support Staff"
            isGroup && thread?.groupAdminId == peekUid -> "Group Administrator"
            else -> ""
        }
        ProfilePeekBottomSheet(
            targetUserId = peekUid,
            directoryEntry = peekDir,
            fallbackDisplayName = fallbackName,
            fallbackColorHex = fallbackColor,
            fallbackPhotoBase64 = fallbackPhoto,
            fallbackTier = fallbackTier,
            roleSubtitle = peekRoleSubtitle,
            isRoomLeader = isGroup && thread?.groupAdminId == peekUid,
            currentUserId = viewModel.currentUserId,
            isViewerStaff = myStaffTier.isStaff(),
            friendship = peekFriendship,
            activeStories = activeStories,
            recentPosts = recentPosts,
            onLoadRecentPosts = onLoadUserRecentPosts,
            onOpenPost = onOpenPost,
            showMessageButton = isGroup && peekUid != viewModel.currentUserId,
            onWatchStory = { group ->
                onSetProfilePeekUserId(null)
                onSetPeekStoryGroup(group)
            },
            onAddFriend = onSendFriendRequest,
            onAcceptFriendRequest = onAcceptFriendRequest,
            onMessageUser = if (isGroup && peekUid != viewModel.currentUserId) {
                {
                    onOpenPrivateMessage(peekUid, fallbackName, fallbackColor, fallbackTier)
                }
            } else null,
            onOpenFullProfile = {
                onOpenUserProfile(peekUid)
            },
            onOpenStaffAdminMenu = if (myStaffTier.isStaff() && peekUid != viewModel.currentUserId && !isVoxOfficial) {
                {
                    val peekStatus = peekDir?.displayedStatusFor(
                        viewerIsStaff = true,
                        nowMillis = nowMillis
                    ) ?: PresenceStatus.OFFLINE
                    onSetLongPressDmMember(
                        DmUserListMember(
                            uid = peekUid,
                            displayName = fallbackName,
                            colorHex = fallbackColor,
                            photoBase64 = fallbackPhoto,
                            staffTier = fallbackTier,
                            status = peekStatus,
                            isSelf = false,
                            isGroupAdmin = thread?.isGroupAdmin(peekUid) == true,
                            isSupervisor = thread?.isGroup == true && thread.isGroupSupervisor(peekUid),
                            isSupport = thread?.isGroup == true && thread.isGroupSupport(peekUid),
                            isMuted = thread?.isMutedInGroup(peekUid) == true,
                            isOnMic = false,
                            isPttEnabled = thread?.isPttEnabledFor(peekUid) == true
                        )
                    )
                }
            } else null,
            onDismiss = { onSetProfilePeekUserId(null) }
        )
    }

    peekStoryGroup?.let { group ->
        FullScreenStoryViewerDialog(
            storyGroups = listOf(group),
            initialGroupIndex = 0,
            currentUserId = viewModel.currentUserId,
            isAdmin = myStaffTier.isAdmin(),
            onReactToStory = onReactToStory,
            onDeleteStory = onDeleteStory,
            onMessageAuthor = { uid, name, color, tier ->
                onSetPeekStoryGroup(null)
                if (isGroup || uid != otherUid) {
                    onOpenPrivateMessage(uid, name, color, tier)
                }
            },
            onOpenAuthorProfile = { uid ->
                onSetPeekStoryGroup(null)
                onSetProfilePeekUserId(uid)
            },
            onDismiss = { onSetPeekStoryGroup(null) },
            onLoadStoryVideoChunks = onLoadStoryVideoChunks,
            onLikeStory = onLikeStory,
            onObserveStoryComments = onObserveStoryComments,
            onAddStoryComment = onAddStoryComment,
            onReplyStoryComment = onReplyStoryComment,
            onToggleStoryCommentReaction = onToggleStoryCommentReaction,
            onEditStoryComment = onEditStoryComment,
            onDeleteStoryComment = onDeleteStoryComment,
            onReportContent = onReportStoryContent,
            sourceScreen = "dm",
            onQuickReplyToStory = onQuickReplyToStoryAuthor
        )
    }

    if (showDmPttBroadcastVideoDialog) {
        DmPttBroadcastVideoDialog(
            peerLabel = pttActivePeerNameGlobal.ifBlank { otherName },
            onEndPttAndBroadcast = {
                onDismissDmPttBroadcastVideo()
                LivePttSessionManager.endPttSessionAndDisableInThread(
                    context = context,
                    threadId = pttActiveThreadIdGlobal.orEmpty(),
                    disconnectAllDmThreads = true,
                    notifyDmUsers = true,
                    senderDisplayNameOverride = myEffectiveName,
                    senderTierOverride = myDisplayedStaffTier
                )
                onStartDmVideoBroadcastNow(false)
            },
            onKeepPttVideoOnly = {
                onDismissDmPttBroadcastVideo()
                onStartDmVideoBroadcastNow(true)
            },
            onDismiss = onDismissDmPttBroadcastVideo
        )
    }

    pendingDmPttViewVideoTarget?.let { (targetUid, targetName, popOutFloating) ->
        DmPttViewVideoDialog(
            peerLabel = pttActivePeerNameGlobal.ifBlank { otherName },
            targetName = targetName,
            onEndPttAndWatch = {
                onDismissPendingDmPttViewVideo()
                LivePttSessionManager.endPttSessionAndDisableInThread(
                    context = context,
                    threadId = pttActiveThreadIdGlobal.orEmpty(),
                    disconnectAllDmThreads = true,
                    notifyDmUsers = true,
                    senderDisplayNameOverride = myEffectiveName,
                    senderTierOverride = myDisplayedStaffTier
                )
                if (popOutFloating) {
                    onPopOutDmFloatingVideoNow(targetUid, targetName, false, null)
                } else {
                    onOpenDmMiniVideoNow(targetUid, targetName, false, null)
                }
            },
            onKeepPttAndWatch = {
                onDismissPendingDmPttViewVideo()
                if (popOutFloating) {
                    onPopOutDmFloatingVideoNow(targetUid, targetName, true, null)
                } else {
                    onOpenDmMiniVideoNow(targetUid, targetName, true, null)
                }
            },
            onDismiss = onDismissPendingDmPttViewVideo
        )
    }

    pendingPreJoinVideoChoice?.let { (targetUid, targetName, popOutFloating) ->
        DmPreJoinVideoChoiceDialog(
            targetName = targetName,
            onJoinVideoOnly = {
                onDismissPendingPreJoinVideoChoice()
                if (popOutFloating) {
                    onPopOutDmFloatingVideoNow(targetUid, targetName, false, DmVideoJoinMode.VIDEO_ONLY)
                } else {
                    onOpenDmMiniVideoNow(targetUid, targetName, false, DmVideoJoinMode.VIDEO_ONLY)
                }
            },
            onJoinAudioOnly = {
                onDismissPendingPreJoinVideoChoice()
                if (subMicDisabled || (!myStaffTier.isAdmin() && userProfile.disableMic)) {
                    scope.launch {
                        snackbarHostState.showTopMessage("Microphone access is disabled on your account.")
                    }
                } else {
                    val micGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (micGranted) {
                        viewModel.joinAudioOnlyOnThread(myEffectiveName)
                    } else {
                        onSetPendingPreJoinMicRequest(Triple(targetUid, targetName, "AUDIO"))
                        onRequestMicPermissionFor("PREJOIN_AUDIO_ONLY")
                    }
                }
            },
            onJoinVideoAndAudio = {
                onDismissPendingPreJoinVideoChoice()
                if (subMicDisabled || (!myStaffTier.isAdmin() && userProfile.disableMic)) {
                    if (popOutFloating) {
                        onPopOutDmFloatingVideoNow(targetUid, targetName, false, DmVideoJoinMode.LISTEN_ONLY)
                    } else {
                        onOpenDmMiniVideoNow(targetUid, targetName, false, DmVideoJoinMode.LISTEN_ONLY)
                    }
                } else {
                    val micGranted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (micGranted) {
                        if (popOutFloating) {
                            onPopOutDmFloatingVideoNow(targetUid, targetName, false, DmVideoJoinMode.VIDEO_AND_AUDIO)
                        } else {
                            onOpenDmMiniVideoNow(targetUid, targetName, false, DmVideoJoinMode.VIDEO_AND_AUDIO)
                        }
                    } else {
                        onSetPendingPreJoinMicRequest(
                            Triple(
                                targetUid,
                                targetName,
                                if (popOutFloating) "FLOAT" else "MINI"
                            )
                        )
                        onRequestMicPermissionFor("PREJOIN_VIDEO_AND_AUDIO")
                    }
                }
            },
            onDismiss = onDismissPendingPreJoinVideoChoice
        )
    }

    pendingVideoAudioConsent?.let { prompt ->
        DmVideoAudioConsentDialog(
            broadcasterName = prompt.broadcasterName,
            onAccept = {
                if (subMicDisabled) {
                    viewModel.declineVideoCallAudioTransmit(
                        customNotice = "Your microphone has been disabled by your company owner — staying in listen-only mode."
                    )
                    return@DmVideoAudioConsentDialog
                }
                if (!myStaffTier.isAdmin() && userProfile.disableMic) {
                    viewModel.declineVideoCallAudioTransmit(
                        customNotice = "Microphone access is disabled on your account — staying in listen-only mode."
                    )
                    return@DmVideoAudioConsentDialog
                }
                val micGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (micGranted) {
                    viewModel.acceptVideoCallAudioTransmit(myEffectiveName)
                } else {
                    onRequestMicPermissionFor("VIDEO_AUDIO_ACCEPT")
                }
            },
            onDecline = { viewModel.declineVideoCallAudioTransmit() }
        )
    }

    pendingPeerAudioJoinPrompt?.let { audioPrompt ->
        DmPeerAudioJoinPromptDialog(
            peerName = audioPrompt.peerName,
            isBroadcasterSide = audioPrompt.isBroadcasterSide,
            onAcceptAudioAndMic = {
                if (subMicDisabled || (!myStaffTier.isAdmin() && userProfile.disableMic)) {
                    viewModel.clearPendingPeerAudioJoinPromptListenOnly()
                    return@DmPeerAudioJoinPromptDialog
                }
                val micGranted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (micGranted) {
                    viewModel.clearPendingPeerAudioJoinPromptAndAccept(myEffectiveName)
                } else {
                    onRequestMicPermissionFor("PEER_AUDIO_JOIN_ACCEPT")
                }
            },
            onListenOnly = { viewModel.clearPendingPeerAudioJoinPromptListenOnly() },
            onKeepOff = { viewModel.dismissPeerAudioJoinPromptKeepMuted() }
        )
    }
}

@Composable
private fun DmChatModalsPartTwo(
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myDisplayedStaffTier: StaffTier,
    myEffectiveName: String,
    isGroup: Boolean,
    isVoxOfficial: Boolean,
    isAppStaff: Boolean,
    isGroupAdminOrAppAdmin: Boolean,
    canManageGroupDm: Boolean,
    canManageWorkOrders: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    isSending: Boolean,
    otherUid: String,
    otherName: String,
    baseOtherName: String,
    hideMyNameInGroup: Boolean,
    globalReadReceiptsEnabled: Boolean,
    directoryEntries: List<DirectoryEntry>,
    directoryByUid: Map<String, DirectoryEntry>,
    allDirectThreads: List<DirectThread>,
    snackbarHostState: SnackbarHostState,
    showDmBannerAuthorMenu: Boolean,
    onSetShowDmBannerAuthorMenu: (Boolean) -> Unit,
    showDmBannerDialog: Boolean,
    onSetShowDmBannerDialog: (Boolean) -> Unit,
    isEditingOwnDmBanner: Boolean,
    onSetIsEditingOwnDmBanner: (Boolean) -> Unit,
    onSetClosedBannerKey: (String?) -> Unit,
    showPriorityChirpDialog: Boolean,
    onDismissPriorityChirp: () -> Unit,
    showKickPaidMemberDialog: Boolean,
    onDismissKickPaidMember: () -> Unit,
    showBlockContactDialog: Boolean,
    onDismissBlockContact: () -> Unit,
    showAddPersonSheet: Boolean,
    onDismissAddPersonSheet: () -> Unit,
    showFriendCustomizationDialog: Boolean,
    onDismissFriendCustomization: () -> Unit,
    showChatPrivacyDialog: Boolean,
    onDismissChatPrivacy: () -> Unit,
    showQuickThumbEmojiPicker: Boolean,
    onDismissQuickThumbEmojiPicker: () -> Unit,
    actionTargetMessage: DirectMessage?,
    onDismissActionTargetMessage: () -> Unit,
    editingVoxMessage: DirectMessage?,
    onSetEditingVoxMessage: (DirectMessage?) -> Unit,
    editingOwnMessage: DirectMessage?,
    onSetEditingOwnMessage: (DirectMessage?) -> Unit,
    deletingVoxMessage: DirectMessage?,
    onSetDeletingVoxMessage: (DirectMessage?) -> Unit,
    reportTargetMessage: DirectMessage?,
    onSetReportTargetMessage: (DirectMessage?) -> Unit,
    showGroupAdminSheet: Boolean,
    onSetShowGroupAdminSheet: (Boolean) -> Unit,
    showSendGroupAlertDialog: Boolean,
    onSetShowSendGroupAlertDialog: (Boolean) -> Unit,
    workOrderTarget: Pair<String, String>?,
    onSetWorkOrderTarget: (Pair<String, String>?) -> Unit,
    showEmployeeRequestDialog: Boolean,
    onDismissEmployeeRequest: () -> Unit,
    showRequestStaffHelpDialog: Boolean,
    onDismissRequestStaffHelp: () -> Unit,
    staffHelpReasonDraft: String,
    onStaffHelpReasonDraftChange: (String) -> Unit,
    showReportUserPickerDialog: Boolean,
    onDismissReportUserPicker: () -> Unit,
    reportTargetUser: Pair<String, String>?,
    onSetReportTargetUser: (Pair<String, String>?) -> Unit,
    onOpenBuyPoints: () -> Unit,
    onKickPaidMember: (String, String) -> Unit,
    onBlockContact: (String, String) -> Unit,
    onAddUserToChat: (DirectThread, DirectoryEntry) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

    if (showDmBannerAuthorMenu && thread != null && thread.hasActiveBanner() && thread.bannerAuthorId == viewModel.currentUserId) {
        val activeBannerKey = "${thread.bannerAuthorId}_${thread.bannerExpiresAtMillis}"
        com.example.ui.components.DmBannerAuthorOptionsDialog(
            bannerText = thread.bannerText,
            remainingLabel = thread.bannerRemainingLabel(),
            isBusy = isSending,
            onEdit = {
                onSetShowDmBannerAuthorMenu(false)
                onSetIsEditingOwnDmBanner(true)
                onSetShowDmBannerDialog(true)
            },
            onDelete = {
                viewModel.deleteScrollingBanner(
                    onSuccess = { onSetShowDmBannerAuthorMenu(false) }
                )
            },
            onCloseBanner = {
                onSetClosedBannerKey(activeBannerKey)
                onSetShowDmBannerAuthorMenu(false)
            },
            onDismiss = { onSetShowDmBannerAuthorMenu(false) }
        )
    }

    if (showDmBannerDialog && thread != null) {
        val editingOwn = isEditingOwnDmBanner && thread.hasActiveBanner() && thread.bannerAuthorId == viewModel.currentUserId
        com.example.ui.components.PurchaseDmBannerDialog(
            pointsBalance = userProfile.pointsBalance,
            isSending = isSending,
            existingBannerText = if (thread.hasActiveBanner()) thread.bannerText else "",
            existingBannerColorHex = if (thread.hasActiveBanner()) thread.bannerColorHex else "",
            isEditMode = editingOwn,
            isStaffFreePerks = myStaffTier.isStaff(),
            isGroup = isGroup,
            onBuyBanner = { bannerText, colorHex ->
                if (editingOwn) {
                    viewModel.editScrollingBanner(
                        bannerText = bannerText,
                        colorHex = colorHex,
                        onSuccess = {
                            onSetShowDmBannerDialog(false)
                            onSetIsEditingOwnDmBanner(false)
                        }
                    )
                } else {
                    viewModel.purchaseScrollingBanner(
                        bannerText = bannerText,
                        colorHex = colorHex,
                        buyerName = myEffectiveName,
                        staffTier = myStaffTier,
                        onInsufficientPoints = onOpenBuyPoints,
                        onSuccess = {
                            onSetClosedBannerKey(null)
                            onSetShowDmBannerDialog(false)
                            onSetIsEditingOwnDmBanner(false)
                        }
                    )
                }
            },
            onGoBuyPoints = onOpenBuyPoints,
            onDismiss = {
                onSetShowDmBannerDialog(false)
                onSetIsEditingOwnDmBanner(false)
            }
        )
    }

    if (showPriorityChirpDialog && thread != null && !isGroup) {
        val chirpContext = LocalContext.current
        val chirpLimiterVersion by com.example.security.PriorityChirpRateLimiter.stateVersion.collectAsStateWithLifecycle()
        var chirpClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(showPriorityChirpDialog) {
            if (myStaffTier != StaffTier.ADMIN) {
                viewModel.syncPriorityChirpQuota()
            }
            while (true) {
                chirpClockMs = System.currentTimeMillis()
                kotlinx.coroutines.delay(1000L)
            }
        }
        val chirpQuotaStatus = remember(
            myStaffTier,
            viewModel.currentUserId,
            chirpLimiterVersion,
            chirpClockMs
        ) {
            if (myStaffTier == StaffTier.ADMIN) null
            else com.example.security.PriorityChirpRateLimiter.getQuotaStatus(
                context = chirpContext,
                uid = viewModel.currentUserId,
                nowMs = chirpClockMs
            )
        }
        val recipientDirEntry = directoryEntries.firstOrNull { it.userId == otherUid }
        val recipientOptedIn = thread.isPriorityChirpOptedIn(otherUid) ||
            (recipientDirEntry?.priorityChirpOptIn == true)
        com.example.ui.components.PriorityBreakInChirpDialog(
            recipientName = otherName,
            recipientOptedIn = recipientOptedIn,
            myThreadOptIn = thread.isPriorityChirpOptedIn(viewModel.currentUserId),
            myGlobalOptIn = userProfile.priorityChirpOptIn,
            pointsBalance = userProfile.pointsBalance,
            isSending = isSending,
            isStaffFreePerks = myStaffTier.isStaff(),
            quotaStatus = chirpQuotaStatus,
            onToggleMyThreadOptIn = { optIn -> viewModel.setPriorityChirpOptIn(optIn) },
            onSendPriorityChirp = { msg, cost ->
                viewModel.sendPriorityBreakInChirp(
                    senderName = myEffectiveName,
                    senderTier = myStaffTier,
                    messageText = msg,
                    pointsCost = cost,
                    displayedSenderTier = myDisplayedStaffTier,
                    onInsufficientPoints = onOpenBuyPoints,
                    onCloseDialog = onDismissPriorityChirp
                )
            },
            onGoBuyPoints = onOpenBuyPoints,
            onDismiss = onDismissPriorityChirp
        )
    }

    if (showKickPaidMemberDialog && otherUid.isNotBlank()) {
        AlertDialog(
            onDismissRequest = onDismissKickPaidMember,
            title = { Text("Kick $otherName?") },
            text = {
                Text(
                    "Remove $otherName from private messaging you? They will immediately be blocked from sending messages in this chat."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onKickPaidMember(otherUid, otherName)
                        onDismissKickPaidMember()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("dm_confirm_kick_button")
                ) {
                    Text("Kick Member")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissKickPaidMember) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBlockContactDialog && otherUid.isNotBlank()) {
        AlertDialog(
            onDismissRequest = onDismissBlockContact,
            title = { Text("Block $otherName?") },
            text = {
                Text(
                    "Blocking $otherName will remove them from your friends list and stop all incoming private messages from them. You can unblock them later from this chat or Safety Center."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBlockContact(otherUid, otherName)
                        onDismissBlockContact()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("dm_confirm_block_button")
                ) {
                    Text("Block Contact")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBlockContact) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddPersonSheet && thread != null) {
        DmAddPersonBottomSheet(
            thread = thread,
            isGroup = isGroup,
            currentUserId = viewModel.currentUserId,
            userProfile = userProfile,
            myStaffTier = myStaffTier,
            isAppStaff = isAppStaff,
            directoryEntries = directoryEntries,
            allDirectThreads = allDirectThreads,
            onAddUser = { candidate ->
                onDismissAddPersonSheet()
                onAddUserToChat(thread, candidate)
            },
            onDismiss = onDismissAddPersonSheet
        )
    }

    if (showFriendCustomizationDialog && !isGroup && otherUid.isNotBlank()) {
        com.example.ui.components.FriendCustomizationDialog(
            friendUserId = otherUid,
            originalName = baseOtherName,
            onDismiss = onDismissFriendCustomization,
            onSaved = { savedNick ->
                scope.launch {
                    snackbarHostState.showTopMessage(
                        if (savedNick.isNotBlank()) "Saved custom nickname \"$savedNick\" & sound preferences."
                        else "Updated sound & nickname preferences."
                    )
                }
            }
        )
    }

    if (showChatPrivacyDialog && thread != null) {
        ChatPrivacyOptionsDialog(
            currentDurationSec = thread.disappearingDurationSec,
            isReadReceiptsEnabledForMe = thread.isReadReceiptsEnabledFor(viewModel.currentUserId),
            globalReadReceiptsEnabled = globalReadReceiptsEnabled,
            isOtherReadReceiptsEnabled = if (!isGroup && otherUid.isNotBlank()) {
                thread.isReadReceiptsEnabledFor(otherUid)
            } else {
                true
            },
            otherName = otherName,
            isGroup = isGroup,
            onSelectDisappearingDuration = { sec ->
                viewModel.setDisappearingDuration(sec)
            },
            onToggleReadReceipts = { enabled ->
                viewModel.setReadReceiptsEnabled(enabled)
            },
            onDismiss = onDismissChatPrivacy
        )
    }

    if (showQuickThumbEmojiPicker) {
        DmQuickEmojiPickerDialog(
            onSelectEmoji = { emoji ->
                onDismissQuickThumbEmojiPicker()
                viewModel.sendMessage(
                    senderName = myEffectiveName,
                    senderTier = myStaffTier,
                    text = emoji,
                    hideSenderName = isGroup && (thread?.anonymousModeDisabled != true) && hideMyNameInGroup,
                    displayedSenderTier = myDisplayedStaffTier
                )
            },
            onDismiss = onDismissQuickThumbEmojiPicker
        )
    }

    actionTargetMessage?.let { targetMsg ->
        DmMessageOptionsDialog(
            targetMsg = targetMsg,
            currentUserId = viewModel.currentUserId,
            myEffectiveName = myEffectiveName,
            myStaffTier = myStaffTier,
            isVoxOfficial = isVoxOfficial,
            amIKicked = amIKicked,
            isBlockedThread = isBlockedThread,
            pinnedMessageIds = thread?.allPinnedMessageIds().orEmpty().toSet(),
            onToggleReaction = { emoji -> viewModel.toggleMessageReaction(targetMsg, emoji) },
            onCopy = { shareableText ->
                clipboardManager.setText(AnnotatedString(shareableText))
                scope.launch { snackbarHostState.showTopMessage("Message copied") }
            },
            onShare = { shareableText ->
                runCatching {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareableText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share message"))
                }
            },
            onEditVox = { onSetEditingVoxMessage(targetMsg) },
            onDeleteVox = { onSetDeletingVoxMessage(targetMsg) },
            onPinToggle = { isPinnedTarget ->
                if (isPinnedTarget) {
                    viewModel.unpinMessage(
                        messageId = targetMsg.id,
                        actorName = myEffectiveName
                    )
                } else {
                    viewModel.pinMessage(targetMsg, myEffectiveName)
                }
            },
            onEditOwn = { onSetEditingOwnMessage(targetMsg) },
            onDeleteOwn = { viewModel.deleteOwnMessage(targetMsg) },
            onDeleteForMe = { viewModel.deleteMessageForMe(targetMsg) },
            onReport = { onSetReportTargetMessage(targetMsg) },
            onDismiss = onDismissActionTargetMessage
        )
    }

    editingVoxMessage?.let { editMsg ->
        DmEditVoxMessageDialog(
            editMsg = editMsg,
            myStaffTier = myStaffTier,
            myEffectiveName = myEffectiveName,
            onSave = { newText, newSenderName, onDone ->
                viewModel.editVoxOfficialMessage(
                    message = editMsg,
                    newText = newText,
                    actorTier = myStaffTier,
                    newSenderName = newSenderName
                ) {
                    onDone()
                }
            },
            onDismiss = { onSetEditingVoxMessage(null) }
        )
    }

    editingOwnMessage?.let { editMsg ->
        DmEditOwnMessageDialog(
            editMsg = editMsg,
            myStaffTier = myStaffTier,
            onSave = { newText, onDone ->
                viewModel.editOwnMessage(
                    message = editMsg,
                    newText = newText,
                    actorTier = myStaffTier
                ) {
                    onDone()
                }
            },
            onDismiss = { onSetEditingOwnMessage(null) }
        )
    }

    deletingVoxMessage?.let { deleteMsg ->
        DmDeleteVoxMessageDialog(
            onConfirmDelete = { onDone ->
                viewModel.deleteVoxOfficialMessage(
                    message = deleteMsg,
                    actorTier = myStaffTier
                ) {
                    onDone()
                }
            },
            onDismiss = { onSetDeletingVoxMessage(null) }
        )
    }

    reportTargetMessage?.let { reportingMsg ->
        DmReportMessageDialog(
            reportingMsg = reportingMsg,
            currentUserId = viewModel.currentUserId,
            onSubmit = { category, details, onDone ->
                viewModel.reportMessage(
                    reporterName = myEffectiveName,
                    message = reportingMsg,
                    category = category,
                    details = details,
                    onReported = onDone
                )
            },
            onDismiss = { onSetReportTargetMessage(null) }
        )
    }

    if (showGroupAdminSheet && thread != null && canManageGroupDm) {
        com.example.ui.components.GroupDmAdminControlsSheet(
            thread = thread,
            currentUserId = viewModel.currentUserId,
            isGroupAdminOrAppAdmin = isGroupAdminOrAppAdmin,
            isAppStaff = isAppStaff,
            isAppAdmin = myStaffTier == StaffTier.ADMIN,
            directoryByUid = directoryByUid,
            canManageWorkOrders = canManageWorkOrders,
            onDismiss = { onSetShowGroupAdminSheet(false) },
            onToggleMute = { uid, name, mute ->
                viewModel.setGroupMemberMuted(uid, name, mute)
            },
            onBounce24h = { uid, name ->
                viewModel.bounceGroupMember(uid, name)
            },
            onRemoveBounce = { uid, name ->
                viewModel.removeGroupBounce(uid, name)
            },
            onBanUser = { uid, name ->
                viewModel.banGroupMember(uid, name, alsoRemoveFromParticipants = isAppStaff)
            },
            onUnbanUser = { uid, name ->
                viewModel.unbanGroupMember(uid, name)
            },
            onEditGroupName = { newName ->
                viewModel.staffEditGroupName(newName, userProfile.effectiveDisplayName())
            },
            onRemoveMember = { uid, name ->
                viewModel.removeGroupMember(
                    targetUserId = uid,
                    targetName = name,
                    actorName = myEffectiveName,
                    actorTier = myStaffTier
                )
            },
            onSetGroupDisabled = { disabled, reason ->
                viewModel.staffSetGroupDisabled(disabled, reason, userProfile.effectiveDisplayName())
            },
            onToggleSupportStaff = { uid, name, promote ->
                viewModel.setGroupSupportStaff(uid, name, promote)
            },
            onToggleSupervisor = { uid, name, makeSupervisor ->
                viewModel.setGroupSupervisor(uid, name, makeSupervisor)
            },
            onSendWorkOrderClick = { uid, name ->
                onSetShowGroupAdminSheet(false)
                onSetWorkOrderTarget(uid to name)
            },
            onTogglePttAllowed = { uid, name, allowed ->
                viewModel.setGroupPttAllowed(uid, name, allowed)
            },
            onToggleAnonymousModeDisabled = { disableAnon ->
                viewModel.setGroupAnonymousModeDisabled(disableAnon, userProfile.effectiveDisplayName())
            },
            onOpenSendGroupAlert = {
                onSetShowSendGroupAlertDialog(true)
            }
        )
    }

    if (showSendGroupAlertDialog && thread != null && isGroup && (isGroupAdminOrAppAdmin || isAppStaff)) {
        val alertRecipientCount = (thread.participantIds.size - 1).coerceAtLeast(0)
        com.example.ui.components.SendGroupUrgentAlertDialog(
            groupTitle = thread.displayTitle(viewModel.currentUserId),
            recipientCount = alertRecipientCount,
            isSending = isSending,
            onSendAlert = { alertTitle, alertMessage ->
                viewModel.sendGroupUrgentAlert(
                    senderName = myEffectiveName,
                    senderTier = myStaffTier,
                    title = alertTitle,
                    message = alertMessage,
                    displayedSenderTier = myDisplayedStaffTier,
                    onSuccess = { onSetShowSendGroupAlertDialog(false) }
                )
            },
            onDismiss = { onSetShowSendGroupAlertDialog(false) }
        )
    }

    workOrderTarget?.let { (targetUid, targetName) ->
        if (thread != null) {
            SendWorkOrderDialog(
                targetName = targetName,
                onDismiss = { onSetWorkOrderTarget(null) },
                onSend = { orderType, priority, title, body ->
                    onSetWorkOrderTarget(null)
                    val senderRole = when {
                        myStaffTier == StaffTier.ADMIN -> "App Admin"
                        thread.isGroupAdmin(viewModel.currentUserId) -> "Owner"
                        else -> "Supervisor"
                    }
                    viewModel.sendWorkOrderFromChat(
                        senderName = userProfile.effectiveDisplayName(),
                        senderRole = senderRole,
                        targetUserId = targetUid,
                        targetName = targetName,
                        orderType = orderType,
                        priority = priority,
                        title = title,
                        body = body
                    )
                }
            )
        }
    }

    if (showEmployeeRequestDialog && thread != null) {
        SubmitEmployeeRequestDialog(
            onDismiss = onDismissEmployeeRequest,
            onSubmit = { category, subject, details, urgent ->
                onDismissEmployeeRequest()
                viewModel.submitEmployeeRequestFromChat(
                    requesterName = userProfile.effectiveDisplayName(),
                    category = category,
                    subject = subject,
                    details = details,
                    urgent = urgent
                )
            }
        )
    }

    if (showRequestStaffHelpDialog && thread != null) {
        val isSupportEscalation = myStaffTier == StaffTier.SUPPORT
        AlertDialog(
            onDismissRequest = onDismissRequestStaffHelp,
            icon = {
                Icon(
                    imageVector = if (isSupportEscalation) Icons.Rounded.AdminPanelSettings else Icons.Rounded.SupportAgent,
                    contentDescription = if (isSupportEscalation) "Request Admin to DM" else "Request Staff & Admin Help",
                    tint = if (isSupportEscalation) LiveCoral else SafetyEmerald
                )
            },
            title = {
                Text(
                    if (isSupportEscalation) "Request Admin to This DM"
                    else "Request Staff & Admin Help"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isSupportEscalation) {
                            "Send an immediate alert to App Admins so an Admin can join this DM right away."
                        } else {
                            "Need help in this DM? Requesting help sends an alert to VOX Support Staff & Admins so they can join this DM to assist."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = staffHelpReasonDraft,
                        onValueChange = { onStaffHelpReasonDraftChange(it.take(240)) },
                        label = {
                            Text(
                                if (isSupportEscalation) "Note for Admin (Optional)"
                                else "Describe the issue (Optional)"
                            )
                        },
                        placeholder = {
                            Text(
                                if (isSupportEscalation) "e.g., Need Admin action or review in this chat…"
                                else "e.g., Harassment, spam, or need help in this chat…"
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("business_staff_help_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = staffHelpReasonDraft
                        onDismissRequestStaffHelp()
                        if (isSupportEscalation) {
                            viewModel.requestAdminInDm(
                                staffName = userProfile.effectiveDisplayName(),
                                reason = reason,
                                threadLabel = otherName
                            )
                        } else {
                            viewModel.requestBusinessStaffHelp(
                                reason = reason,
                                requesterName = userProfile.effectiveDisplayName(),
                                threadLabel = otherName
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSupportEscalation) LiveCoral else SafetyEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag(
                        if (isSupportEscalation) "confirm_request_admin_dm_button"
                        else "confirm_request_business_staff_help_button"
                    )
                ) {
                    Text(if (isSupportEscalation) "Notify Admins Now" else "Request Help Now")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRequestStaffHelp) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showReportUserPickerDialog && thread != null && isGroup) {
        DmReportUserPickerDialog(
            thread = thread,
            currentUserId = viewModel.currentUserId,
            directoryByUid = directoryByUid,
            onPickUser = { uid, name ->
                onDismissReportUserPicker()
                onSetReportTargetUser(uid to name)
            },
            onDismiss = onDismissReportUserPicker
        )
    }

    reportTargetUser?.let { (targetUid, targetName) ->
        DmReportUserDialog(
            targetUid = targetUid,
            targetName = targetName,
            onSubmit = { category, details, onDone ->
                viewModel.reportGroupMember(
                    reporterName = userProfile.effectiveDisplayName(),
                    targetUserId = targetUid,
                    targetName = targetName,
                    category = category,
                    details = details,
                    onReported = onDone
                )
            },
            onDismiss = { onSetReportTargetUser(null) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DmChatTopHeaderBar(
    thread: DirectThread?,
    currentUserId: String,
    isVoxOfficial: Boolean,
    isAppStaff: Boolean,
    isGroup: Boolean,
    isGroupAdmin: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    otherUid: String,
    otherName: String,
    otherColorHex: String,
    otherPhotoBase64: String,
    otherTier: StaffTier,
    otherDisplayedStatus: PresenceStatus,
    otherHidingTrueOnline: Boolean,
    directoryByUid: Map<String, DirectoryEntry>,
    isInCall: Boolean,
    isMicActive: Boolean,
    isCamActive: Boolean,
    isConnectingCall: Boolean,
    isListenOnlyVoiceCall: Boolean,
    isOutgoingRinging: Boolean,
    isMutualPttActive: Boolean,
    isMyPttEnabled: Boolean,
    isOtherPttEnabled: Boolean,
    canUseGroupPtt: Boolean,
    isThisThreadTransmitting: Boolean,
    isVolumeDownPttEnabled: Boolean,
    showTopActionsPanel: Boolean,
    showQuickVolumeControl: Boolean,
    onBack: () -> Unit,
    onHeaderProfileClick: () -> Unit,
    onHeaderProfileLongClick: (() -> Unit)? = null,
    onOpenUserList: () -> Unit,
    onSendPingKnock: () -> Unit = {},
    onOpenPriorityChirp: () -> Unit = {},
    onOpenAddPersonSheet: () -> Unit = {},
    onToggleTopActions: () -> Unit,
    onMicCallToggle: () -> Unit,
    onVideoCallToggle: () -> Unit,
    onToggleDmPtt: () -> Unit,
    onAudioRouteSwitched: (String) -> Unit,
    onToggleVolumeControl: () -> Unit,
    isSupportOnly: Boolean = false,
    onRequestHelpOrAdmin: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 38.dp, height = 48.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag("dm_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Chats",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }

        val isGiftReceived = thread?.isGiftReceivedThread() == true
        val headerProfileEnabled = (!isGiftReceived && isVoxOfficial && isAppStaff) || (!isVoxOfficial && (isGroup || otherUid.isNotBlank()))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .combinedClickable(
                    enabled = headerProfileEnabled,
                    onClick = { onHeaderProfileClick() },
                    onLongClick = onHeaderProfileLongClick?.let { longClick ->
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            longClick()
                        }
                    }
                )
                .padding(end = 4.dp)
                .testTag("dm_header_profile_link")
        ) {
            Box(modifier = Modifier.size(36.dp)) {
                if (isVoxOfficial) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isGiftReceived) ModAmber else SnapBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isGiftReceived) Icons.Rounded.CardGiftcard else Icons.Rounded.Verified,
                            contentDescription = if (isGiftReceived) "Gift Received" else "Official VOX Message",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (isGroup) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = "Group chat",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    SpeakingAvatarCircle(
                        displayName = otherName,
                        colorHex = otherColorHex,
                        speakingLevel = 0f,
                        micActive = isInCall && isMicActive,
                        size = 36.dp,
                        photoBase64 = otherPhotoBase64,
                        userId = otherUid
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(1.5.dp)
                    ) {
                        PresenceStatusDot(
                            status = otherDisplayedStatus,
                            size = 9.dp,
                            modifier = Modifier.testTag("dm_header_presence_dot")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(7.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = otherName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp
                    ),
                    color = when {
                        isGiftReceived -> ModAmber
                        isVoxOfficial -> SnapBlue
                        isGroup -> MaterialTheme.colorScheme.onSurface
                        else -> usernameColor(otherTier, userId = otherUid)
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .openReportUsernameBorder(if (!isGroup && !isVoxOfficial) otherUid else null)
                        .testTag("dm_header_username")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isVoxOfficial) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = (if (isGiftReceived) ModAmber else SnapBlue).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (isGiftReceived) "GIFT" else "OFFICIAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp
                                ),
                                color = if (isGiftReceived) ModAmber else SnapBlue,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    } else if (!isGroup && (otherTier == StaffTier.ADMIN || otherTier == StaffTier.SUPPORT)) {
                        val roleTint = usernameColor(otherTier)
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = roleTint.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, roleTint.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("dm_header_role_badge")
                        ) {
                            Text(
                                text = if (otherTier == StaffTier.ADMIN) "ADMIN" else "SUPPORT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp
                                ),
                                color = roleTint,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    val showOutgoingRingState = isOutgoingRinging ||
                        (thread?.isOutgoingVoiceCallRingingFor(currentUserId) == true)
                    Text(
                        text = when {
                            isGiftReceived -> "VOX Gift Relay · No replies"
                            isVoxOfficial && isAppStaff -> "Staff can chime in"
                            isVoxOfficial -> "Announcements"
                            showOutgoingRingState -> "Ringing…"
                            isListenOnlyVoiceCall -> "Live Call · Listen Only"
                            isInCall -> "Live Call"
                            isMutualPttActive -> "Live PTT"
                            isGroup -> "${thread?.participantIds?.size ?: 0} members"
                            otherHidingTrueOnline -> "Online"
                            else -> otherDisplayedStatus.label
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = when {
                            isGiftReceived -> ModAmber
                            isVoxOfficial -> SnapBlue
                            showOutgoingRingState -> ModAmber
                            isInCall || isListenOnlyVoiceCall || isMutualPttActive -> SafetyEmerald
                            !isGroup && otherDisplayedStatus == PresenceStatus.ONLINE -> PresenceOnlineGreen
                            !isGroup && otherDisplayedStatus == PresenceStatus.IDLE -> ModAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (thread != null && !isGroup && !isVoxOfficial && !amIKicked && !isBlockedThread) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onSendPingKnock() }
                        .testTag("dm_header_ping_knock_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Sensors,
                                contentDescription = "Ping friend to talk",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenPriorityChirp() }
                        .testTag("dm_header_priority_chirp_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Priority Chirp",
                                tint = ModAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (thread != null && !isVoxOfficial && !amIKicked && !isBlockedThread) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenAddPersonSheet() }
                        .testTag("dm_header_add_friend_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add friend to group",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (thread != null && !isGiftReceived && (!isVoxOfficial || isAppStaff)) {
                val memberCount = computeDmUserListMemberIds(
                    thread = thread,
                    directoryKeys = directoryByUid.keys,
                    currentUserId = currentUserId,
                    isMassVoxStaffList = isVoxOfficial && isAppStaff
                ).size
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onOpenUserList() }
                        .testTag("dm_open_user_list_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = "Open user list ($memberCount)",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .heightIn(min = 14.dp)
                        ) {
                            Text(
                                text = "$memberCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 8.5.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }

            if (!isVoxOfficial && !amIKicked && !isBlockedThread && thread != null) {
                val hasLiveAudio = isInCall || isMicActive || isCamActive || isMutualPttActive || isMyPttEnabled
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 40.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable { onToggleTopActions() }
                        .testTag("dm_toggle_top_actions_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = if (showTopActionsPanel) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (showTopActionsPanel) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = if (showTopActionsPanel) {
                                        "Collapse chat menu"
                                    } else {
                                        "Expand chat menu"
                                    },
                                    tint = if (showTopActionsPanel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (hasLiveAudio && !showTopActionsPanel) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isThisThreadTransmitting || isMicActive) LiveCoral else SafetyEmerald)
                            )
                        }
                    }
                }
            }
        }
    }

    if (!isVoxOfficial && !amIKicked && !isBlockedThread && thread != null) {
        val isRingingOutgoingNow = isOutgoingRinging ||
            thread.isOutgoingVoiceCallRingingFor(currentUserId)
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            DmHeaderCompactIconButton(
                icon = when {
                    isRingingOutgoingNow -> Icons.Rounded.CallEnd
                    isMicActive -> Icons.Rounded.Mic
                    else -> Icons.Rounded.Call
                },
                contentDescription = when {
                    isRingingOutgoingNow -> "Cancel Ringing Call"
                    isMicActive -> "Mute Voice Call"
                    else -> "Voice Call"
                },
                containerColor = when {
                    isRingingOutgoingNow -> LiveCoral
                    isMicActive && isGroupAdmin -> ModAmber
                    isMicActive -> SafetyEmerald
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (isRingingOutgoingNow || isMicActive) Color.White else MaterialTheme.colorScheme.primary,
                enabled = !isConnectingCall,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                testTag = "dm_mic_call_button",
                onClick = onMicCallToggle
            )

            DmHeaderCompactIconButton(
                icon = Icons.Rounded.Videocam,
                contentDescription = if (isCamActive) "Turn off Video Call" else "Video Call",
                containerColor = if (isCamActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (isCamActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                enabled = !isConnectingCall,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                testTag = "dm_video_call_button",
                onClick = onVideoCallToggle
            )

            DmHeaderCompactIconButton(
                icon = if (!canUseGroupPtt && !isMyPttEnabled) Icons.Rounded.MicOff else Icons.Rounded.RecordVoiceOver,
                contentDescription = when {
                    isMutualPttActive -> "PTT Live — tap to leave"
                    isMyPttEnabled -> "PTT Ready — tap to turn off"
                    isOtherPttEnabled -> "Join PTT"
                    else -> "Join PTT"
                },
                containerColor = when {
                    !canUseGroupPtt && !isMyPttEnabled -> MaterialTheme.colorScheme.surfaceVariant
                    isMutualPttActive && isGroupAdmin -> ModAmber
                    isMutualPttActive -> SafetyEmerald
                    isMyPttEnabled -> MaterialTheme.colorScheme.primary
                    isOtherPttEnabled -> ModAmber.copy(alpha = 0.22f)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = when {
                    !canUseGroupPtt && !isMyPttEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    isMutualPttActive -> Color.White
                    isMyPttEnabled -> MaterialTheme.colorScheme.onPrimary
                    isOtherPttEnabled -> ModAmber
                    else -> MaterialTheme.colorScheme.primary
                },
                borderColor = if (isOtherPttEnabled && !isMyPttEnabled) ModAmber.copy(alpha = 0.65f) else null,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                testTag = "dm_toggle_ptt_button",
                onClick = onToggleDmPtt
            )

            AudioOutputSwitcherButton(
                testTag = "dm_topbar_audio_output_button",
                isAudioSessionActive = isInCall || isListenOnlyVoiceCall || isMutualPttActive || isRingingOutgoingNow,
                circleSize = 36.dp,
                touchWidth = 48.dp,
                iconSize = 19.dp,
                onRouteSwitched = { route -> onAudioRouteSwitched(route.label) }
            )

            if (isVolumeDownPttEnabled) {
                DmHeaderCompactIconButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (showQuickVolumeControl) "Hide volume controls" else "Adjust volume",
                    containerColor = if (showQuickVolumeControl) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (showQuickVolumeControl) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    circleSize = 36.dp,
                    touchWidth = 48.dp,
                    iconSize = 19.dp,
                    testTag = "dm_volume_control_toggle_button",
                    onClick = onToggleVolumeControl
                )
            }

            if (isSupportOnly) {
                val adminAlreadyRequested = thread.isAdminEscalationRequested()
                DmHeaderCompactIconButton(
                    icon = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "Request Admin to DM",
                    containerColor = if (adminAlreadyRequested) LiveCoral else LiveCoral.copy(alpha = 0.16f),
                    contentColor = if (adminAlreadyRequested) Color.White else LiveCoral,
                    borderColor = LiveCoral.copy(alpha = 0.65f),
                    circleSize = 36.dp,
                    touchWidth = 48.dp,
                    iconSize = 19.dp,
                    testTag = "dm_header_request_admin_button",
                    onClick = onRequestHelpOrAdmin
                )
            } else if (!isAppStaff) {
                val helpActive = thread.staffHelpRequested
                DmHeaderCompactIconButton(
                    icon = Icons.Rounded.SupportAgent,
                    contentDescription = if (helpActive) "Staff & Admin Help Active" else "Request Staff & Admin Help",
                    containerColor = if (helpActive) SafetyEmerald else ModAmber.copy(alpha = 0.16f),
                    contentColor = if (helpActive) Color.White else ModAmber,
                    borderColor = (if (helpActive) SafetyEmerald else ModAmber).copy(alpha = 0.65f),
                    circleSize = 36.dp,
                    touchWidth = 48.dp,
                    iconSize = 19.dp,
                    testTag = "dm_header_request_help_button",
                    onClick = onRequestHelpOrAdmin
                )
            }
        }
    }
}

@Composable
private fun DmMessagesAreaBox(
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    messagesState: UiState<List<DirectMessage>>,
    visibleMessages: List<DirectMessage>,
    listState: LazyListState,
    snackbarHostState: SnackbarHostState,
    isGroup: Boolean,
    isVoxOfficial: Boolean,
    isGroupLockedOut: Boolean,
    amIBannedInGroup: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    amIMutedInGroup: Boolean,
    otherUid: String,
    otherName: String,
    otherColorHex: String,
    otherPhotoBase64: String,
    otherTier: StaffTier,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myEffectiveName: String,
    directoryByUid: Map<String, DirectoryEntry>,
    globalReadReceiptsEnabled: Boolean,
    expiryClockMs: Long,
    heardClipIds: Set<String>,
    playingVoiceMessageId: String?,
    voicePlaybackProgress: Float,
    voicePlayer: VoiceNotePlayer,
    reactStripMessageId: String?,
    isMyPttEnabled: Boolean,
    canMyAccountUsePtt: Boolean,
    isVolumeDownPttEnabled: Boolean,
    isFloatingPttEnabled: Boolean,
    floatingDockedThreadId: String?,
    isThisThreadTransmitting: Boolean,
    isVttOnlyPttMode: Boolean,
    thisThreadRemoteSpeaker: String?,
    blockedByGroupAdminTalking: Boolean,
    isInCall: Boolean,
    subPttDisabled: Boolean,
    subMicDisabled: Boolean,
    activeVideoBroadcasterIds: Set<String>,
    dmVideoStreamEntries: List<RoomVideoStreamEntry>,
    dmViewedCameraUserIds: List<String>,
    dmFloatingCameraUserIds: Set<String>,
    onBack: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onLongPressPhoto: (DirectMessage) -> Unit,
    onProfilePeek: (String) -> Unit,
    onToggleReactStrip: (String) -> Unit,
    onDismissReactStrip: () -> Unit,
    onOpenMessageOptions: (DirectMessage) -> Unit,
    onQuickReply: (DirectMessage) -> Unit,
    onLongPressReaction: (String, List<String>) -> Unit,
    onTapVideoBroadcastNotice: (String, String) -> Unit,
    onRequestMicCallToggle: () -> Unit,
    onLaunchOneTapVoiceToText: () -> Unit,
    onRequestMicPermissionForPtt: () -> Unit,
    onPopOutFloatingVideo: (String, String) -> Unit,
    onPopOutFloatingBlock: (List<RoomVideoStreamEntry>) -> Unit,
    onCloseDmVideoCamera: (String) -> Unit,
    onCloseAllDmVideoWindows: () -> Unit,
    canOpenQuickSnapCamera: Boolean = false,
    onOpenQuickSnapCamera: () -> Unit = {},
    onOpenViewOnceSnap: (DirectMessage) -> Unit = {},
    onOpenQuickVideo: (DirectMessage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activePttTheme by LivePttSessionManager.activePttTheme.collectAsStateWithLifecycle()
    val autoPlayingMessageId by com.example.media.VoiceNoteAutoPlayManager.playingMessageId.collectAsStateWithLifecycle()
    val threadIdForAutoPlay = thread?.id.orEmpty()
    var initialVoiceBaselineCaptured by remember(threadIdForAutoPlay) { mutableStateOf(false) }
    val seenVoiceMessageIds = remember(threadIdForAutoPlay) { mutableSetOf<String>() }

    LaunchedEffect(messagesState, visibleMessages, threadIdForAutoPlay, viewModel.currentUserId) {
        if (messagesState !is UiState.Success || threadIdForAutoPlay.isBlank()) return@LaunchedEffect
        if (!initialVoiceBaselineCaptured) {
            visibleMessages.forEach { existingMsg ->
                if (existingMsg.id.isNotBlank()) seenVoiceMessageIds.add(existingMsg.id)
            }
            initialVoiceBaselineCaptured = true
            return@LaunchedEffect
        }
        visibleMessages.forEach { msg ->
            if (msg.id.isNotBlank() && seenVoiceMessageIds.add(msg.id)) {
                if (msg.hasVoiceNote() && msg.senderId != viewModel.currentUserId) {
                    com.example.media.VoiceNoteAutoPlayManager.enqueueDirectMessageIfEligible(
                        context = context,
                        currentUserId = viewModel.currentUserId,
                        threadId = threadIdForAutoPlay,
                        message = msg
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        if (isGroupLockedOut) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("dm_group_lockout_card"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (amIBannedInGroup) Icons.Rounded.Block else Icons.Rounded.TimerOff,
                    contentDescription = if (amIBannedInGroup) "Banned from Group DM" else "Bounced from Group DM",
                    tint = if (amIBannedInGroup) LiveCoral else ModAmber,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (amIBannedInGroup) "Banned from Group DM" else "Bounced for 24 Hours",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (amIBannedInGroup) LiveCoral else ModAmber,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (amIBannedInGroup) {
                        "The Group DM Administrator has banned you from participating in this group chat."
                    } else {
                        "You were bounced by the Group DM Administrator. Remaining time: ${thread?.remainingGroupBounceLabel(viewModel.currentUserId, expiryClockMs).orEmpty()}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBack) {
                    Text("Back to Chats")
                }
            }
        } else when (messagesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = messagesState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            is UiState.Success -> {
                if (visibleMessages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        SpeakingAvatarCircle(
                            displayName = otherName,
                            colorHex = otherColorHex,
                            speakingLevel = 0f,
                            micActive = false,
                            size = 72.dp,
                            photoBase64 = otherPhotoBase64
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = otherName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = usernameColor(otherTier, userId = otherUid)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (thread?.isDisappearingEnabled() == true) {
                                "Disappearing messages (${thread.disappearingLabel()}) are enabled in this chat."
                            } else {
                                "Send a message, voice note, snap a picture, or start a live mic/video call."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val showReadReceipts = !isGroup &&
                        otherUid.isNotBlank() &&
                        globalReadReceiptsEnabled &&
                        (thread?.areReadReceiptsMutual(viewModel.currentUserId, otherUid) == true)
                    val otherLastReadMs = if (otherUid.isNotBlank()) {
                        thread?.lastReadMillisFor(otherUid) ?: 0L
                    } else {
                        0L
                    }
                    val latestMyMessageId = remember(visibleMessages, viewModel.currentUserId) {
                        visibleMessages.lastOrNull { it.senderId == viewModel.currentUserId }?.id
                    }
                    val isDockedCirclePttShown = isMyPttEnabled &&
                        canMyAccountUsePtt &&
                        thread != null &&
                        isFloatingPttEnabled &&
                        floatingDockedThreadId == thread.id
                    val unheardIncomingClips = remember(visibleMessages, viewModel.currentUserId, heardClipIds) {
                        visibleMessages.filter {
                            it.hasVoiceNote() &&
                                it.senderId != viewModel.currentUserId &&
                                !heardClipIds.contains(it.id)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        if (unheardIncomingClips.isNotEmpty()) {
                            val nextUnheard = unheardIncomingClips.first()
                            val nextUnheardIdx = visibleMessages.indexOfFirst { it.id == nextUnheard.id }
                            val nextTimeLabel = formatTimestampShort(nextUnheard.createdAt)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LiveCoral.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .clickable {
                                        com.example.media.VoiceNoteAutoPlayManager.stopCurrentPlayback(clearQueue = false)
                                        com.example.media.PttReplayPrefs.markClipHeard(
                                            context,
                                            viewModel.currentUserId,
                                            nextUnheard.id
                                        )
                                        voicePlayer.togglePlay(
                                            messageId = nextUnheard.id,
                                            audioBase64 = nextUnheard.audioBase64,
                                            scope = scope,
                                            onError = { errMsg ->
                                                scope.launch { snackbarHostState.showTopMessage(errMsg) }
                                            }
                                        )
                                        if (nextUnheardIdx >= 0) {
                                            scope.launch { listState.animateScrollToItem(nextUnheardIdx) }
                                        }
                                    }
                                    .testTag("dm_unheard_ptt_clips_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = LiveCoral,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Replay unheard PTT clip",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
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
                                            text = "From ${nextUnheard.senderName}" +
                                                (if (nextTimeLabel.isNotBlank()) " · $nextTimeLabel" else "") +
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
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        LaunchedEffect(reactStripMessageId) {
                            val targetId = reactStripMessageId ?: return@LaunchedEffect
                            val targetIdx = visibleMessages.indexOfFirst { it.id == targetId }
                            if (targetIdx >= 0 && targetIdx == visibleMessages.lastIndex) {
                                listState.animateScrollToItem(targetIdx, scrollOffset = 10_000)
                            }
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 12.dp,
                                bottom = when {
                                    isDockedCirclePttShown && canOpenQuickSnapCamera -> 152.dp
                                    isDockedCirclePttShown -> 92.dp
                                    canOpenQuickSnapCamera -> 74.dp
                                    else -> 12.dp
                                }
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(visibleMessages, key = { _, it -> it.id }) { idx, msg ->
                                val prevMsg = visibleMessages.getOrNull(idx - 1)
                                val nextMsg = visibleMessages.getOrNull(idx + 1)
                                val isPlayingThis = playingVoiceMessageId == msg.id || autoPlayingMessageId == msg.id
                                val isMine = msg.senderId == viewModel.currentUserId
                                val isUnheardClip = !isMine && msg.hasVoiceNote() && !heardClipIds.contains(msg.id)
                                val msgCreatedMs = msg.createdAt?.toDate()?.time ?: 0L
                                val prevCreatedMs = prevMsg?.createdAt?.toDate()?.time ?: 0L
                                val nextCreatedMs = nextMsg?.createdAt?.toDate()?.time ?: 0L

                                val msgGroupable = !msg.isSystemNotice() && !msg.isPriorityChirp() && !msg.isGroupUrgentAlert() && !msg.isPingKnock()
                                val prevGroupable = prevMsg != null && !prevMsg.isSystemNotice() && !prevMsg.isPriorityChirp() && !prevMsg.isGroupUrgentAlert() && !prevMsg.isPingKnock()
                                val nextGroupable = nextMsg != null && !nextMsg.isSystemNotice() && !nextMsg.isPriorityChirp() && !nextMsg.isGroupUrgentAlert() && !nextMsg.isPingKnock()

                                val isGroupedWithPrev = msgGroupable && prevGroupable && prevMsg != null &&
                                    shouldGroupConsecutiveMessages(
                                        prevSenderId = prevMsg.senderId,
                                        prevSenderName = prevMsg.senderName,
                                        prevMillis = prevCreatedMs,
                                        currSenderId = msg.senderId,
                                        currSenderName = msg.senderName,
                                        currMillis = msgCreatedMs,
                                        prevExtraKey = prevMsg.hideSenderName.toString(),
                                        currExtraKey = msg.hideSenderName.toString()
                                    )
                                val isGroupedWithNext = msgGroupable && nextGroupable && nextMsg != null &&
                                    shouldGroupConsecutiveMessages(
                                        prevSenderId = msg.senderId,
                                        prevSenderName = msg.senderName,
                                        prevMillis = msgCreatedMs,
                                        currSenderId = nextMsg.senderId,
                                        currSenderName = nextMsg.senderName,
                                        currMillis = nextCreatedMs,
                                        prevExtraKey = msg.hideSenderName.toString(),
                                        currExtraKey = nextMsg.hideSenderName.toString()
                                    )
                                val showTimeBreak = (idx == 0 && msgCreatedMs > 0L) ||
                                    (idx > 0 && shouldShowTimeDivider(prevCreatedMs, msgCreatedMs))
                                val isReadByOther = isMine && showReadReceipts &&
                                    msgCreatedMs > 0L && otherLastReadMs >= msgCreatedMs
                                val senderDir = directoryByUid[msg.senderId]
                                val senderPhoto = if (isMine) {
                                    userProfile.photoBase64
                                } else {
                                    senderDir?.photoBase64.orEmpty()
                                }
                                val senderColorHex = if (isMine) {
                                    userProfile.avatarColorHex
                                } else {
                                    senderDir?.avatarColorHex ?: "#0088FF"
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (idx == 0 || isGroupedWithPrev || showTimeBreak) 0.dp else 10.dp)
                                ) {
                                    if (showTimeBreak) {
                                        ChatTimeBreakDivider(label = formatSmartTimeDividerLabel(msgCreatedMs))
                                    }
                                    SnapChatMessageBlock(
                                        message = msg,
                                        currentUserId = viewModel.currentUserId,
                                        isMe = isMine,
                                        isVoxOfficial = isVoxOfficial,
                                        isPinned = !isVoxOfficial && (thread?.isMessagePinned(msg.id) == true),
                                        isGroupedWithPrev = isGroupedWithPrev && !showTimeBreak,
                                        isGroupedWithNext = isGroupedWithNext,
                                        senderPhotoBase64 = senderPhoto,
                                        senderAvatarColorHex = senderColorHex,
                                        nowMs = expiryClockMs,
                                        showReadReceipt = !isVoxOfficial && isMine && showReadReceipts && !msg.isSystemNotice(),
                                        isReadByOther = isReadByOther,
                                        showReadTimeLabel = !isVoxOfficial && isMine && msg.id == latestMyMessageId && isReadByOther,
                                        otherReadMillis = otherLastReadMs,
                                        isPlayingVoice = isPlayingThis,
                                        voicePlaybackProgress = if (isPlayingThis) voicePlaybackProgress else 0f,
                                        isUnheardVoiceClip = isUnheardClip,
                                        onToggleVoicePlay = {
                                            if (autoPlayingMessageId == msg.id) {
                                                com.example.media.VoiceNoteAutoPlayManager.stopCurrentPlayback(clearQueue = false)
                                            } else {
                                                com.example.media.VoiceNoteAutoPlayManager.stopCurrentPlayback(clearQueue = false)
                                                if (!isMine) {
                                                    com.example.media.PttReplayPrefs.markClipHeard(
                                                        context,
                                                        viewModel.currentUserId,
                                                        msg.id
                                                    )
                                                }
                                                voicePlayer.togglePlay(
                                                    messageId = msg.id,
                                                    audioBase64 = msg.audioBase64,
                                                    scope = scope,
                                                    onError = { errMsg ->
                                                        scope.launch { snackbarHostState.showTopMessage(errMsg) }
                                                    }
                                                )
                                            }
                                        },
                                        onOpenPhoto = onOpenPhoto,
                                        onOpenViewOnceSnap = { onOpenViewOnceSnap(msg) },
                                        onOpenQuickVideo = { onOpenQuickVideo(msg) },
                                        onLongPressPhoto = {
                                            if (!msg.isSystemNotice() && !msg.isViewOnceSnap() && !msg.isQuickVideo() && msg.imageBase64.isNotBlank()) {
                                                onLongPressPhoto(msg)
                                            }
                                        },
                                        onTapSenderAvatar = if (!isVoxOfficial && msg.senderId.isNotBlank() && !msg.hideSenderName) {
                                            { onProfilePeek(msg.senderId) }
                                        } else null,
                                        isReactStripOpen = !DirectThread.isGiftReceivedThreadId(msg.threadId) && reactStripMessageId == msg.id,
                                        onSingleTapMessage = {
                                            if (!msg.isSystemNotice() && !DirectThread.isGiftReceivedThreadId(msg.threadId)) {
                                                onToggleReactStrip(msg.id)
                                            }
                                        },
                                        onDismissReactStrip = onDismissReactStrip,
                                        onLongPressMessage = {
                                            if (!msg.isSystemNotice() && !DirectThread.isGiftReceivedThreadId(msg.threadId)) {
                                                onOpenMessageOptions(msg)
                                            }
                                        },
                                        onToggleReaction = { emoji ->
                                            viewModel.toggleMessageReaction(msg, emoji)
                                        },
                                        onQuickReply = if (!isVoxOfficial && !amIKicked && !isBlockedThread && !isGroupLockedOut && !amIMutedInGroup) {
                                            { onQuickReply(msg) }
                                        } else null,
                                        onLongPressReaction = onLongPressReaction,
                                        onTapVideoBroadcastNotice = onTapVideoBroadcastNotice,
                                        onMissedCallCallBack = if (!isGroup && !isVoxOfficial && !amIKicked && !isBlockedThread) {
                                            onRequestMicCallToggle
                                        } else null,
                                        onMissedCallVoiceToText = if (!isGroup && !isVoxOfficial && !amIKicked && !isBlockedThread) {
                                            onLaunchOneTapVoiceToText
                                        } else null,
                                        onPingReplyGoAhead = if (!isVoxOfficial && !amIKicked && !isBlockedThread && !isGroupLockedOut && !amIMutedInGroup) {
                                            {
                                                viewModel.sendPingQuickReply(
                                                    context = context,
                                                    senderName = myEffectiveName,
                                                    senderTier = myStaffTier,
                                                    isGoAhead = true
                                                )
                                            }
                                        } else null,
                                        onPingReplyBusy = if (!isVoxOfficial && !amIKicked && !isBlockedThread && !isGroupLockedOut && !amIMutedInGroup) {
                                            {
                                                viewModel.sendPingQuickReply(
                                                    context = context,
                                                    senderName = myEffectiveName,
                                                    senderTier = myStaffTier,
                                                    isGoAhead = false
                                                )
                                            }
                                        } else null
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val dockedThread = thread
        if (dockedThread != null &&
            isMyPttEnabled &&
            canMyAccountUsePtt &&
            !isVolumeDownPttEnabled &&
            isFloatingPttEnabled &&
            floatingDockedThreadId == dockedThread.id &&
            !isGroupLockedOut &&
            !amIKicked &&
            !isBlockedThread
        ) {
            DockedCirclePttButton(
                peerName = otherName,
                isTransmitting = isThisThreadTransmitting,
                isVttOnlyMode = isVttOnlyPttMode,
                remoteSpeakerName = thisThreadRemoteSpeaker,
                blockedByGroupAdmin = blockedByGroupAdminTalking,
                pttTheme = activePttTheme,
                onSetTransmitting = { startTx ->
                    if (startTx) {
                        if (blockedByGroupAdminTalking) {
                            scope.launch {
                                snackbarHostState.showTopMessage("Group DM Admin has priority mic right now.")
                            }
                            return@DockedCirclePttButton
                        }
                        if (subPttDisabled || subMicDisabled) {
                            scope.launch {
                                snackbarHostState.showTopMessage(
                                    if (subPttDisabled) "Push-to-Talk has been disabled by your company owner."
                                    else "Your microphone has been disabled by your company owner."
                                )
                            }
                            return@DockedCirclePttButton
                        }
                        if (!myStaffTier.isAdmin() && userProfile.disableMic) {
                            scope.launch {
                                snackbarHostState.showTopMessage("Microphone access is disabled on your account.")
                            }
                            return@DockedCirclePttButton
                        }
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            onRequestMicPermissionForPtt()
                            return@DockedCirclePttButton
                        }
                        if (isInCall && !isVttOnlyPttMode) {
                            viewModel.setPttLiveMic(myEffectiveName, true)
                        } else {
                            LivePttSessionManager.setTransmitting(
                                context = context,
                                transmitting = true,
                                threadId = dockedThread.id,
                                peerName = otherName,
                                myUserId = viewModel.currentUserId,
                                myDisplayName = myEffectiveName,
                                forceVoiceToTextOnly = isVttOnlyPttMode
                            )
                        }
                    } else {
                        if (isInCall && !isVttOnlyPttMode) {
                            viewModel.setPttLiveMic(myEffectiveName, false)
                        } else {
                            LivePttSessionManager.setTransmitting(
                                context = context,
                                transmitting = false,
                                threadId = dockedThread.id,
                                peerName = otherName,
                                myUserId = viewModel.currentUserId,
                                myDisplayName = myEffectiveName,
                                forceVoiceToTextOnly = isVttOnlyPttMode,
                                keepListeningIfNotReady = isVttOnlyPttMode
                            )
                        }
                    }
                },
                onDoubleTapReopenFloating = {
                    LivePttSessionManager.reopenFloatingPttFromDock(context)
                    scope.launch {
                        snackbarHostState.showTopMessage("Floating PTT button reopened.")
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 6.dp)
            )
        }

        val isDockedPttOverlayShowing = dockedThread != null &&
            isMyPttEnabled &&
            canMyAccountUsePtt &&
            !isVolumeDownPttEnabled &&
            isFloatingPttEnabled &&
            floatingDockedThreadId == dockedThread.id &&
            !isGroupLockedOut &&
            !amIKicked &&
            !isBlockedThread

        if (canOpenQuickSnapCamera) {
            Surface(
                onClick = onOpenQuickSnapCamera,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 6.dp,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 14.dp,
                        bottom = if (isDockedPttOverlayShowing) 92.dp else 14.dp
                    )
                    .size(50.dp)
                    .testTag("dm_chat_log_camera_plus_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Open quick snap camera",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        val dmChatBoxVideoEntries = remember(dmVideoStreamEntries, dmViewedCameraUserIds, dmFloatingCameraUserIds) {
            dmViewedCameraUserIds.mapNotNull { uid ->
                dmVideoStreamEntries.firstOrNull {
                    it.userId == uid && it.userId !in dmFloatingCameraUserIds
                }
            }.take(MAX_VIEWED_CAMERAS)
        }
        val dmSelfPipEntry = remember(dmVideoStreamEntries) {
            dmVideoStreamEntries.firstOrNull { it.isSelf && it.activeVideoTrack != null }
        }
        if (dmChatBoxVideoEntries.isNotEmpty() && !isGroupLockedOut && !amIKicked && !isBlockedThread) {
            ChatBoxMultiCameraOverlay(
                entries = dmChatBoxVideoEntries,
                liveKitRoom = viewModel.liveKitRoom,
                liveAmplitude = 0.45f,
                selfPreviewEntry = dmSelfPipEntry,
                onDoubleTapPopOut = { entry ->
                    onPopOutFloatingVideo(entry.userId, entry.displayName)
                },
                onDoubleTapPopOutBlock = { blockEntries ->
                    onPopOutFloatingBlock(blockEntries)
                },
                onFlipCamera = { viewModel.flipCamera() },
                onCloseCamera = { entry -> onCloseDmVideoCamera(entry.userId) },
                onCloseAll = onCloseAllDmVideoWindows,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun BoxScope.DmChatTopActionsDropdownOverlay(
    visible: Boolean,
    maxMenuHeight: Dp,
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myEffectiveName: String,
    otherUid: String,
    otherName: String,
    isGroup: Boolean,
    isVoxOfficial: Boolean,
    isAppStaff: Boolean,
    isGroupAdminOrAppAdmin: Boolean,
    isGroupLockedOut: Boolean,
    isCompanyOwnerMonitor: Boolean,
    isFloatingPttEnabled: Boolean,
    isLockScreenPttEnabled: Boolean,
    isVolumeDownPttEnabled: Boolean,
    canDrawFloatingOverlay: Boolean,
    isMyPttVttOn: Boolean,
    isMyLiveAudioListenOn: Boolean,
    isMyGroupDndOn: Boolean,
    canUseListenOnlyLiveAudio: Boolean,
    hasOtherLiveListener: Boolean,
    canManageGroupDm: Boolean,
    canKickOtherPaidMember: Boolean,
    hasFriendCustomization: Boolean,
    dmPanelCategory: Int,
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit,
    onSelectDmPanelCategory: (Int) -> Unit,
    onRequestMicPermissionFor: (String) -> Unit,
    onOpenFriendCustomization: () -> Unit,
    onOpenAddPersonSheet: () -> Unit,
    onOpenDmBannerDialog: (Boolean) -> Unit,
    onOpenPriorityChirpDialog: () -> Unit,
    onOpenSendGroupAlertDialog: () -> Unit,
    onOpenChatPrivacyDialog: () -> Unit,
    onOpenGroupAdminSheet: () -> Unit,
    onOpenRequestStaffHelpDialog: () -> Unit,
    onOpenReportUserPickerDialog: () -> Unit,
    onOpenKickPaidMemberDialog: () -> Unit,
    onOpenBlockContactDialog: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isVolumeDownVoiceNoteEnabled by LivePttSessionManager.isVolumeDownVoiceNoteEnabled.collectAsStateWithLifecycle()
    val volumeDownVoiceNoteTargetThreadId by LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.collectAsStateWithLifecycle()
    val isVolVoiceNoteSelectedHere = thread != null && (
        volumeDownVoiceNoteTargetThreadId == thread.id ||
            (isVolumeDownVoiceNoteEnabled && volumeDownVoiceNoteTargetThreadId.isNullOrBlank())
    )
    val iBlockedOther = !isGroup && otherUid.isNotBlank() &&
        (userProfile.blockedUserIds.contains(otherUid) || thread?.isBlockedBy(viewModel.currentUserId) == true)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.matchParentSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("dm_top_actions_dropdown_scrim")
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
    ) {
        val activeThread = thread
        if (activeThread != null) {
            val needsOverlayForFloating = isFloatingPttEnabled &&
                !canDrawFloatingOverlay &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
            val needsOverlayForLock = isLockScreenPttEnabled &&
                !canDrawFloatingOverlay &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
            val openOverlaySettings: () -> Unit = {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            }
            val alwaysPttThreadIds by LivePttSessionManager.alwaysPttThreadIds.collectAsStateWithLifecycle()
            val autoPlayEnabledThreadIds by com.example.media.VoiceNoteAutoPlayManager.enabledThreadIds.collectAsStateWithLifecycle()
            val isMasterAutoPlayVoiceNotesEnabled by com.example.media.VoiceNoteAutoPlayManager.isMasterEnabled.collectAsStateWithLifecycle()
            val isAutoPlayVoiceNotesHere = activeThread.id in autoPlayEnabledThreadIds
            val isAlwaysPttHere = activeThread.id in alwaysPttThreadIds
            val alwaysPttMaxLimit = userProfile.maxAlwaysPttDms(myStaffTier)
            val proTierLabel = userProfile.effectiveProTier(myStaffTier).label
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxWidth()
            ) {
                DirectChatExpandableMenuCard(
                    selectedTab = dmPanelCategory,
                    onSelectTab = onSelectDmPanelCategory,
                    isGroup = isGroup,
                    otherName = otherName,
                    isSubAccount = userProfile.companySubAccount,
                    isGroupLockedOut = isGroupLockedOut,
                    canUseListenOnlyLiveAudio = canUseListenOnlyLiveAudio,
                    isAlwaysPttEnabled = isAlwaysPttHere,
                    alwaysPttCount = alwaysPttThreadIds.size,
                    alwaysPttMaxLimit = alwaysPttMaxLimit,
                    isFloatingPttEnabled = isFloatingPttEnabled,
                    isLockScreenPttEnabled = isLockScreenPttEnabled,
                    isVolumeDownPttEnabled = isVolumeDownPttEnabled,
                    isVolumeDownVoiceNoteEnabled = isVolVoiceNoteSelectedHere,
                    isAutoPlayVoiceNotesEnabled = isAutoPlayVoiceNotesHere,
                    isMasterAutoPlayVoiceNotesEnabled = isMasterAutoPlayVoiceNotesEnabled,
                    isMyPttVttOn = isMyPttVttOn,
                    isMyLiveAudioListenOn = isMyLiveAudioListenOn,
                    isMyGroupDndOn = isMyGroupDndOn,
                    needsOverlayPermissionForFloating = needsOverlayForFloating,
                    needsOverlayPermissionForLockScreen = needsOverlayForLock,
                    hasActiveBanner = activeThread.hasActiveBanner(),
                    disappearingOn = activeThread.isDisappearingEnabled(),
                    canSendGroupUrgentAlert = isGroup && (isGroupAdminOrAppAdmin || isAppStaff),
                    canManageGroupDm = canManageGroupDm,
                    groupManageLabel = when {
                        isAppStaff -> "Staff Controls"
                        isGroupAdminOrAppAdmin -> "Group Admin"
                        else -> "Group Support"
                    },
                    isAppStaff = isAppStaff,
                    isSupportOnly = myStaffTier == StaffTier.SUPPORT,
                    isGroupAdminOrAppAdmin = isGroupAdminOrAppAdmin,
                    staffHelpRequested = activeThread.staffHelpRequested,
                    canKickOtherPaidMember = canKickOtherPaidMember,
                    canBlockContact = !isGroup && otherUid.isNotBlank() && !iBlockedOther,
                    hasFriendCustomization = hasFriendCustomization,
                    onOpenFriendCustomization = if (!isGroup && !isVoxOfficial && !isCompanyOwnerMonitor && otherUid.isNotBlank()) {
                        {
                            onDismiss()
                            onOpenFriendCustomization()
                        }
                    } else null,
                    onRequestAdminInDm = if (myStaffTier == StaffTier.SUPPORT && !isVoxOfficial) {
                        {
                            onDismiss()
                            onOpenRequestStaffHelpDialog()
                        }
                    } else null,
                    onToggleAlwaysPtt = { next ->
                        val toggleResult = LivePttSessionManager.setThreadAlwaysPtt(
                            context = context,
                            threadId = activeThread.id,
                            enabled = next,
                            userId = viewModel.currentUserId,
                            maxAllowed = alwaysPttMaxLimit,
                            tierLabel = proTierLabel
                        )
                        scope.launch {
                            snackbarHostState.showTopMessage(
                                if (toggleResult.success) {
                                    if (toggleResult.enabled) {
                                        "Always PTT ON (${toggleResult.activeCount}/${toggleResult.maxAllowed}) — auto-connects when anyone here hits PTT Live."
                                    } else {
                                        "Always PTT OFF for $otherName."
                                    }
                                } else {
                                    toggleResult.errorMessage ?: "Always PTT limit reached."
                                }
                            )
                        }
                    },
                    onToggleFloatingPtt = { next ->
                        LivePttSessionManager.setFloatingPttEnabled(context, next)
                        scope.launch {
                            snackbarHostState.showTopMessage(
                                if (next) "Floating PTT enabled — bottom Hold-to-Talk bar hidden."
                                else "Floating PTT disabled — bottom Hold-to-Talk button restored."
                            )
                        }
                    },
                    onRequestOverlayPermission = openOverlaySettings,
                    onToggleLockScreenPtt = { next ->
                        LivePttSessionManager.setLockScreenPttEnabled(context, next)
                        if (next) {
                            val micGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!micGranted) {
                                onRequestMicPermissionFor("LOCK_SCREEN_PTT")
                            } else {
                                LivePttSessionManager.armLockScreenPttStandby(
                                    context = context,
                                    threadId = activeThread.id,
                                    peerName = otherName,
                                    myUserId = viewModel.currentUserId,
                                    myDisplayName = myEffectiveName,
                                    hasOtherLiveListener = hasOtherLiveListener,
                                    senderSelfVttOn = isMyPttVttOn
                                )
                            }
                        }
                        scope.launch {
                            snackbarHostState.showTopMessage(
                                if (next) {
                                    if (!hasOtherLiveListener) {
                                        "Lock-Screen PTT ON — Voice-to-Text active while $otherName has PTT off."
                                    } else {
                                        "Lock-Screen PTT enabled — controls will appear on your lock screen."
                                    }
                                } else {
                                    "Lock-Screen PTT turned off."
                                }
                            )
                        }
                    },
                    onOpenLockScreenPtt = {
                        if (!isLockScreenPttEnabled) {
                            LivePttSessionManager.setLockScreenPttEnabled(context, true)
                        }
                        LivePttSessionManager.armLockScreenPttStandby(
                            context = context,
                            threadId = activeThread.id,
                            peerName = otherName,
                            myUserId = viewModel.currentUserId,
                            myDisplayName = myEffectiveName,
                            hasOtherLiveListener = hasOtherLiveListener,
                            senderSelfVttOn = isMyPttVttOn
                        )
                        onDismiss()
                        val lockIntent = Intent(
                            context,
                            com.example.media.LockScreenPttActivity::class.java
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                            putExtra(com.example.media.LockScreenPttActivity.EXTRA_MANUAL_LAUNCH, true)
                        }
                        runCatching { context.startActivity(lockIntent) }
                    },
                    onToggleVolumeDownPtt = { next ->
                        LivePttSessionManager.setVolumeDownPttEnabled(context, next)
                        if (next && isMyPttVttOn && !LivePttSessionManager.isAnyPttOrVoiceCallLive()) {
                            LivePttSessionManager.selectVolumeDownVttTarget(
                                context = context,
                                threadId = activeThread.id,
                                peerName = otherName,
                                myUserId = viewModel.currentUserId,
                                myDisplayName = myEffectiveName,
                                syncThreadVtt = false
                            )
                        }
                        scope.launch {
                            snackbarHostState.showTopMessage(
                                if (next) "Volume Down key PTT enabled — hold Volume Down to talk."
                                else "Volume Down key PTT turned off."
                            )
                        }
                    },
                    onToggleVolumeDownVoiceNote = { next: Boolean ->
                        if (next) {
                            if (LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()) {
                                scope.launch {
                                    snackbarHostState.showTopMessage(
                                        "End your active live PTT or call first to enable Vol- Voice Notes."
                                    )
                                }
                            } else {
                                LivePttSessionManager.selectVolumeDownVoiceNoteTarget(
                                    context = context,
                                    threadId = activeThread.id,
                                    peerName = otherName,
                                    myUserId = viewModel.currentUserId,
                                    myDisplayName = myEffectiveName
                                )
                                val micGranted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!micGranted) {
                                    onRequestMicPermissionFor("VOL_DOWN_VOICE_NOTE")
                                }
                                scope.launch {
                                    snackbarHostState.showTopMessage(
                                        "Vol- Voice Notes ON for $otherName — hold Vol- to send voice notes."
                                    )
                                }
                            }
                        } else {
                            LivePttSessionManager.setVolumeDownVoiceNoteEnabled(context, false)
                            scope.launch {
                                snackbarHostState.showTopMessage(
                                    "Vol- Voice Notes turned off."
                                )
                            }
                        }
                    },
                    onToggleAutoPlayVoiceNotes = { next: Boolean ->
                        val toggleResult = com.example.media.VoiceNoteAutoPlayManager.setThreadAutoPlayEnabled(
                            context = context,
                            userId = viewModel.currentUserId,
                            threadId = activeThread.id,
                            enabled = next
                        )
                        scope.launch {
                            snackbarHostState.showTopMessage(
                                when {
                                    toggleResult.masterWasAutoEnabled ->
                                        "Master Auto-Play turned on — new voice notes in $otherName will play automatically."
                                    toggleResult.threadEnabled ->
                                        "Auto-Play Voice Notes ON for $otherName."
                                    else ->
                                        "Auto-Play Voice Notes OFF for $otherName."
                                }
                            )
                        }
                    },
                    onTogglePttVtt = { next: Boolean ->
                        if (next) {
                            LivePttSessionManager.setVolumeDownVoiceNoteEnabled(context, false)
                            val micGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!micGranted) {
                                onRequestMicPermissionFor("PTT_VTT")
                            }
                        }
                        viewModel.setPttVoiceToText(
                            enabled = next,
                            peerName = otherName,
                            myDisplayName = myEffectiveName
                        )
                    },
                    onToggleLiveAudio = { next ->
                        viewModel.setPttListenOnly(
                            enabled = next,
                            isStaffOrAdmin = isAppStaff || myStaffTier.isStaff()
                        )
                    },
                    onToggleGroupDnd = { next ->
                        viewModel.setGroupPttDnd(next)
                    },
                    onAddToGroup = {
                        onDismiss()
                        onOpenAddPersonSheet()
                    },
                    onOpenScrollingBanner = {
                        onDismiss()
                        onOpenDmBannerDialog(false)
                    },
                    onOpenPriorityChirp = {
                        onDismiss()
                        onOpenPriorityChirpDialog()
                    },
                    onOpenGroupUrgentAlert = {
                        onDismiss()
                        onOpenSendGroupAlertDialog()
                    },
                    onOpenPrivacy = {
                        onDismiss()
                        onOpenChatPrivacyDialog()
                    },
                    onOpenGroupManageSheet = {
                        onDismiss()
                        onOpenGroupAdminSheet()
                    },
                    onToggleGroupStaffHelp = {
                        onDismiss()
                        if (activeThread.staffHelpRequested) {
                            viewModel.endBusinessStaffHelp(userProfile.effectiveDisplayName(), staffTier = myStaffTier)
                        } else {
                            onOpenRequestStaffHelpDialog()
                        }
                    },
                    onReportGroupUser = {
                        onDismiss()
                        onOpenReportUserPickerDialog()
                    },
                    onKickPaidMember = {
                        onDismiss()
                        onOpenKickPaidMemberDialog()
                    },
                    onBlockContact = {
                        onDismiss()
                        onOpenBlockContactDialog()
                    },
                    maxMenuHeight = maxMenuHeight,
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
        }
    }
}

@Composable
private fun DmChatTopBannersAndPanel(
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    messages: List<DirectMessage>,
    visibleMessages: List<DirectMessage>,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myEffectiveName: String,
    otherUid: String,
    otherName: String,
    isGroup: Boolean,
    isVoxOfficial: Boolean,
    isAppStaff: Boolean,
    isGroupAdminOrAppAdmin: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    isGroupLockedOut: Boolean,
    isGroupDisabledByStaff: Boolean,
    isCompanyOwnerMonitor: Boolean,
    isInvisibleOwnerMode: Boolean,
    isKeyboardOpen: Boolean,
    isInCall: Boolean,
    isListenOnlyVoiceCall: Boolean,
    isMutualPttActive: Boolean,
    isOutgoingRinging: Boolean,
    isFloatingPttEnabled: Boolean,
    isLockScreenPttEnabled: Boolean,
    isVolumeDownPttEnabled: Boolean,
    canDrawFloatingOverlay: Boolean,
    isMyPttVttOn: Boolean,
    isMyLiveAudioListenOn: Boolean,
    isMyGroupDndOn: Boolean,
    isMyThreadDndOn: Boolean,
    isPeerOnDnd: Boolean,
    canUseListenOnlyLiveAudio: Boolean,
    hasOtherLiveListener: Boolean,
    canManageGroupDm: Boolean,
    canKickOtherPaidMember: Boolean,
    hasFriendCustomization: Boolean,
    subPttDisabled: Boolean,
    subMsgDisabled: Boolean,
    subMicDisabled: Boolean,
    subVideoDisabled: Boolean,
    pinnedMessageIds: List<String>,
    closedBannerKey: String?,
    showQuickVolumeControl: Boolean,
    showTopActionsPanel: Boolean,
    dmPanelCategory: Int,
    listState: LazyListState,
    snackbarHostState: SnackbarHostState,
    onOpenPinnedMessagesDialog: () -> Unit,
    onDismissQuickVolumeControl: () -> Unit,
    onSetShowTopActionsPanel: (Boolean) -> Unit,
    onSelectDmPanelCategory: (Int) -> Unit,
    onRequestMicPermissionFor: (String) -> Unit,
    onOpenFriendCustomization: () -> Unit,
    onOpenAddPersonSheet: () -> Unit,
    onOpenDmBannerDialog: (Boolean) -> Unit,
    onOpenPriorityChirpDialog: () -> Unit,
    onOpenSendGroupAlertDialog: () -> Unit,
    onOpenChatPrivacyDialog: () -> Unit,
    onOpenGroupAdminSheet: () -> Unit,
    onOpenRequestStaffHelpDialog: () -> Unit,
    onOpenReportUserPickerDialog: () -> Unit,
    onOpenKickPaidMemberDialog: () -> Unit,
    onOpenBlockContactDialog: () -> Unit,
    onOpenDmBannerAuthorMenu: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isVolumeDownVoiceNoteEnabled by LivePttSessionManager.isVolumeDownVoiceNoteEnabled.collectAsStateWithLifecycle()
    val volumeDownVoiceNoteTargetThreadId by LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.collectAsStateWithLifecycle()
    val isVolVoiceNoteSelectedHere = thread != null && (
        volumeDownVoiceNoteTargetThreadId == thread.id ||
            (isVolumeDownVoiceNoteEnabled && volumeDownVoiceNoteTargetThreadId.isNullOrBlank())
    )
    val iBlockedOther = !isGroup && otherUid.isNotBlank() &&
        (userProfile.blockedUserIds.contains(otherUid) || thread?.isBlockedBy(viewModel.currentUserId) == true)

    AnimatedVisibility(
        visible = isVolumeDownPttEnabled && showQuickVolumeControl,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        DmQuickVolumeControlCard(
            preferCallStream = isInCall || isListenOnlyVoiceCall || isMutualPttActive,
            onDismiss = onDismissQuickVolumeControl
        )
    }

    com.example.ui.components.GlobalChatNoticeBanner(isRoomContext = false)

    val showOutgoingCallBanner = !isVoxOfficial && (
        isOutgoingRinging ||
            (thread?.isOutgoingVoiceCallRingingFor(viewModel.currentUserId) == true)
        )
    AnimatedVisibility(
        visible = showOutgoingCallBanner,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val ringPulse = rememberInfiniteTransition(label = "outgoing_ring_pulse")
        val pulseAlpha by ringPulse.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "outgoing_ring_alpha"
        )
        Surface(
            color = VoxTheme.colors.activePillStart,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.2.dp, SafetyEmerald.copy(alpha = pulseAlpha)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("dm_outgoing_call_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SafetyEmerald.copy(alpha = 0.22f + 0.18f * pulseAlpha),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Ringing outgoing call",
                                tint = SafetyEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Calling $otherName…",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Ringing on their device · Waiting for answer",
                            style = MaterialTheme.typography.labelSmall,
                            color = SafetyEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                AudioOutputSwitcherButton(
                    testTag = "dm_ringing_audio_output_button",
                    isAudioSessionActive = true,
                    onDarkSurface = true,
                    circleSize = 38.dp,
                    touchWidth = 44.dp,
                    iconSize = 19.dp,
                    onRouteSwitched = { route ->
                        scope.launch {
                            snackbarHostState.showTopMessage("Audio output: ${route.label}")
                        }
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = { viewModel.cancelOutgoingVoiceCall(timedOut = false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LiveCoral,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dm_cancel_outgoing_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "Cancel call",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = !isKeyboardOpen,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isGroup && thread != null && isGroupDisabledByStaff) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("group_dm_disabled_top_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Group DM Disabled",
                        tint = LiveCoral,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GROUP DM DISABLED FOR VIOLATIONS",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = LiveCoral
                        )
                        Text(
                            text = thread.groupDisabledReason.ifBlank {
                                "Disabled by ${thread.groupDisabledByName.ifBlank { "VOX Staff" }}. Messaging and PTT are locked."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isAppStaff) {
                        TextButton(
                            onClick = {
                                viewModel.staffSetGroupDisabled(false, "", userProfile.effectiveDisplayName())
                            },
                            modifier = Modifier.testTag("staff_banner_reenable_group_button")
                        ) {
                            Text("Re-enable", color = SafetyEmerald, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (thread != null && thread.hasStaffAccessOpen() && (isGroup || isAppStaff || thread.staffHelpRequested)) {
                val isStaffHere = isAppStaff
                val isInvisibleStaff = isStaffHere && isInvisibleOwnerMode
                val isYouthSafetyPrivateDm = !isGroup && thread.reportStaffAccessOpen
                val isAdminEscalated = thread.isAdminEscalationRequested()
                val bannerBg = when {
                    isInvisibleStaff -> VoxTheme.colors.activePillStart
                    isYouthSafetyPrivateDm || isAdminEscalated -> LiveCoral.copy(alpha = 0.14f)
                    else -> SafetyEmerald.copy(alpha = 0.16f)
                }
                val bannerFg = if (isInvisibleStaff) Color.White else MaterialTheme.colorScheme.onSurface
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bannerBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("business_staff_help_active_banner"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isAdminEscalated) Icons.Rounded.AdminPanelSettings else Icons.Rounded.SupportAgent,
                            contentDescription = "VOX Staff Access Active",
                            tint = when {
                                isInvisibleStaff -> ModAmber
                                isYouthSafetyPrivateDm || isAdminEscalated -> LiveCoral
                                else -> SafetyEmerald
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isInvisibleStaff && isYouthSafetyPrivateDm -> "INVISIBLE YOUTH SAFETY MONITOR (Staff)"
                                    isInvisibleStaff -> "INVISIBLE STAFF MODE (Admin / Support)"
                                    isAdminEscalated -> "ADMIN REQUESTED IN THIS DM"
                                    isStaffHere && isYouthSafetyPrivateDm -> "YOUTH SAFETY MONITOR ACTIVE (Visible)"
                                    isStaffHere -> "VOX STAFF MODERATION ACTIVE (Visible)"
                                    thread.staffHelpRequested && thread.reportStaffAccessOpen -> "VOX Staff Help & Report Review Active"
                                    thread.reportStaffAccessOpen -> "Reported Group DM · Staff Review Open"
                                    else -> "VOX Staff & Admin Help Requested"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = when {
                                    isInvisibleStaff -> ModAmber
                                    isYouthSafetyPrivateDm || isAdminEscalated -> LiveCoral
                                    else -> SafetyEmerald
                                }
                            )
                            Text(
                                text = when {
                                    isInvisibleStaff && isYouthSafetyPrivateDm ->
                                        thread.lastReportSummary.ifBlank { "Participants cannot see you. Monitoring 18+ / under-18 private DM invisibly." }
                                    isInvisibleStaff -> "Members cannot see you. You can monitor or open Staff Controls."
                                    thread.staffHelpReason.isNotBlank() -> thread.staffHelpReason
                                    thread.lastReportSummary.isNotBlank() -> thread.lastReportSummary
                                    else -> "Support Staff or App Admin can join this DM to help."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = bannerFg,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isStaffHere || thread.isGroupAdmin(viewModel.currentUserId) || thread.companyOwnerId == viewModel.currentUserId || (!isGroup && thread.participantIds.contains(viewModel.currentUserId))) {
                            if (isStaffHere) {
                                Button(
                                    onClick = {
                                        viewModel.endBusinessStaffHelp(userProfile.effectiveDisplayName())
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyEmerald,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("staff_end_business_help_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Mark Resolved",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Resolved",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else {
                                TextButton(
                                    onClick = {
                                        viewModel.endBusinessStaffHelp(userProfile.effectiveDisplayName())
                                    },
                                    modifier = Modifier.testTag("owner_banner_end_staff_help_button")
                                ) {
                                    Text(
                                        text = "End Help",
                                        color = LiveCoral,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    if (isStaffHere) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.switchStaffVisibility(
                                        invisible = !isInvisibleOwnerMode,
                                        staffName = userProfile.effectiveDisplayName()
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("staff_dm_invisible_toggle")
                            ) {
                                Text(
                                    text = if (isInvisibleOwnerMode) "Switch to Visible" else "Go Invisible",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isInvisibleOwnerMode) ModAmber else SafetyEmerald
                                )
                            }
                            if (myStaffTier == StaffTier.SUPPORT) {
                                OutlinedButton(
                                    onClick = onOpenRequestStaffHelpDialog,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("staff_banner_request_admin_button")
                                ) {
                                    Text(
                                        text = "Request Admin",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = LiveCoral
                                    )
                                }
                            }
                            if (isGroup) {
                                Button(
                                    onClick = onOpenGroupAdminSheet,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LiveCoral,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("staff_banner_controls_button")
                                ) {
                                    Text(
                                        text = "Staff Controls",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val isIncomingPttMutedToVttLocal by LivePttSessionManager.isIncomingPttMutedToVtt.collectAsStateWithLifecycle()
            val isLockScreenDndOnLocal by LivePttSessionManager.isLockScreenDndEnabled.collectAsStateWithLifecycle()
            if (isIncomingPttMutedToVttLocal && !isLockScreenDndOnLocal) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("dm_incoming_ptt_muted_vtt_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Incoming PTT muted to Voice-to-Text",
                        tint = LiveCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Incoming PTT Muted · Transmitting PTT audio arrives as Voice-to-Text",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LiveCoral,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = {
                            LivePttSessionManager.setIncomingPttMutedToVtt(context, false)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("dm_incoming_ptt_unmute_button")
                    ) {
                        Text(
                            text = "Unmute",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LiveCoral
                        )
                    }
                }
            } else if (isMyThreadDndOn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("dm_group_dnd_active_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoNotDisturbOn,
                        contentDescription = "Do Not Disturb active",
                        tint = LiveCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Do Not Disturb ON · Incoming PTT arrives as Voice-to-Text",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LiveCoral,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(
                        onClick = {
                            LivePttSessionManager.setLockScreenDndEnabled(
                                context = context,
                                enabled = false,
                                targetThreadId = thread?.id
                            )
                            if (thread?.isPttDndEnabledFor(viewModel.currentUserId) == true) {
                                viewModel.setGroupPttDnd(false)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("dm_group_dnd_turn_off_button")
                    ) {
                        Text(
                            text = "Turn Off",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LiveCoral
                        )
                    }
                }
            } else if (isMyPttVttOn) {
                DmThemedModeBanner(
                    icon = Icons.Rounded.Subtitles,
                    iconContentDescription = "PTT Voice-to-Text active",
                    title = "PTT Voice-to-Text · On",
                    subtitle = if (isVolumeDownPttEnabled) {
                        "Hold Vol- to send voice as text (no live audio)"
                    } else {
                        "Hold PTT below to send voice as text (no live audio)"
                    },
                    actionLabel = "Turn Off",
                    onAction = { viewModel.setPttVoiceToText(false) },
                    bannerTestTag = "dm_ptt_vtt_active_banner",
                    actionTestTag = "dm_ptt_vtt_turn_off_button"
                )
            }
            if (isVolVoiceNoteSelectedHere && !isVoxOfficial && !amIKicked && !isBlockedThread) {
                DmThemedModeBanner(
                    icon = Icons.Rounded.Mic,
                    iconContentDescription = "Vol- Voice Notes active",
                    title = "Vol- Voice Notes - On",
                    subtitle = "Hold Vol- to send voice notes",
                    actionLabel = "Turn Off",
                    onAction = { LivePttSessionManager.setVolumeDownVoiceNoteEnabled(context, false) },
                    bannerTestTag = "dm_vol_voice_notes_active_banner",
                    actionTestTag = "dm_vol_voice_notes_turn_off_button"
                )
            }
            if (isPeerOnDnd) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ModAmber.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("dm_peer_dnd_notice_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoNotDisturbOn,
                        contentDescription = "Peer has Do Not Disturb on",
                        tint = ModAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$otherName has Do Not Disturb ON · Messages will send silently; calls are paused until DND is off.",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ModAmber,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (subPttDisabled || subMsgDisabled || subMicDisabled || subVideoDisabled) {
                val disabledList = buildList {
                    if (subPttDisabled) add("PTT")
                    if (subMsgDisabled) add("Messaging")
                    if (subMicDisabled) add("Mic")
                    if (subVideoDisabled) add("Video")
                }.joinToString(", ")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("dm_sub_capabilities_restricted_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Sub-account permissions restricted",
                        tint = LiveCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Company Owner disabled on your account: $disabledList",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LiveCoral
                    )
                }
            }
            val currentBannerKey = thread?.let { "${it.bannerAuthorId}_${it.bannerExpiresAtMillis}" }
            val isBannerVisible = thread?.hasActiveBanner() == true && closedBannerKey != currentBannerKey
            if (isBannerVisible && thread != null) {
                val isBannerCreator = thread.bannerAuthorId == viewModel.currentUserId
                com.example.ui.components.DmScrollingBannerBar(
                    thread = thread,
                    isBannerAuthor = isBannerCreator,
                    onTapEdit = {
                        if (!amIKicked && !isBlockedThread && !isGroupLockedOut) {
                            onOpenDmBannerDialog(false)
                        }
                    },
                    onLongPressAuthor = {
                        if (isBannerCreator && !amIKicked && !isBlockedThread && !isGroupLockedOut) {
                            onOpenDmBannerAuthorMenu()
                        }
                    }
                )
            } else if (isGroup && thread != null && !amIKicked && !isBlockedThread && !isGroupLockedOut && !userProfile.companySubAccount) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                        .clickable { onOpenDmBannerDialog(false) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("group_dm_buy_banner_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = "Broadcast urgent banner for Group DM",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Broadcast a 24h Urgent Banner to this Group DM",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = if (myStaffTier.isStaff()) "FREE" else "1 pt",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (thread?.isDisappearingEnabled() == true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ModAmber.copy(alpha = 0.14f))
                        .clickable { onOpenChatPrivacyDialog() }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("dm_disappearing_active_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Disappearing messages active",
                        tint = ModAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Disappearing messages ON (${thread.disappearingLabel()}) · New messages auto-vanish",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            val topPinnedId = pinnedMessageIds.firstOrNull().orEmpty()
            val hasMultiplePins = pinnedMessageIds.size > 1
            val topPinnedLiveMsg = remember(messages, topPinnedId) {
                if (topPinnedId.isBlank()) null else messages.firstOrNull { it.id == topPinnedId }
            }
            val isSinglePinnedHiddenForMe = !hasMultiplePins &&
                topPinnedLiveMsg != null &&
                topPinnedLiveMsg.isHiddenFor(viewModel.currentUserId)
            if (thread != null && pinnedMessageIds.isNotEmpty() && !isSinglePinnedHiddenForMe) {
                val (fallbackSender, fallbackText) = thread.pinnedPreviewFor(topPinnedId)
                val pinnedSenderLabel = when {
                    topPinnedLiveMsg == null -> fallbackSender
                    topPinnedLiveMsg.hideSenderName -> "Hidden Member"
                    else -> com.example.ui.components.resolveLiveDisplayName(
                        topPinnedLiveMsg.senderId,
                        topPinnedLiveMsg.senderName
                    ).ifBlank { fallbackSender }
                }
                val pinnedPreviewText = when {
                    topPinnedLiveMsg == null -> fallbackText
                    topPinnedLiveMsg.text.isNotBlank() -> topPinnedLiveMsg.text.trim()
                    topPinnedLiveMsg.hasVoiceNote() -> "Voice note (${topPinnedLiveMsg.audioDurationSec}s)"
                    topPinnedLiveMsg.imageBase64.isNotBlank() -> "Photo message"
                    else -> fallbackText
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        .clickable {
                            if (hasMultiplePins) {
                                onOpenPinnedMessagesDialog()
                            } else {
                                val idx = visibleMessages.indexOfFirst { it.id == topPinnedId }
                                scope.launch {
                                    if (idx >= 0) {
                                        listState.animateScrollToItem(idx)
                                    } else {
                                        val pinner = thread.pinnedByName.ifBlank { "a participant" }
                                        snackbarHostState.showTopMessage("Pinned by $pinner")
                                    }
                                }
                            }
                        }
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                        .testTag("dm_pinned_message_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned message",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasMultiplePins) {
                                "Pinned (${pinnedMessageIds.size}/${DirectThread.MAX_PINNED_MESSAGES}) · $pinnedSenderLabel"
                            } else {
                                "Pinned · $pinnedSenderLabel"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = pinnedPreviewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasMultiplePins) {
                        Surface(
                            onClick = onOpenPinnedMessagesDialog,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dm_view_all_pinned_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "📌",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "${pinnedMessageIds.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else if (!amIKicked && !isBlockedThread) {
                        IconButton(
                            onClick = {
                                viewModel.unpinMessage(
                                    messageId = topPinnedId,
                                    actorName = myEffectiveName
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dm_unpin_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Unpin message",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            if (isCompanyOwnerMonitor) {
                val bannerBg = if (isInvisibleOwnerMode) VoxTheme.colors.activePillStart else MaterialTheme.colorScheme.primaryContainer
                val bannerFg = if (isInvisibleOwnerMode) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bannerBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag(if (isInvisibleOwnerMode) "owner_monitor_invisible_banner" else "owner_monitor_visible_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isInvisibleOwnerMode) "INVISIBLE OWNER MODE" else "VISIBLE OWNER MODE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isInvisibleOwnerMode) ModAmber else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isInvisibleOwnerMode) {
                                "Sub-accounts cannot see you. Read-only monitoring."
                            } else {
                                "You are visible as Company Owner and can reply in this DM."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerFg.copy(alpha = 0.9f)
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.setInvisibleOwnerMode(!isInvisibleOwnerMode) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag(
                            if (isInvisibleOwnerMode) "toggle_owner_visible_button" else "toggle_owner_invisible_button"
                        )
                    ) {
                        Text(
                            text = if (isInvisibleOwnerMode) "Switch to Visible" else "Go Invisible",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isInvisibleOwnerMode) ModAmber else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DmThemedModeBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconContentDescription: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    bannerTestTag: String,
    actionTestTag: String
) {
    val vox = VoxTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(vox.proBadge.container)
            .testTag(bannerTestTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(vox.primaryButtonBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = iconContentDescription,
                    tint = vox.primaryButtonContent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = vox.proBadge.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = vox.proBadge.content.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(
                    alpha = if (vox.isDark) 0.42f else 0.88f
                ),
                border = BorderStroke(1.dp, vox.proBadge.border.copy(alpha = 0.72f)),
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag(actionTestTag)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = vox.proBadge.content
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = vox.proBadge.border.copy(alpha = 0.35f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DmChatBottomBar(
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myDisplayedStaffTier: StaffTier,
    myEffectiveName: String,
    otherUid: String,
    otherName: String,
    isVoxOfficial: Boolean,
    isGroup: Boolean,
    isGroupAdmin: Boolean,
    isGroupAdminOrAppAdmin: Boolean,
    isGroupLockedOut: Boolean,
    isGroupDisabledByStaff: Boolean,
    isAppStaff: Boolean,
    isCompanyOwnerMonitor: Boolean,
    isStaffModMonitor: Boolean,
    isInvisibleOwnerMode: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    iBlockedOther: Boolean,
    amIBannedInGroup: Boolean,
    amIBouncedInGroup: Boolean,
    amIMutedInGroup: Boolean,
    isMessagingDisabledByStaff: Boolean,
    subMsgDisabled: Boolean,
    subPttDisabled: Boolean,
    subMicDisabled: Boolean,
    typingIndicatorLabel: String?,
    liveActivity: DmLiveActivity? = null,
    suppressTypingBroadcast: Boolean,
    isKeyboardOpen: Boolean,
    requiresGroupPttSelection: Boolean,
    canUseGroupPtt: Boolean,
    canMyAccountUsePtt: Boolean,
    canUseListenOnlyLiveAudio: Boolean,
    isMyPttEnabled: Boolean,
    isOtherPttEnabled: Boolean,
    isMutualPttActive: Boolean,
    isMyPttVttOn: Boolean,
    isMyLiveAudioListenOn: Boolean,
    isVttOnlyPttMode: Boolean,
    isAnyThreadVttActive: Boolean,
    forceVttBecausePeerMuted: Boolean,
    hasOtherLiveListener: Boolean,
    blockedByGroupAdminTalking: Boolean,
    isThisThreadLivePttConnected: Boolean,
    isThisThreadLivePttConnecting: Boolean,
    isThisThreadTransmitting: Boolean,
    isVoiceToTextOnlyTransmitting: Boolean,
    isThisThreadVttFinalizing: Boolean,
    thisThreadRemoteSpeaker: String?,
    isFloatingPttEnabled: Boolean,
    isVolumeDownPttEnabled: Boolean,
    isInCall: Boolean,
    isMicActive: Boolean,
    pttElapsedSec: Int,
    pttMaxSec: Int,
    myMaxPttSeconds: Int,
    myMaxVoiceNoteSeconds: Int?,
    myVoiceNoteBadgeLabel: String,
    livePttTranscript: String,
    isSpeechRecognizerReady: Boolean,
    speechRmsLevel: Float,
    nowMillis: Long,
    canSend: Boolean,
    isSending: Boolean,
    isEncodingSnap: Boolean,
    remainingPictureQuota: Int,
    isRecordingVoiceNote: Boolean,
    recordingSeconds: Int,
    composerText: String,
    onComposerTextChange: (String) -> Unit,
    onComposerFocusedChange: (Boolean) -> Unit,
    composerFocusRequester: FocusRequester,
    draftSnapBase64: String,
    onDraftSnapBase64Change: (String) -> Unit,
    hideMyNameInGroup: Boolean,
    onHideMyNameInGroupChange: (Boolean) -> Unit,
    replyingToMessage: DirectMessage?,
    onReplyingToMessageChange: (DirectMessage?) -> Unit,
    snackbarHostState: SnackbarHostState,
    onUnblockContact: (String) -> Unit,
    onOpenGroupAdminSheet: () -> Unit,
    onRequestMicPermissionFor: (String) -> Unit,
    onLaunchSystemVoiceToTextPrompt: () -> Unit,
    onRequestCameraSnap: () -> Unit,
    onLaunchGalleryPhoto: () -> Unit,
    onRequestVoiceNoteStart: () -> Unit,
    onCancelVoiceNoteRecording: () -> Unit,
    onStopAndSendVoiceNote: () -> Unit,
    onOpenQuickThumbEmojiPicker: () -> Unit
) {
    val vox = VoxTheme.colors
    Surface(
        color = vox.cardSurface,
        shadowElevation = if (vox.isDark) 0.dp else 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            AnimatedVisibility(
                visible = !typingIndicatorLabel.isNullOrBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val activityAccent = when (liveActivity?.type) {
                    DmLiveActivityType.RECORDING_PTT -> LiveCoral
                    DmLiveActivityType.VOICE_TO_TEXT -> SafetyEmerald
                    DmLiveActivityType.LISTENING_CLIP -> VoiceCyan
                    DmLiveActivityType.TYPING, null -> MaterialTheme.colorScheme.primary
                }
                val activityBg = when (liveActivity?.type) {
                    DmLiveActivityType.RECORDING_PTT -> LiveCoral.copy(alpha = 0.14f)
                    DmLiveActivityType.VOICE_TO_TEXT -> SafetyEmerald.copy(alpha = 0.14f)
                    DmLiveActivityType.LISTENING_CLIP -> VoiceCyan.copy(alpha = 0.14f)
                    DmLiveActivityType.TYPING, null -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                }
                val pulseTransition = rememberInfiniteTransition(label = "dm_bottom_activity_pulse")
                val pulseAlpha by pulseTransition.animateFloat(
                    initialValue = 0.45f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 620),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "dm_bottom_activity_alpha"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(activityBg)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("dm_typing_indicator"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (liveActivity?.type) {
                        DmLiveActivityType.RECORDING_PTT -> Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Recording PTT",
                            tint = activityAccent.copy(alpha = pulseAlpha),
                            modifier = Modifier.size(16.dp)
                        )
                        DmLiveActivityType.VOICE_TO_TEXT -> Icon(
                            imageVector = Icons.Rounded.Subtitles,
                            contentDescription = "Using Voice-to-Text",
                            tint = activityAccent.copy(alpha = pulseAlpha),
                            modifier = Modifier.size(16.dp)
                        )
                        DmLiveActivityType.LISTENING_CLIP -> Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = "Listening to clip",
                            tint = activityAccent.copy(alpha = pulseAlpha),
                            modifier = Modifier.size(16.dp)
                        )
                        DmLiveActivityType.TYPING, null -> TypingIndicatorDots(color = activityAccent)
                    }
                    Text(
                        text = typingIndicatorLabel.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = activityAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if ((isCompanyOwnerMonitor || isStaffModMonitor) && isInvisibleOwnerMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(vox.activePillStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("owner_invisible_composer_hidden_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isStaffModMonitor) {
                            "Invisible Staff Mode active — switch to Visible to send messages."
                        } else {
                            "Invisible Mode active — switch to Visible to send a message."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            if (isStaffModMonitor) {
                                viewModel.switchStaffVisibility(false, userProfile.effectiveDisplayName(), myStaffTier)
                            } else {
                                viewModel.setInvisibleOwnerMode(false)
                            }
                        },
                        modifier = Modifier.testTag("owner_bottom_switch_visible_button")
                    ) {
                        Text("Go Visible", color = ModAmber, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (isGroupDisabledByStaff && !isAppStaff) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.16f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("group_dm_disabled_composer_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Group DM Disabled",
                        tint = LiveCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "This Group DM has been disabled by VOX Staff due to violations.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral
                    )
                }
            } else if (amIBannedInGroup) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.14f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("dm_group_banned_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Banned from Group DM",
                        tint = LiveCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "You have been banned from this Group DM by the Group Admin or VOX Staff.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral
                    )
                }
            } else if (amIBouncedInGroup) {
                val remLabel = thread?.remainingGroupBounceLabel(viewModel.currentUserId, nowMillis).orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ModAmber.copy(alpha = 0.16f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("dm_group_bounced_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TimerOff,
                        contentDescription = "Bounced from Group DM",
                        tint = ModAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "You were bounced from this Group DM for 24h ($remLabel).",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ModAmber
                    )
                }
            } else if (isMessagingDisabledByStaff) {
                val dmNotice = userProfile.featureRestrictionNotice(
                    com.example.data.RestrictableFeature.DM,
                    nowMillis
                ) ?: "Your messaging has been disabled by Staff. You can read messages but cannot send until re-enabled."
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.14f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("dm_staff_messaging_disabled_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Messaging disabled by Staff",
                        tint = LiveCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = dmNotice,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral
                    )
                }
            } else if (subMsgDisabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.14f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("dm_sub_messaging_disabled_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Messaging disabled by company owner",
                        tint = LiveCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Messaging has been disabled on your sub-account by your company owner. You can read messages but cannot send.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral
                    )
                }
            } else if (amIMutedInGroup) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ModAmber.copy(alpha = 0.14f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("dm_group_muted_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = "Muted in Group DM",
                        tint = ModAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "You are muted in this Group DM by the Group Admin. You can read messages but cannot send.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ModAmber
                    )
                }
            } else if (isVoxOfficial) {
                val isGiftReceived = thread?.isGiftReceivedThread() == true
                if (isGiftReceived) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ModAmber.copy(alpha = 0.12f))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("dm_gift_received_readonly_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Gift Received relay",
                            tint = ModAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Gift Received · Relay message from VOX — replies are disabled.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ModAmber
                        )
                    }
                } else if (isAppStaff) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("dm_vox_official_staff_composer"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = SnapBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Chime in as $myEffectiveName (${if (myStaffTier == StaffTier.ADMIN) "Admin" else "Support"}) · Visible to all VOX users",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SnapBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = composerText,
                                onValueChange = { onComposerTextChange(it.take(DirectMessage.maxMessageLengthFor(myStaffTier))) },
                                placeholder = {
                                    Text(
                                        text = "Reply as $myEffectiveName…",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                maxLines = 4,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { onComposerFocusedChange(it.isFocused) }
                                    .testTag("dm_vox_official_reply_input")
                            )
                            val canSendStaffReply = composerText.trim().isNotEmpty() && !isSending
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canSendStaffReply) {
                                        val draft = composerText
                                        viewModel.sendVoxOfficialReply(
                                            text = draft,
                                            senderName = myEffectiveName,
                                            senderTier = myStaffTier
                                        ) {
                                            onComposerTextChange("")
                                        }
                                    }
                                    .testTag("dm_vox_official_reply_send_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .then(
                                            if (canSendStaffReply) {
                                                Modifier
                                                    .shadow(3.dp, CircleShape, clip = false)
                                                    .clip(CircleShape)
                                                    .background(vox.primaryButtonBrush, CircleShape)
                                                    .border(
                                                        1.dp,
                                                        Color.White.copy(alpha = if (vox.isDark) 0.16f else 0.28f),
                                                        CircleShape
                                                    )
                                            } else {
                                                Modifier
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                            }
                                        )
                                ) {
                                    if (isSending) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = vox.primaryButtonContent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send official VOX reply",
                                            tint = if (canSendStaffReply) vox.primaryButtonContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(19.dp)
                                                .offset(x = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SnapBlue.copy(alpha = 0.12f))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("dm_vox_official_readonly_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Official VOX announcement channel",
                            tint = SnapBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Official VOX Announcements · Tap or long-press a message to react.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SnapBlue
                        )
                    }
                }
            } else if (amIKicked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.12f))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("dm_kicked_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Blocked from messaging",
                        tint = LiveCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "You were removed from messaging in this private chat.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral
                    )
                }
            } else if (isBlockedThread && !isStaffModMonitor) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LiveCoral.copy(alpha = 0.12f))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("dm_blocked_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Contact blocked",
                        tint = LiveCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (iBlockedOther) {
                            "You blocked $otherName. Incoming messages are stopped."
                        } else {
                            "Messaging is unavailable in this chat."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LiveCoral,
                        modifier = Modifier.weight(1f)
                    )
                    if (iBlockedOther && otherUid.isNotBlank()) {
                        TextButton(
                            onClick = { onUnblockContact(otherUid) },
                            modifier = Modifier.testTag("dm_unblock_contact_button")
                        ) {
                            Text(
                                text = "Unblock",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                DmBottomPttControlsSection(
                    viewModel = viewModel,
                    thread = thread,
                    userProfile = userProfile,
                    myStaffTier = myStaffTier,
                    myEffectiveName = myEffectiveName,
                    otherName = otherName,
                    isVoxOfficial = isVoxOfficial,
                    isAppStaff = isAppStaff,
                    isGroupAdmin = isGroupAdmin,
                    isGroupAdminOrAppAdmin = isGroupAdminOrAppAdmin,
                    isKeyboardOpen = isKeyboardOpen,
                    requiresGroupPttSelection = requiresGroupPttSelection,
                    canUseGroupPtt = canUseGroupPtt,
                    canMyAccountUsePtt = canMyAccountUsePtt,
                    canUseListenOnlyLiveAudio = canUseListenOnlyLiveAudio,
                    isMyPttEnabled = isMyPttEnabled,
                    isOtherPttEnabled = isOtherPttEnabled,
                    isMutualPttActive = isMutualPttActive,
                    isMyPttVttOn = isMyPttVttOn,
                    isMyLiveAudioListenOn = isMyLiveAudioListenOn,
                    isVttOnlyPttMode = isVttOnlyPttMode,
                    isAnyThreadVttActive = isAnyThreadVttActive,
                    forceVttBecausePeerMuted = forceVttBecausePeerMuted,
                    hasOtherLiveListener = hasOtherLiveListener,
                    blockedByGroupAdminTalking = blockedByGroupAdminTalking,
                    subPttDisabled = subPttDisabled,
                    subMicDisabled = subMicDisabled,
                    isThisThreadLivePttConnected = isThisThreadLivePttConnected,
                    isThisThreadLivePttConnecting = isThisThreadLivePttConnecting,
                    isThisThreadTransmitting = isThisThreadTransmitting,
                    isVoiceToTextOnlyTransmitting = isVoiceToTextOnlyTransmitting,
                    isThisThreadVttFinalizing = isThisThreadVttFinalizing,
                    thisThreadRemoteSpeaker = thisThreadRemoteSpeaker,
                    isFloatingPttEnabled = isFloatingPttEnabled,
                    isVolumeDownPttEnabled = isVolumeDownPttEnabled,
                    isInCall = isInCall,
                    isMicActive = isMicActive,
                    pttElapsedSec = pttElapsedSec,
                    pttMaxSec = pttMaxSec,
                    myMaxPttSeconds = myMaxPttSeconds,
                    livePttTranscript = livePttTranscript,
                    isSpeechRecognizerReady = isSpeechRecognizerReady,
                    speechRmsLevel = speechRmsLevel,
                    snackbarHostState = snackbarHostState,
                    onOpenGroupAdminSheet = onOpenGroupAdminSheet,
                    onRequestMicPermissionFor = onRequestMicPermissionFor,
                    onLaunchSystemVoiceToTextPrompt = onLaunchSystemVoiceToTextPrompt
                )

                val isStandaloneVttOnlyActive = thread != null &&
                    (!isMyPttEnabled || isVolumeDownPttEnabled) &&
                    ((!isThisThreadLivePttConnected && !isThisThreadLivePttConnecting) || isVttOnlyPttMode) &&
                    ((isThisThreadTransmitting && isVoiceToTextOnlyTransmitting) || isThisThreadVttFinalizing)
                val showStandaloneHardwareVttBar = isStandaloneVttOnlyActive &&
                    (isVolumeDownPttEnabled || !isMyPttVttOn)
                if (showStandaloneHardwareVttBar) {
                    val vttBarContext = LocalContext.current
                    val isListeningNow = isThisThreadTransmitting && isVoiceToTextOnlyTransmitting
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.2.dp, SafetyEmerald.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("dm_volume_vtt_live_transcript_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(SafetyEmerald.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Speaking now",
                                    tint = SafetyEmerald,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = when {
                                        isThisThreadVttFinalizing -> "Sending to $otherName..."
                                        !isSpeechRecognizerReady -> "Starting mic..."
                                        else -> "Speaking now"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SafetyEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        livePttTranscript.isNotBlank() -> livePttTranscript
                                        isThisThreadVttFinalizing -> "Finalizing message..."
                                        isVolumeDownPttEnabled -> "Speak now · Tap Send or Vol- to send"
                                        else -> "Listening… auto-sends when you pause"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isListeningNow) {
                                IconButton(
                                    onClick = {
                                        LivePttSessionManager.setTransmitting(
                                            context = vttBarContext,
                                            transmitting = false,
                                            threadId = thread!!.id,
                                            peerName = otherName,
                                            myUserId = viewModel.currentUserId,
                                            myDisplayName = myEffectiveName,
                                            forceVoiceToTextOnly = true,
                                            keepListeningIfNotReady = false
                                        )
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("dm_volume_vtt_send_now_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(SafetyEmerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send voice-to-text now",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { LivePttSessionManager.cancelPttSpeechCapture() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("dm_volume_vtt_cancel_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Cancel voice-to-text",
                                        tint = LiveCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isEncodingSnap || draftSnapBase64.isNotBlank()) {
                    val draftBmp = rememberBase64ImageBitmap(draftSnapBase64)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isEncodingSnap) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Preparing snap picture…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (draftBmp != null) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Image(
                                    bitmap = draftBmp,
                                    contentDescription = "Draft snap preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Snap ready to send",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Add a caption or tap Send Now · $remainingPictureQuota/10 left (10m)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    val toSend = composerText.trim()
                                    val snapToSend = draftSnapBase64
                                    if (snapToSend.isNotBlank()) {
                                        onComposerTextChange("")
                                        onDraftSnapBase64Change("")
                                        viewModel.sendMessage(
                                            senderName = myEffectiveName,
                                            senderTier = myStaffTier,
                                            text = toSend,
                                            imageBase64 = snapToSend,
                                            hideSenderName = isGroup && (thread?.anonymousModeDisabled != true) && hideMyNameInGroup,
                                            displayedSenderTier = myDisplayedStaffTier
                                        )
                                    }
                                },
                                enabled = !isSending && !isEncodingSnap && remainingPictureQuota > 0,
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("dm_send_snap_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send snap now",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Send Now",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            IconButton(
                                onClick = { onDraftSnapBase64Change("") },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dm_remove_draft_snap")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove snapped photo",
                                    tint = LiveCoral
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }

                if (isRecordingVoiceNote) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LiveCoral.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("dm_voice_recording_bar"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onCancelVoiceNoteRecording,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dm_voice_cancel_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Cancel voice note",
                                        tint = LiveCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(LiveCoral)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recording voice note…",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = LiveCoral
                            )
                            val voiceDurationIndicator = if (myMaxVoiceNoteSeconds != null) {
                                "${formatVoiceDuration(recordingSeconds.toLong())} / ${formatVoiceDuration(myMaxVoiceNoteSeconds.toLong())} · $myVoiceNoteBadgeLabel"
                            } else {
                                "${formatVoiceDuration(recordingSeconds.toLong())} · $myVoiceNoteBadgeLabel"
                            }
                            Text(
                                text = voiceDurationIndicator,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onStopAndSendVoiceNote)
                                .testTag("dm_voice_send_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .shadow(3.dp, CircleShape, clip = false)
                                    .clip(CircleShape)
                                    .background(LiveCoral, CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send voice note",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(19.dp)
                                        .offset(x = 1.dp)
                                )
                            }
                        }
                    }
                } else {
                    if (isGroup && !isKeyboardOpen) {
                        val anonDisabled = thread?.anonymousModeDisabled == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (anonDisabled) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = "Anonymous Mode disabled",
                                    tint = ModAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Anonymous Mode (Hide Name) disabled by Group Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ModAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dm_anonymous_disabled_notice")
                                )
                            } else {
                                FilterChip(
                                    selected = hideMyNameInGroup,
                                    onClick = { onHideMyNameInGroupChange(!hideMyNameInGroup) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = "Hide my name",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (hideMyNameInGroup) "Hide Name: ON" else "Hide Name",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("dm_hide_name_toggle")
                                )
                                Text(
                                    text = if (hideMyNameInGroup) {
                                        "Others won't see your name (still reportable)"
                                    } else {
                                        "Tap Hide Name to send anonymously"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = replyingToMessage != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val replyTarget = replyingToMessage
                        if (replyTarget != null) {
                            val replyAuthor = when {
                                replyTarget.senderId == viewModel.currentUserId -> "yourself"
                                replyTarget.isNameHiddenFor(viewModel.currentUserId) -> "Anonymous"
                                else -> replyTarget.senderName.ifBlank { otherName }
                            }
                            val replyPreview = when {
                                replyTarget.isViewOnceSnap() -> "View-once snap"
                                replyTarget.isQuickVideo() -> "Video (${replyTarget.audioDurationSec.coerceIn(1L, 15L)}s)"
                                replyTarget.text.isNotBlank() -> replyTarget.text.replace(Regex("\\s+"), " ").trim()
                                replyTarget.hasVoiceNote() -> "Voice note (${replyTarget.audioDurationSec}s)"
                                replyTarget.imageBase64.isNotBlank() -> "Photo"
                                else -> "Message"
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("dm_reply_banner")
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
                                        contentDescription = "Replying",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Replying to $replyAuthor",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = replyPreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onReplyingToMessageChange(null) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("dm_reply_banner_dismiss")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Cancel reply",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        IconButton(
                            onClick = onRequestCameraSnap,
                            enabled = !isSending && !isEncodingSnap,
                            modifier = Modifier
                                .size(46.dp)
                                .testTag("dm_snap_camera_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = "Snap picture with camera",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onLaunchGalleryPhoto,
                            enabled = !isSending && !isEncodingSnap,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("dm_snap_gallery_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Send photo from gallery",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        val composerVoiceIsVttOnly = isMyPttVttOn && !isMyPttEnabled
                        IconButton(
                            onClick = {
                                if (composerVoiceIsVttOnly) {
                                    onLaunchSystemVoiceToTextPrompt()
                                } else {
                                    onRequestVoiceNoteStart()
                                }
                            },
                            enabled = !isSending && !isEncodingSnap,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("dm_voice_note_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    composerVoiceIsVttOnly -> Icons.Rounded.Subtitles
                                    canUseGroupPtt -> Icons.Rounded.Mic
                                    else -> Icons.Rounded.MicOff
                                },
                                contentDescription = when {
                                    composerVoiceIsVttOnly -> "Speak Voice-to-Text message"
                                    canUseGroupPtt -> "Record voice note"
                                    else -> "PTT restricted to selected speakers"
                                },
                                tint = when {
                                    composerVoiceIsVttOnly -> SnapBlue
                                    canUseGroupPtt -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        val maxDmChars = DirectMessage.maxMessageLengthFor(myStaffTier)
                        OutlinedTextField(
                            value = composerText,
                            onValueChange = { next ->
                                val clipped = next.take(maxDmChars)
                                onComposerTextChange(clipped)
                                viewModel.onDraftTextChanged(
                                    text = clipped,
                                    suppressed = suppressTypingBroadcast
                                )
                            },
                            placeholder = {
                                Text(
                                    if (draftSnapBase64.isNotBlank()) "Add a caption…"
                                    else stringResource(R.string.hint_send_dm)
                                )
                            },
                            trailingIcon = if (composerText.length >= maxDmChars - 40) {
                                {
                                    Text(
                                        text = "${composerText.length}/$maxDmChars",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (composerText.length >= maxDmChars) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = vox.searchFieldSurface,
                                unfocusedContainerColor = vox.searchFieldSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = vox.searchFieldBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(composerFocusRequester)
                                .onFocusChanged { onComposerFocusedChange(it.isFocused) }
                                .testTag("dm_message_input")
                        )

                        if (canSend) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = canSend && !isSending) {
                                        val rawSend = composerText.trim()
                                        val snapToSend = draftSnapBase64
                                        val activeReply = replyingToMessage
                                        val toSend = if (activeReply != null && rawSend.isNotEmpty()) {
                                            val rName = when {
                                                activeReply.senderId == viewModel.currentUserId -> myEffectiveName
                                                activeReply.isNameHiddenFor(viewModel.currentUserId) -> "Anonymous"
                                                else -> activeReply.senderName.ifBlank { otherName }
                                            }
                                            val rSnippet = when {
                                                activeReply.isViewOnceSnap() -> "View-once snap"
                                                activeReply.isQuickVideo() -> "Video (${activeReply.audioDurationSec.coerceIn(1L, 15L)}s)"
                                                activeReply.text.isNotBlank() -> activeReply.text.replace(Regex("\\s+"), " ").trim().take(48)
                                                activeReply.hasVoiceNote() -> "Voice note"
                                                activeReply.imageBase64.isNotBlank() -> "Photo"
                                                else -> "Message"
                                            }
                                            "↩ $rName: \"$rSnippet\"\n$rawSend".take(maxDmChars)
                                        } else {
                                            rawSend
                                        }
                                        if (toSend.isNotEmpty() || snapToSend.isNotBlank()) {
                                            onComposerTextChange("")
                                            onDraftSnapBase64Change("")
                                            onReplyingToMessageChange(null)
                                            viewModel.sendMessage(
                                                senderName = myEffectiveName,
                                                senderTier = myStaffTier,
                                                text = toSend,
                                                imageBase64 = snapToSend,
                                                hideSenderName = isGroup && (thread?.anonymousModeDisabled != true) && hideMyNameInGroup,
                                                displayedSenderTier = myDisplayedStaffTier
                                            )
                                        }
                                    }
                                    .testTag("dm_send_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .shadow(
                                            elevation = if (vox.isDark) 4.dp else 3.dp,
                                            shape = CircleShape,
                                            clip = false
                                        )
                                        .clip(CircleShape)
                                        .background(vox.primaryButtonBrush, CircleShape)
                                        .border(
                                            width = 1.dp,
                                            color = Color.White.copy(alpha = if (vox.isDark) 0.16f else 0.28f),
                                            shape = CircleShape
                                        )
                                ) {
                                    if (isSending) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = vox.primaryButtonContent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send private message",
                                            tint = vox.primaryButtonContent,
                                            modifier = Modifier
                                                .size(19.dp)
                                                .offset(x = 1.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            val canSendThumbsUp = !amIKicked && !isBlockedThread && !isGroupLockedOut && !amIMutedInGroup && !isMessagingDisabledByStaff && !isSending && !isEncodingSnap
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        enabled = canSendThumbsUp,
                                        onClick = {
                                            viewModel.sendMessage(
                                                senderName = myEffectiveName,
                                                senderTier = myStaffTier,
                                                text = "👍",
                                                hideSenderName = isGroup && (thread?.anonymousModeDisabled != true) && hideMyNameInGroup,
                                                displayedSenderTier = myDisplayedStaffTier
                                            )
                                        },
                                        onLongClick = onOpenQuickThumbEmojiPicker
                                    )
                                    .testTag("dm_thumbs_up_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (vox.isDark) 0.35f else 0.20f)
                                    ),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "👍",
                                            fontSize = 20.sp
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

@Composable
private fun DmBottomPttControlsSection(
    viewModel: DirectChatViewModel,
    thread: DirectThread?,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    myEffectiveName: String,
    otherName: String,
    isVoxOfficial: Boolean,
    isAppStaff: Boolean,
    isGroupAdmin: Boolean,
    isGroupAdminOrAppAdmin: Boolean,
    isKeyboardOpen: Boolean,
    requiresGroupPttSelection: Boolean,
    canUseGroupPtt: Boolean,
    canMyAccountUsePtt: Boolean,
    canUseListenOnlyLiveAudio: Boolean,
    isMyPttEnabled: Boolean,
    isOtherPttEnabled: Boolean,
    isMutualPttActive: Boolean,
    isMyPttVttOn: Boolean,
    isMyLiveAudioListenOn: Boolean,
    isVttOnlyPttMode: Boolean,
    isAnyThreadVttActive: Boolean,
    forceVttBecausePeerMuted: Boolean,
    hasOtherLiveListener: Boolean,
    blockedByGroupAdminTalking: Boolean,
    subPttDisabled: Boolean,
    subMicDisabled: Boolean,
    isThisThreadLivePttConnected: Boolean,
    isThisThreadLivePttConnecting: Boolean,
    isThisThreadTransmitting: Boolean,
    isVoiceToTextOnlyTransmitting: Boolean,
    isThisThreadVttFinalizing: Boolean,
    thisThreadRemoteSpeaker: String?,
    isFloatingPttEnabled: Boolean,
    isVolumeDownPttEnabled: Boolean,
    isInCall: Boolean,
    isMicActive: Boolean,
    pttElapsedSec: Int,
    pttMaxSec: Int,
    myMaxPttSeconds: Int,
    livePttTranscript: String,
    isSpeechRecognizerReady: Boolean,
    speechRmsLevel: Float,
    snackbarHostState: SnackbarHostState,
    onOpenGroupAdminSheet: () -> Unit,
    onRequestMicPermissionFor: (String) -> Unit,
    onLaunchSystemVoiceToTextPrompt: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = !isKeyboardOpen,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (requiresGroupPttSelection && thread != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (canUseGroupPtt) SafetyEmerald.copy(alpha = 0.12f)
                            else ModAmber.copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("dm_group_ptt_speaker_status_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (canUseGroupPtt) Icons.Rounded.RecordVoiceOver else Icons.Rounded.MicOff,
                        contentDescription = "Group PTT speaker mode",
                        tint = if (canUseGroupPtt) SafetyEmerald else ModAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            isGroupAdminOrAppAdmin ->
                                "Large Group PTT (${thread.participantIds.size} users): ${thread.pttAllowedUserIds.size} speaker(s) selected."
                            canUseGroupPtt ->
                                "Large Group PTT (${thread.participantIds.size} users): You are an approved PTT speaker."
                            else ->
                                "Large Group PTT (${thread.participantIds.size} users): Listen-only. Ask the Group Admin for PTT access."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (isGroupAdminOrAppAdmin) {
                        TextButton(
                            onClick = onOpenGroupAdminSheet,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("dm_group_select_ptt_speakers_button")
                        ) {
                            Text(
                                text = "Speakers",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            if (isOtherPttEnabled && !isMyPttEnabled && thread != null) {
                if (canMyAccountUsePtt && !isMyLiveAudioListenOn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SnapBlue.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("dm_ptt_invite_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "Live Push to Talk invite",
                            tint = SnapBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "$otherName turned on Live Push-to-Talk. Enable to stream live audio (or toggle Live Audio to just listen).",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val isUnlimitedStaffOrAdmin = isAppStaff || myStaffTier.isStaff()
                                if (!isUnlimitedStaffOrAdmin && LivePttSessionManager.hasAnotherActivePttSession(viewModel.threadId)) {
                                    val activeLabel = LivePttSessionManager.activePttConflictPeerName(viewModel.threadId)
                                    scope.launch {
                                        snackbarHostState.showTopMessage(
                                            "You are already in a PTT session ($activeLabel). Disconnect it first — regular users can only be in 1 PTT session at a time."
                                        )
                                    }
                                    return@Button
                                }
                                val micGranted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!micGranted) {
                                    onRequestMicPermissionFor("PTT")
                                }
                                viewModel.setPttEnabled(
                                    enabled = true,
                                    isAdmin = myStaffTier == StaffTier.ADMIN,
                                    isStaffOrAdmin = isUnlimitedStaffOrAdmin
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyEmerald),
                            modifier = Modifier.testTag("dm_ptt_accept_button")
                        ) {
                            Text(
                                text = "Enable",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                } else if (canUseListenOnlyLiveAudio) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isMyLiveAudioListenOn) SnapBlue.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("dm_live_audio_listen_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Podcasts,
                            contentDescription = "Live Audio broadcast listen",
                            tint = if (isMyLiveAudioListenOn) SnapBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = when {
                                isMyLiveAudioListenOn && !thisThreadRemoteSpeaker.isNullOrBlank() ->
                                    "LIVE AUDIO · $thisThreadRemoteSpeaker is speaking…"
                                isMyLiveAudioListenOn ->
                                    "Live Audio Listening ON · Hearing $otherName's live PTT broadcasts"
                                else ->
                                    "$otherName has PTT ON. Tap Live Audio to hear broadcasts (otherwise arrives as Voice-to-Text)."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                viewModel.setPttListenOnly(
                                    enabled = !isMyLiveAudioListenOn,
                                    isStaffOrAdmin = isAppStaff || myStaffTier.isStaff()
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMyLiveAudioListenOn) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                                contentColor = if (isMyLiveAudioListenOn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("dm_live_audio_listen_banner_button")
                        ) {
                            Text(
                                text = if (isMyLiveAudioListenOn) "Turn Off" else "Live Audio",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            } else if (!isMyPttEnabled && isMyLiveAudioListenOn && canUseListenOnlyLiveAudio && thread != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SnapBlue.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("dm_live_audio_listening_strip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Podcasts,
                        contentDescription = "Live Audio active",
                        tint = SnapBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (!thisThreadRemoteSpeaker.isNullOrBlank()) {
                            "LIVE AUDIO · $thisThreadRemoteSpeaker is speaking…"
                        } else {
                            "Live Audio ON · Ready to hear incoming PTT audio (listen-only)"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SnapBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }

            val hasMyPttOrVttEnabled = isMyPttEnabled || isMyPttVttOn
            if (hasMyPttOrVttEnabled && canMyAccountUsePtt && thread != null) {
                val hasActiveFloatingOrDockedPtt = !isVolumeDownPttEnabled &&
                    isFloatingPttEnabled &&
                    isMyPttEnabled &&
                    !isVttOnlyPttMode &&
                    (isThisThreadLivePttConnected || isThisThreadLivePttConnecting)
                val hideBottomPttForVolumeDown = isVolumeDownPttEnabled && (isMyPttEnabled || isMyPttVttOn)
                val showBottomBigPttButton = !hasActiveFloatingOrDockedPtt && !hideBottomPttForVolumeDown
                val showLiveVttTranscript = !isVolumeDownPttEnabled &&
                    (isThisThreadTransmitting || isThisThreadVttFinalizing) &&
                    (livePttTranscript.isNotBlank() || isVttOnlyPttMode || isVoiceToTextOnlyTransmitting || isThisThreadVttFinalizing)
                val showBottomPttSection =
                    blockedByGroupAdminTalking || showBottomBigPttButton || showLiveVttTranscript
                if (showBottomPttSection) {
                    val latestOtherName by rememberUpdatedState(otherName)
                    val latestMyEffectiveName by rememberUpdatedState(myEffectiveName)
                    val latestIsInCall by rememberUpdatedState(isInCall)
                    val latestBlockedByGroupAdmin by rememberUpdatedState(blockedByGroupAdminTalking)
                    val latestIsVttOnly by rememberUpdatedState(isVttOnlyPttMode)
                    val latestIsThisThreadTx by rememberUpdatedState(isThisThreadTransmitting)
                    val latestSubPttDisabled by rememberUpdatedState(subPttDisabled)
                    val latestSubMicDisabled by rememberUpdatedState(subMicDisabled)
                    val latestDisableMic by rememberUpdatedState(!myStaffTier.isAdmin() && userProfile.disableMic)
                    val latestLaunchSystemVtt by rememberUpdatedState(onLaunchSystemVoiceToTextPrompt)
                    val latestRequestMic by rememberUpdatedState(onRequestMicPermissionFor)
                    val hasSystemSpeechPrompt = remember(context) {
                        LivePttSessionManager.isSystemSpeechPromptAvailable(context)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showLiveVttTranscript) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SnapBlue.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SnapBlue.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dm_ptt_live_transcript_bar")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size((10 + (speechRmsLevel * 8f).toInt()).dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSpeechRecognizerReady) LiveCoral else SnapBlue
                                            )
                                    )
                                    Text(
                                        text = when {
                                            livePttTranscript.isNotBlank() ->
                                                "Voice-to-Text: \"$livePttTranscript\""
                                            isThisThreadVttFinalizing ->
                                                "Sending Voice-to-Text message…"
                                            !isSpeechRecognizerReady ->
                                                "Starting microphone for Voice-to-Text…"
                                            else ->
                                                "Listening… speak now (auto-sends when you pause)"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = SnapBlue,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isThisThreadTransmitting && (isVttOnlyPttMode || isVoiceToTextOnlyTransmitting)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SafetyEmerald,
                                            onClick = {
                                                LivePttSessionManager.setTransmitting(
                                                    context = context,
                                                    transmitting = false,
                                                    threadId = thread.id,
                                                    peerName = otherName,
                                                    myUserId = viewModel.currentUserId,
                                                    myDisplayName = myEffectiveName,
                                                    forceVoiceToTextOnly = true,
                                                    keepListeningIfNotReady = false
                                                )
                                            },
                                            modifier = Modifier.testTag("dm_ptt_vtt_send_now_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                                    contentDescription = "Send voice-to-text now",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Send",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { LivePttSessionManager.cancelPttSpeechCapture() },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("dm_ptt_vtt_cancel_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Cancel voice-to-text",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (blockedByGroupAdminTalking) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LiveCoral.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, LiveCoral.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("group_admin_talking_banner")
                            ) {
                                Text(
                                    text = "Group DM Admin is speaking (Priority Mic) — your mic is muted until they finish.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LiveCoral,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                        if (showBottomBigPttButton) {
                            val voxPtt = VoxTheme.colors
                            val pttGradientBrush = when {
                                blockedByGroupAdminTalking -> null
                                isThisThreadTransmitting -> null
                                isGroupAdmin -> null
                                isThisThreadVttFinalizing || isVttOnlyPttMode || !thisThreadRemoteSpeaker.isNullOrBlank() ->
                                    voxPtt.primaryButtonBrush
                                else -> voxPtt.signatureBrush
                            }
                            val pttForegroundColor = when {
                                blockedByGroupAdminTalking -> MaterialTheme.colorScheme.onSurfaceVariant
                                isThisThreadTransmitting || isGroupAdmin -> Color.White
                                isThisThreadVttFinalizing || isVttOnlyPttMode || !thisThreadRemoteSpeaker.isNullOrBlank() ->
                                    voxPtt.primaryButtonContent
                                pttGradientBrush != null -> voxPtt.signatureGradientStart.contrastingForeground()
                                else -> MaterialTheme.colorScheme.onPrimary
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        pttGradientBrush != null -> Color.Transparent
                                        blockedByGroupAdminTalking -> MaterialTheme.colorScheme.surfaceVariant
                                        isThisThreadTransmitting -> LiveCoral
                                        isGroupAdmin -> ModAmber
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    shadowElevation = if (blockedByGroupAdminTalking) 0.dp else 4.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .then(
                                            if (pttGradientBrush != null) {
                                                Modifier.background(pttGradientBrush, RoundedCornerShape(999.dp))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .pointerInput(thread.id, isVttOnlyPttMode) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                down.consume()
                                                if (latestBlockedByGroupAdmin) {
                                                    scope.launch {
                                                        snackbarHostState.showTopMessage("Group DM Admin has priority mic right now.")
                                                    }
                                                    awaitDmPttPointerRelease(down.id)
                                                    return@awaitEachGesture
                                                }
                                                if (latestSubPttDisabled || latestSubMicDisabled) {
                                                    scope.launch {
                                                        snackbarHostState.showTopMessage(
                                                            if (latestSubPttDisabled) "Push-to-Talk has been disabled by your company owner."
                                                            else "Your microphone has been disabled by your company owner."
                                                        )
                                                    }
                                                    awaitDmPttPointerRelease(down.id)
                                                    return@awaitEachGesture
                                                }
                                                if (latestDisableMic) {
                                                    scope.launch {
                                                        snackbarHostState.showTopMessage("Microphone access is disabled on your account.")
                                                    }
                                                    awaitDmPttPointerRelease(down.id)
                                                    return@awaitEachGesture
                                                }
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (!granted) {
                                                    latestRequestMic(if (latestIsVttOnly) "PTT_VTT" else "PTT")
                                                    awaitDmPttPointerRelease(down.id)
                                                    return@awaitEachGesture
                                                }
                                                val peerNameNow = latestOtherName
                                                val myNameNow = latestMyEffectiveName
                                                if (latestIsVttOnly) {
                                                    if (latestIsThisThreadTx) {
                                                        LivePttSessionManager.setTransmitting(
                                                            context = context,
                                                            transmitting = false,
                                                            threadId = thread.id,
                                                            peerName = peerNameNow,
                                                            myUserId = viewModel.currentUserId,
                                                            myDisplayName = myNameNow,
                                                            forceVoiceToTextOnly = true,
                                                            keepListeningIfNotReady = false
                                                        )
                                                        awaitDmPttPointerRelease(down.id)
                                                    } else {
                                                        val hasInlineSpeech = LivePttSessionManager.isInlineSpeechRecognitionAvailable(context)
                                                        if (!hasInlineSpeech) {
                                                            awaitDmPttPointerRelease(down.id)
                                                            scope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                                                                latestLaunchSystemVtt()
                                                            }
                                                        } else {
                                                            val downAtMs = SystemClock.elapsedRealtime()
                                                            LivePttSessionManager.setTransmitting(
                                                                context = context,
                                                                transmitting = true,
                                                                threadId = thread.id,
                                                                peerName = peerNameNow,
                                                                myUserId = viewModel.currentUserId,
                                                                myDisplayName = myNameNow,
                                                                forceVoiceToTextOnly = true
                                                            )
                                                            awaitDmPttPointerRelease(down.id)
                                                            val heldMs = SystemClock.elapsedRealtime() - downAtMs
                                                            if (heldMs >= 450L) {
                                                                LivePttSessionManager.setTransmitting(
                                                                    context = context,
                                                                    transmitting = false,
                                                                    threadId = thread.id,
                                                                    peerName = peerNameNow,
                                                                    myUserId = viewModel.currentUserId,
                                                                    myDisplayName = myNameNow,
                                                                    forceVoiceToTextOnly = true,
                                                                    keepListeningIfNotReady = true
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else if (latestIsInCall) {
                                                    viewModel.setPttLiveMic(myNameNow, true)
                                                    awaitDmPttPointerRelease(down.id)
                                                    viewModel.setPttLiveMic(myNameNow, false)
                                                } else {
                                                    LivePttSessionManager.setTransmitting(
                                                        context = context,
                                                        transmitting = true,
                                                        threadId = thread.id,
                                                        peerName = peerNameNow,
                                                        myUserId = viewModel.currentUserId,
                                                        myDisplayName = myNameNow,
                                                        forceVoiceToTextOnly = false
                                                    )
                                                    awaitDmPttPointerRelease(down.id)
                                                    LivePttSessionManager.setTransmitting(
                                                        context = context,
                                                        transmitting = false,
                                                        threadId = thread.id,
                                                        peerName = peerNameNow,
                                                        myUserId = viewModel.currentUserId,
                                                        myDisplayName = myNameNow,
                                                        forceVoiceToTextOnly = false
                                                    )
                                                }
                                            }
                                        }
                                        .testTag("dm_ptt_button")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isVttOnlyPttMode) Icons.Rounded.Subtitles else Icons.Rounded.RecordVoiceOver,
                                            contentDescription = if (isVttOnlyPttMode) "Tap or hold for Voice to Text" else "Live Push to Talk",
                                            tint = pttForegroundColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                blockedByGroupAdminTalking ->
                                                    "ADMIN SPEAKING · MIC YIELDED"
                                                isThisThreadVttFinalizing ->
                                                    "SENDING VOICE-TO-TEXT…"
                                                isThisThreadTransmitting && isVttOnlyPttMode ->
                                                    if (!isSpeechRecognizerReady) {
                                                        "STARTING MIC… SPEAK NOW"
                                                    } else {
                                                        "LISTENING (${pttElapsedSec}s) · TAP TO SEND"
                                                    }
                                                isThisThreadTransmitting && isGroupAdmin ->
                                                    "ADMIN PRIORITY MIC LIVE (${pttElapsedSec}s) · TALKING OVER GROUP"
                                                isThisThreadTransmitting ->
                                                    "LIVE (${pttElapsedSec}s/${pttMaxSec}s) · $otherName…"
                                                isMyPttVttOn ->
                                                    "TAP OR HOLD · VOICE-TO-TEXT ONLY"
                                                forceVttBecausePeerMuted ->
                                                    "TAP OR HOLD · PEER MUTED (VOICE-TO-TEXT)"
                                                !hasOtherLiveListener ->
                                                    "HOLD TO TALK · Waiting for $otherName PTT"
                                                isInCall && isMicActive ->
                                                    "LIVE AUDIO STREAMING to $otherName…"
                                                isGroupAdmin ->
                                                    "HOLD TO TALK OVER GROUP (ADMIN PRIORITY MIC)"
                                                !thisThreadRemoteSpeaker.isNullOrBlank() ->
                                                    "$thisThreadRemoteSpeaker is streaming live audio…"
                                                isThisThreadLivePttConnecting ->
                                                    "Connecting live Push-to-Talk channel…"
                                                isThisThreadLivePttConnected ->
                                                    if (isAnyThreadVttActive) {
                                                        "HOLD TO TALK + TEXT (${myMaxPttSeconds}s) · $otherName"
                                                    } else {
                                                        "HOLD TO TALK (${myMaxPttSeconds}s ${if (myMaxPttSeconds >= 60) "PRO" else "FREE"}) · $otherName"
                                                    }
                                                else ->
                                                    "HOLD TO STREAM (${myMaxPttSeconds}s ${if (myMaxPttSeconds >= 60) "PRO" else "FREE"}) · $otherName"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = pttForegroundColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isMyPttVttOn && hasSystemSpeechPrompt && !blockedByGroupAdminTalking) {
                                    Surface(
                                        onClick = {
                                            if (isThisThreadTransmitting) {
                                                LivePttSessionManager.cancelPttSpeechCapture()
                                            }
                                            onLaunchSystemVoiceToTextPrompt()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .size(52.dp)
                                            .testTag("dm_ptt_system_mic_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Mic,
                                                contentDescription = "Open device voice-to-text mic",
                                                tint = SnapBlue,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun DmCompactLiveCallBar(
    otherName: String,
    otherColorHex: String,
    otherPhotoBase64: String,
    isConnectingCall: Boolean,
    isCamActive: Boolean,
    isMicActive: Boolean,
    isListenOnlyVoiceCall: Boolean,
    onAudioRouteSwitched: (String) -> Unit,
    onToggleMic: () -> Unit,
    onToggleCam: () -> Unit,
    onEndCall: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VoxTheme.colors.activePillStart,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isMicActive || isListenOnlyVoiceCall) SafetyEmerald else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("dm_live_call_stage")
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                SpeakingAvatarCircle(
                    displayName = otherName,
                    colorHex = otherColorHex,
                    speakingLevel = if (isMicActive) 0.7f else 0.1f,
                    micActive = isMicActive,
                    size = 38.dp,
                    photoBase64 = otherPhotoBase64
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when {
                                isConnectingCall -> "Connecting private call…"
                                isCamActive && isMicActive -> "Video & Voice Call · $otherName"
                                isCamActive -> "Live Video · $otherName"
                                else -> "Voice Call · $otherName"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (com.example.media.UsageQuotaManager.hasHdMediaPriority()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ModAmber.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.8f)),
                                modifier = Modifier.testTag("dm_call_hd_priority_badge")
                            ) {
                                Text(
                                    text = "HD",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ModAmber,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = when {
                            isCamActive && isMicActive -> "Camera & Mic LIVE · Tap your name on Live Stage to preview"
                            isCamActive -> "Camera LIVE · Tap your name on Live Stage to preview"
                            isMicActive -> "Full Voice Call · Microphone LIVE"
                            isListenOnlyVoiceCall -> "Listen-only · Tap mic to transmit your audio"
                            else -> "Mic muted"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCamActive || isMicActive || isListenOnlyVoiceCall) SafetyEmerald else Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AudioOutputSwitcherButton(
                    testTag = "dm_stage_audio_output_toggle",
                    isAudioSessionActive = true,
                    onDarkSurface = true,
                    circleSize = 38.dp,
                    touchWidth = 44.dp,
                    iconSize = 19.dp,
                    onRouteSwitched = { route -> onAudioRouteSwitched(route.label) }
                )

                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_stage_mic_toggle")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isMicActive) SafetyEmerald else Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isMicActive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = "Toggle mic",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleCam,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_stage_cam_toggle")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isCamActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCamActive) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                contentDescription = "Toggle video",
                                tint = if (isCamActive) MaterialTheme.colorScheme.onPrimary else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dm_stage_end_call")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LiveCoral,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End private call",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.DmUserListDrawerOverlay(
    visible: Boolean,
    thread: DirectThread?,
    messages: List<DirectMessage> = emptyList(),
    currentUserId: String,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    isAppStaff: Boolean,
    directoryByUid: Map<String, DirectoryEntry>,
    isLocalOnMic: Boolean,
    remoteSpeakingName: String?,
    activeVideoBroadcasterIds: Set<String>,
    viewingVideoUserIds: Set<String>,
    canManageGroup: Boolean,
    nowMillis: Long,
    onSelectUser: (String) -> Unit,
    onToggleViewVideo: (DmUserListMember) -> Unit,
    onLongPressUser: (DmUserListMember) -> Unit,
    onOpenGroupControls: () -> Unit,
    onRemoveMember: (String, String) -> Unit,
    onReportUser: (String, String) -> Unit,
    onClose: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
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
                    onClick = onClose
                )
                .testTag("dm_user_list_scrim")
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }),
        exit = slideOutHorizontally(targetOffsetX = { it }),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxSize()
    ) {
        if (thread != null) {
            val maxDmNameChars = remember(thread, directoryByUid, userProfile, currentUserId, isAppStaff) {
                val drawerIds = computeDmUserListMemberIds(
                    thread = thread,
                    directoryKeys = directoryByUid.keys,
                    currentUserId = currentUserId,
                    isMassVoxStaffList = thread.voxOfficial && isAppStaff
                )
                drawerIds.maxOfOrNull { uid ->
                    val isSelf = uid == currentUserId
                    val dir = directoryByUid[uid]
                    val name = when {
                        isSelf -> userProfile.effectiveDisplayName()
                            .ifBlank { thread.participantNamesById[uid].orEmpty().ifBlank { "You" } }
                        !dir?.effectiveDisplayName().isNullOrBlank() -> dir!!.effectiveDisplayName()
                        !thread.participantNamesById[uid].isNullOrBlank() ->
                            thread.participantNamesById[uid].orEmpty()
                        uid == thread.userAId -> thread.userAName.ifBlank { "Member" }
                        uid == thread.userBId -> thread.userBName.ifBlank { "Member" }
                        else -> "Member"
                    }
                    if (isSelf) "$name (You)".length else name.length
                } ?: 10
            }
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterEnd
            ) {
                val maxAllowed = (maxWidth * 0.92f).coerceAtLeast(220.dp)
                val groupReportExtra = if (thread.isGroup) 44 else 0
                val desiredDmDrawerWidth = (132 + groupReportExtra + (maxDmNameChars * 9.5f).toInt())
                    .dp
                    .coerceIn(220.dp, maxAllowed)
                var dmDrawerDragX by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(visible) {
                    if (visible) dmDrawerDragX = 0f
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
                        .width(desiredDmDrawerWidth)
                        .offset { IntOffset(dmDrawerDragX.roundToInt(), 0) }
                        .pointerInput(visible) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dmDrawerDragX > 72.dp.toPx()) {
                                        dmDrawerDragX = 0f
                                        onClose()
                                    } else {
                                        dmDrawerDragX = 0f
                                    }
                                },
                                onDragCancel = { dmDrawerDragX = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    dmDrawerDragX = (dmDrawerDragX + dragAmount).coerceAtLeast(0f)
                                }
                            )
                        }
                        .testTag("dm_user_list_right_drawer")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        DmUserListDrawerContent(
                            thread = thread,
                            messages = messages,
                            currentUserId = currentUserId,
                            myDisplayName = userProfile.effectiveDisplayName(),
                            myColorHex = userProfile.avatarColorHex,
                            myPhotoBase64 = userProfile.photoBase64,
                            myStaffTier = myStaffTier,
                            directoryByUid = directoryByUid,
                            isLocalOnMic = isLocalOnMic,
                            remoteSpeakingName = remoteSpeakingName,
                            activeVideoBroadcasterIds = activeVideoBroadcasterIds,
                            viewingVideoUserIds = viewingVideoUserIds,
                            canManageGroup = canManageGroup,
                            nowMillis = nowMillis,
                            onSelectUser = onSelectUser,
                            onToggleViewVideo = onToggleViewVideo,
                            onLongPressUser = onLongPressUser,
                            onOpenGroupControls = onOpenGroupControls,
                            onRemoveMember = if (thread.isGroupConversation()) onRemoveMember else null,
                            onReportUser = if (thread.isGroupConversation()) onReportUser else null,
                            onClose = onClose
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DmPttBroadcastVideoDialog(
    peerLabel: String,
    onEndPttAndBroadcast: () -> Unit,
    onKeepPttVideoOnly: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dm_ptt_video_broadcast_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = "Broadcast video while PTT Live is active",
                tint = ModAmber,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "End PTT Live to Broadcast?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "You're currently on PTT Live ($peerLabel). " +
                    "End PTT Live to broadcast video with voice audio, or keep PTT Live active and broadcast your video without audio in your video stream.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onEndPttAndBroadcast,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyEmerald,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_ptt_broadcast_end_ptt_button")
            ) {
                Text(
                    text = "End PTT & Broadcast",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepPttVideoOnly,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_ptt_broadcast_keep_ptt_button")
            ) {
                Text(
                    text = "Keep PTT (Video Only)",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun DmPttViewVideoDialog(
    peerLabel: String,
    targetName: String,
    onEndPttAndWatch: () -> Unit,
    onKeepPttAndWatch: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dm_ptt_view_video_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = "Watch video while PTT Live is active",
                tint = ModAmber,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "End PTT Live to Watch Video?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "You're currently on PTT Live ($peerLabel). " +
                    "Would you like to end PTT Live, or keep PTT Live active while watching $targetName's video? " +
                    "If you keep PTT active, you will still hear $targetName's video audio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onEndPttAndWatch,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyEmerald,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_ptt_view_end_ptt_button")
            ) {
                Text(
                    text = "End PTT",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepPttAndWatch,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_ptt_view_keep_ptt_button")
            ) {
                Text(
                    text = "Keep PTT & Watch",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun DmPreJoinVideoChoiceDialog(
    targetName: String,
    onJoinVideoOnly: () -> Unit,
    onJoinAudioOnly: () -> Unit,
    onJoinVideoAndAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dm_prejoin_video_choice_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = "Join video or audio",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Join $targetName's Live Stream?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$targetName started live video. Choose if you want to join Video, Audio, or both:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onJoinVideoOnly,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dm_prejoin_video_only_button")
                ) {
                    Text("Join Video (Audio Off)", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onJoinAudioOnly,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dm_prejoin_audio_only_button")
                ) {
                    Text("Join Audio Only", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onJoinVideoAndAudio,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dm_prejoin_video_and_audio_button")
                ) {
                    Text("Join Video & Audio", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_prejoin_cancel_button")
            ) {
                Text("Not Now")
            }
        }
    )
}

@Composable
private fun DmEditVoxMessageDialog(
    editMsg: DirectMessage,
    myStaffTier: StaffTier,
    myEffectiveName: String,
    onSave: (newText: String, newSenderName: String?, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var editDraft by remember(editMsg.id) { mutableStateOf(editMsg.text) }
    var isSavingVoxEdit by remember(editMsg.id) { mutableStateOf(false) }
    val isAdminMassMsg = myStaffTier == StaffTier.ADMIN &&
        (editMsg.senderName.equals("VOX", ignoreCase = true) || editMsg.senderName.startsWith("VOX ·"))
    var attachSenderOnEdit by remember(editMsg.id) {
        mutableStateOf(!editMsg.senderName.equals("VOX", ignoreCase = true))
    }

    AlertDialog(
        onDismissRequest = { if (!isSavingVoxEdit) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Edit Official VOX Message",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isAdminMassMsg) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Sender (tap to choose)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !attachSenderOnEdit,
                                onClick = { attachSenderOnEdit = false },
                                label = { Text("VOX", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("dm_vox_edit_sender_vox")
                            )
                            FilterChip(
                                selected = attachSenderOnEdit,
                                onClick = { attachSenderOnEdit = true },
                                label = { Text("VOX · $myEffectiveName", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("dm_vox_edit_sender_username")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it.take(DirectMessage.maxMessageLengthFor(myStaffTier)) },
                    label = { Text("Message") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_vox_edit_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isSavingVoxEdit = true
                    val newSender = if (isAdminMassMsg) {
                        if (attachSenderOnEdit) "VOX · $myEffectiveName".take(40) else "VOX"
                    } else {
                        null
                    }
                    onSave(editDraft, newSender) {
                        isSavingVoxEdit = false
                        onDismiss()
                    }
                },
                enabled = editDraft.trim().isNotEmpty() && !isSavingVoxEdit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("dm_vox_confirm_edit_button")
            ) {
                Text(if (isSavingVoxEdit) "Saving…" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSavingVoxEdit
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DmEditOwnMessageDialog(
    editMsg: DirectMessage,
    myStaffTier: StaffTier,
    onSave: (newText: String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var editDraft by remember(editMsg.id) { mutableStateOf(editMsg.text) }
    var isSavingOwnEdit by remember(editMsg.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSavingOwnEdit) onDismiss() },
        modifier = Modifier.testTag("dm_edit_own_message_dialog"),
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
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            OutlinedTextField(
                value = editDraft,
                onValueChange = { editDraft = it.take(DirectMessage.maxMessageLengthFor(myStaffTier)) },
                label = { Text("Message") },
                minLines = 2,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_edit_own_message_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    isSavingOwnEdit = true
                    onSave(editDraft) {
                        isSavingOwnEdit = false
                        onDismiss()
                    }
                },
                enabled = editDraft.trim().isNotEmpty() &&
                    editDraft.trim() != editMsg.text.trim() &&
                    !isSavingOwnEdit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("dm_confirm_edit_own_message_button")
            ) {
                Text(if (isSavingOwnEdit) "Saving…" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSavingOwnEdit
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DmDeleteVoxMessageDialog(
    onConfirmDelete: (onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var isDeletingVoxMsg by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!isDeletingVoxMsg) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = null,
                tint = LiveCoral
            )
        },
        title = {
            Text(
                text = "Remove Message?",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Text(
                text = "This removes the message from every user's Official VOX inbox.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    isDeletingVoxMsg = true
                    onConfirmDelete {
                        isDeletingVoxMsg = false
                        onDismiss()
                    }
                },
                enabled = !isDeletingVoxMsg,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveCoral,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("dm_vox_confirm_delete_button")
            ) {
                Text(if (isDeletingVoxMsg) "Removing…" else "Remove")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeletingVoxMsg
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DmReportMessageDialog(
    reportingMsg: DirectMessage,
    currentUserId: String,
    onSubmit: (ReportCategory, String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember(reportingMsg.id) { mutableStateOf(ReportCategory.HARASSMENT) }
    var reportDetails by remember(reportingMsg.id) { mutableStateOf("") }
    var isSubmittingReport by remember(reportingMsg.id) { mutableStateOf(false) }

    com.example.ui.components.VoxCompactDialog(
        onDismissRequest = { if (!isSubmittingReport) onDismiss() },
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral
    ) {
        com.example.ui.components.VoxCompactDialogHeader(
            title = "Report Message",
            subtitle = if (reportingMsg.isNameHiddenFor(currentUserId)) {
                "Hidden-name group message"
            } else {
                "From ${reportingMsg.senderName}"
            },
            icon = Icons.Rounded.Flag,
            accentColor = LiveCoral,
            onDismiss = { if (!isSubmittingReport) onDismiss() }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            com.example.ui.components.ReportCategoryCompactGrid(
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                testTagPrefix = "dm_report_category"
            )
            OutlinedTextField(
                value = reportDetails,
                onValueChange = { reportDetails = it.take(300) },
                label = { Text("Details (optional)", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("Brief note…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 2,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_report_details_input")
            )
        }

        com.example.ui.components.VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = { if (!isSubmittingReport) onDismiss() },
            confirmLabel = if (isSubmittingReport) "Sending…" else "Submit",
            confirmEnabled = !isSubmittingReport,
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "dm_submit_report_button",
            onConfirm = {
                isSubmittingReport = true
                onSubmit(selectedCategory, reportDetails) {
                    isSubmittingReport = false
                    onDismiss()
                }
            }
        )
    }
}

@Composable
private fun DmReportUserPickerDialog(
    thread: DirectThread,
    currentUserId: String,
    directoryByUid: Map<String, DirectoryEntry>,
    onPickUser: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val otherMembers = remember(thread.participantIds, thread.participantNamesById, directoryByUid) {
        thread.participantIds
            .filter { it.isNotBlank() && it != currentUserId }
            .distinct()
            .map { uid ->
                val display = directoryByUid[uid]?.effectiveDisplayName()?.takeIf { it.isNotBlank() }
                    ?: thread.participantNamesById[uid]?.takeIf { it.isNotBlank() }
                    ?: "Member"
                uid to display
            }
    }
    var searchQuery by remember { mutableStateOf("") }
    val filteredMembers = remember(otherMembers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) otherMembers
        else otherMembers.filter { (_, name) -> name.contains(q, ignoreCase = true) }
    }

    com.example.ui.components.VoxCompactDialog(
        onDismissRequest = onDismiss,
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral
    ) {
        com.example.ui.components.VoxCompactDialogHeader(
            title = "Report Group Member",
            subtitle = "Tap a member to report to Staff",
            icon = Icons.Rounded.Flag,
            accentColor = LiveCoral,
            onDismiss = onDismiss
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            if (otherMembers.size > 4) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(40) },
                    placeholder = { Text("Filter members…", style = MaterialTheme.typography.bodySmall) },
                    textStyle = MaterialTheme.typography.bodySmall,
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (filteredMembers.isEmpty()) {
                Text(
                    text = if (otherMembers.isEmpty()) "No other members in this group." else "No matching members.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    filteredMembers.forEach { (uid, name) ->
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onPickUser(uid, name) }
                                .testTag("pick_report_group_member_$uid")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = "Report $name",
                                    tint = LiveCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        com.example.ui.components.VoxCompactDialogFooter(
            dismissLabel = null,
            confirmLabel = "Close",
            onConfirm = onDismiss
        )
    }
}

@Composable
private fun DmReportUserDialog(
    targetUid: String,
    targetName: String,
    onSubmit: (ReportCategory, String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember(targetUid) { mutableStateOf(ReportCategory.HARASSMENT) }
    var reportDetails by remember(targetUid) { mutableStateOf("") }
    var isSubmittingUserReport by remember(targetUid) { mutableStateOf(false) }

    com.example.ui.components.VoxCompactDialog(
        onDismissRequest = { if (!isSubmittingUserReport) onDismiss() },
        maxWidth = 312.dp,
        widthFraction = 0.84f,
        accentBorderColor = LiveCoral
    ) {
        com.example.ui.components.VoxCompactDialogHeader(
            title = "Report $targetName",
            subtitle = "Notifies Staff & unlocks Group DM review",
            icon = Icons.Rounded.Flag,
            accentColor = LiveCoral,
            onDismiss = { if (!isSubmittingUserReport) onDismiss() }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            com.example.ui.components.ReportCategoryCompactGrid(
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                testTagPrefix = "dm_report_user_category"
            )
            OutlinedTextField(
                value = reportDetails,
                onValueChange = { reportDetails = it.take(300) },
                label = { Text("Details (optional)", style = MaterialTheme.typography.labelSmall) },
                placeholder = { Text("What happened in this Group DM…", style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 1,
                maxLines = 2,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_report_user_details_input")
            )
        }

        com.example.ui.components.VoxCompactDialogFooter(
            dismissLabel = "Cancel",
            onDismiss = { if (!isSubmittingUserReport) onDismiss() },
            confirmLabel = if (isSubmittingUserReport) "Sending…" else "Submit",
            confirmEnabled = !isSubmittingUserReport,
            confirmContainerColor = LiveCoral,
            confirmContentColor = Color.White,
            confirmTestTag = "dm_submit_user_report_button",
            onConfirm = {
                isSubmittingUserReport = true
                onSubmit(selectedCategory, reportDetails) {
                    isSubmittingUserReport = false
                    onDismiss()
                }
            }
        )
    }
}

@Composable
private fun DmVideoAudioConsentDialog(
    broadcasterName: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        modifier = Modifier.testTag("dm_video_audio_consent_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Transmit voice audio",
                tint = SafetyEmerald,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Transmit Your Audio?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "You are connected to $broadcasterName's live audio and can hear them now. Would you like to transmit your audio for a full voice call, or stay listen-only?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyEmerald,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_video_audio_accept_button")
            ) {
                Text(
                    text = "Transmit Audio",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDecline,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_video_audio_reject_button")
            ) {
                Text("Listen Only")
            }
        }
    )
}

@Composable
private fun DmPeerAudioJoinPromptDialog(
    peerName: String,
    isBroadcasterSide: Boolean,
    onAcceptAudioAndMic: () -> Unit,
    onListenOnly: () -> Unit,
    onKeepOff: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onKeepOff,
        modifier = Modifier.testTag("dm_peer_audio_join_prompt_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Join audio on live video",
                tint = SafetyEmerald,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isBroadcasterSide) {
                    "$peerName Joined With Audio"
                } else {
                    "$peerName Turned On Audio"
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isBroadcasterSide) {
                        "$peerName chose to join Audio on your live video. Do you want to enable audio too, listen only, or keep audio off?"
                    } else {
                        "$peerName turned on live audio during video. Choose if you want to talk + listen, listen only, or keep audio off:"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onAcceptAudioAndMic,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dm_peer_audio_join_accept_button")
                ) {
                    Text("Turn On Audio & Mic", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onListenOnly,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dm_peer_audio_join_listen_button")
                ) {
                    Text("Listen Only (Audio On)", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onKeepOff,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dm_peer_audio_join_keep_off_button")
            ) {
                Text("Keep Audio Off")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DmAddPersonBottomSheet(
    thread: DirectThread,
    isGroup: Boolean,
    currentUserId: String,
    userProfile: UserProfile,
    myStaffTier: StaffTier,
    isAppStaff: Boolean,
    directoryEntries: List<DirectoryEntry>,
    allDirectThreads: List<DirectThread>,
    onAddUser: (DirectoryEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val currentMemberIds = remember(thread.participantIds) { thread.participantIds.toSet() }
    val viewerIsAdult18Plus = userProfile.isAdultViewer18Plus()
    val candidates = remember(directoryEntries, currentMemberIds, viewerIsAdult18Plus, isAppStaff) {
        directoryEntries.filter {
            it.userId !in currentMemberIds &&
                it.isVisibleToViewer(
                    viewerIsAdult18Plus = viewerIsAdult18Plus,
                    viewerIsStaff = isAppStaff
                )
        }
    }
    val groupOwnerUid = if (isGroup) thread.effectiveGroupAdminId() else currentUserId
    val ownerIsStaff = remember(groupOwnerUid, myStaffTier, directoryEntries) {
        if (groupOwnerUid == currentUserId) {
            myStaffTier.isStaff()
        } else {
            directoryEntries.firstOrNull { it.userId == groupOwnerUid }?.tierEnum()?.isStaff() == true
        }
    }
    val ownerTier = remember(groupOwnerUid, userProfile, myStaffTier, directoryEntries) {
        if (groupOwnerUid == currentUserId) {
            userProfile.effectiveProTier(myStaffTier)
        } else {
            directoryEntries.firstOrNull { it.userId == groupOwnerUid }?.effectiveProTier() ?: ProTier.FREE
        }
    }
    val primaryCap = if (ownerIsStaff) DirectThread.MAX_GROUP_MEMBERS else ownerTier.maxGroupDmMembers
    val secondaryCap = if (ownerIsStaff) DirectThread.MAX_GROUP_MEMBERS else ownerTier.secondaryGroupDmMembers
    val hasOtherLargeGroupDm = remember(allDirectThreads, thread.id, groupOwnerUid, secondaryCap, primaryCap, ownerIsStaff) {
        if (ownerIsStaff || primaryCap <= secondaryCap) {
            false
        } else {
            allDirectThreads.any { other ->
                other.id != thread.id &&
                    other.isGroup &&
                    other.companyOwnerId.isBlank() &&
                    !other.groupDisabled &&
                    other.effectiveGroupAdminId() == groupOwnerUid &&
                    other.participantIds.size > secondaryCap
            }
        }
    }
    val maxGroupMembers = if (hasOtherLargeGroupDm) secondaryCap else primaryCap
    val isAtMemberCap = thread.participantIds.size >= maxGroupMembers
    val upgradeMessage = when {
        thread.participantIds.size >= DirectThread.MAX_GROUP_MEMBERS ->
            "This Group DM has reached the maximum limit of ${DirectThread.MAX_GROUP_MEMBERS} users."
        hasOtherLargeGroupDm && ownerTier == ProTier.PRO ->
            "VOX Pro allows only 1 Group DM with up to ${DirectThread.PRO_MAX_GROUP_MEMBERS} users. Any other Group DM is limited to ${DirectThread.PRO_SECONDARY_GROUP_MEMBERS} users. Upgrade to VIP Pro (\$15.99/mo) for 1 Group DM up to ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users (other Group DMs max ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS})."
        hasOtherLargeGroupDm && ownerTier == ProTier.VIP_PRO ->
            "VIP Pro allows only 1 Group DM with up to ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users. Any other Group DM is limited to ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS} users."
        ownerTier == ProTier.FREE ->
            "Free Group DMs max out at ${DirectThread.FREE_MAX_GROUP_MEMBERS} users. Upgrade to VOX Pro (\$7.99/mo) for 1 Group DM up to ${DirectThread.PRO_MAX_GROUP_MEMBERS} users (other Group DMs max ${DirectThread.PRO_SECONDARY_GROUP_MEMBERS})."
        ownerTier == ProTier.PRO ->
            "VOX Pro Group DMs max out at ${DirectThread.PRO_MAX_GROUP_MEMBERS} users (1 large group; others max ${DirectThread.PRO_SECONDARY_GROUP_MEMBERS}). Upgrade to VIP Pro (\$15.99/mo) for 1 Group DM up to ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users (others max ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS})."
        ownerTier == ProTier.VIP_PRO ->
            "VIP Pro Group DMs max out at ${DirectThread.VIP_PRO_MAX_GROUP_MEMBERS} users (1 large group; other Group DMs max ${DirectThread.VIP_PRO_SECONDARY_GROUP_MEMBERS})."
        else ->
            "This Group DM has reached the maximum limit of ${DirectThread.MAX_GROUP_MEMBERS} users."
    }
    var pickerQuery by remember { mutableStateOf("") }
    val filteredCandidates = remember(candidates, pickerQuery) {
        val q = pickerQuery.trim()
        if (q.isEmpty()) candidates
        else candidates.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                (it.tierEnum() != StaffTier.ADMIN && it.handle.contains(q, ignoreCase = true))
        }
    }

    val vox = com.example.ui.theme.VoxTheme.colors
    val popup = com.example.ui.theme.VoxTheme.popupStyle
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = popup.sheetShape,
        containerColor = popup.surfaceColor(vox)
    ) {
        com.example.ui.components.VoxLayoutTopAccentStrip()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isGroup) "Add Person to Group Chat" else "Add Person to DM",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = if (isGroup) {
                    "Members (${thread.participantIds.size}/$maxGroupMembers · ${ownerTier.label}): ${thread.memberNamesSummary()}"
                } else {
                    "Pick someone to add directly to this DM (Free max 5; VOX Pro: 1 group up to 10, others 5; VIP Pro: 1 group up to 20, others 10)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isAtMemberCap) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ModAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ModAmber.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_group_capacity_limit_banner")
                ) {
                    Text(
                        text = upgradeMessage,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = pickerQuery,
                onValueChange = { pickerQuery = it.take(40) },
                placeholder = { Text("Search people to add…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dm_add_person_search")
            )

            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredCandidates.isEmpty()) {
                    item(key = "no_candidates") {
                        Text(
                            text = "No other users available to add right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                } else {
                    items(filteredCandidates, key = { "add_cand_${it.userId}" }) { candidate ->
                        val candTier = candidate.tierEnum()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = if (isAtMemberCap) 0.25f else 0.5f
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isAtMemberCap) {
                                    onAddUser(candidate)
                                }
                                .testTag("dm_add_candidate_${candidate.userId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeakingAvatarCircle(
                                    displayName = candidate.displayName,
                                    colorHex = candidate.avatarColorHex,
                                    speakingLevel = 0f,
                                    micActive = false,
                                    size = 42.dp,
                                    photoBase64 = candidate.photoBase64
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = candidate.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = usernameColor(candTier, isPro = candidate.isProActive(), userId = candidate.userId)
                                        )
                                        StaffTierBadge(tier = candTier)
                                    }
                                    if (candTier != StaffTier.ADMIN) {
                                        Text(
                                            text = "@${candidate.handle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.GroupAdd,
                                    contentDescription = "Add ${candidate.displayName}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DmQuickEmojiPickerDialog(
    onSelectEmoji: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 340.dp)
                .testTag("dm_quick_emoji_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Quick Emojis",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap any emoji to send it right away",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("dm_quick_emoji_picker_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close emoji picker",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DirectMessage.ALLOWED_REACTIONS.forEachIndexed { idx, emoji ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onSelectEmoji(emoji) }
                                .testTag("dm_quick_emoji_send_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DmMessageOptionsDialog(
    targetMsg: DirectMessage,
    currentUserId: String,
    myEffectiveName: String,
    myStaffTier: StaffTier,
    isVoxOfficial: Boolean,
    amIKicked: Boolean,
    isBlockedThread: Boolean,
    pinnedMessageIds: Set<String>,
    onToggleReaction: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onEditVox: () -> Unit,
    onDeleteVox: () -> Unit,
    onPinToggle: (Boolean) -> Unit,
    onEditOwn: () -> Unit,
    onDeleteOwn: () -> Unit,
    onDeleteForMe: () -> Unit,
    onReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val shareableText = when {
        targetMsg.isViewOnceSnap() -> "View-once snap from ${targetMsg.senderName}"
        targetMsg.isQuickVideo() -> "Video (${targetMsg.audioDurationSec.coerceIn(1L, 15L)}s) from ${targetMsg.senderName}"
        targetMsg.text.isNotBlank() -> targetMsg.text.trim()
        targetMsg.hasVoiceNote() -> "Voice clip (${formatVoiceDuration(targetMsg.audioDurationSec)}) from ${targetMsg.senderName}"
        targetMsg.imageBase64.isNotBlank() -> "Photo message from ${targetMsg.senderName}"
        else -> "Private message"
    }
    val previewText = shareableText.take(100)
    val isOwnMessage = targetMsg.senderId == currentUserId
    val isPinnedTarget = pinnedMessageIds.contains(targetMsg.id)
    val isAtPinLimit = !isPinnedTarget && pinnedMessageIds.size >= DirectThread.MAX_PINNED_MESSAGES
    val myTargetReaction = targetMsg.myReaction(currentUserId)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EnableVolumeDownPttInDialog()
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .widthIn(max = 264.dp)
                .testTag("dm_message_options_dialog")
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
                        text = "${targetMsg.senderName}: \"$previewText\"",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 2.dp, end = 4.dp)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dm_message_options_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close message options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                var showAllOptionsEmojis by remember(targetMsg.id) { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dm_options_quick_react_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DirectMessage.QUICK_REACTIONS.forEachIndexed { idx, emoji ->
                        val isSelected = myTargetReaction == emoji
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(emoji)
                                    onDismiss()
                                }
                                .testTag("dm_options_react_emoji_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 15.sp)
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (showAllOptionsEmojis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { showAllOptionsEmojis = !showAllOptionsEmojis }
                            .testTag("dm_options_react_more_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showAllOptionsEmojis) Icons.Rounded.Close else Icons.Rounded.Add,
                                contentDescription = if (showAllOptionsEmojis) "Hide more emojis" else "More reaction emojis",
                                tint = if (showAllOptionsEmojis) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (showAllOptionsEmojis) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("dm_options_all_emojis_grid"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DirectMessage.ALLOWED_REACTIONS.forEachIndexed { idx, emoji ->
                            val isSelected = myTargetReaction == emoji
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onToggleReaction(emoji)
                                        onDismiss()
                                    }
                                    .testTag("dm_options_all_emoji_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = emoji, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            onCopy(shareableText)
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
                            .testTag("dm_copy_message_button")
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
                            onDismiss()
                            onShare(shareableText)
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
                            .testTag("dm_share_message_button")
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

                if (isVoxOfficial) {
                    val canEditOrDeleteVoxMsg = myStaffTier == StaffTier.ADMIN ||
                        (myStaffTier == StaffTier.SUPPORT &&
                            targetMsg.senderId == currentUserId &&
                            targetMsg.senderTierEnum() != StaffTier.ADMIN)
                    if (canEditOrDeleteVoxMsg) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onEditVox()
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
                                    .testTag("dm_vox_edit_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit message",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onDeleteVox()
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
                                    .testTag("dm_vox_delete_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete message",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Delete",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    } else if (myStaffTier == StaffTier.SUPPORT && targetMsg.senderTierEnum() == StaffTier.ADMIN) {
                        Text(
                            text = "Admin messages cannot be edited or removed by Support Staff.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val canPin = !amIKicked && !isBlockedThread
                    val canEditOwnText = isOwnMessage && targetMsg.messageType == DirectMessage.TYPE_TEXT
                    if (canPin || canEditOwnText) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (canPin) {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onPinToggle(isPinnedTarget)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAtPinLimit) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        },
                                        contentColor = if (isAtPinLimit) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dm_pin_message_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = if (isPinnedTarget) "Unpin message" else "Pin message",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = when {
                                            isPinnedTarget -> "Unpin"
                                            isAtPinLimit -> "Max ${DirectThread.MAX_PINNED_MESSAGES}"
                                            pinnedMessageIds.isNotEmpty() -> "Pin (${pinnedMessageIds.size}/${DirectThread.MAX_PINNED_MESSAGES})"
                                            else -> "Pin"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (canEditOwnText) {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onEditOwn()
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
                                        .testTag("dm_edit_own_message_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit message",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isOwnMessage) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onDeleteOwn()
                                },
                                enabled = !isPinnedTarget,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LiveCoral.copy(alpha = 0.14f),
                                    contentColor = LiveCoral,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dm_delete_own_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = if (isPinnedTarget) "Unpin message before deleting" else "Delete own message",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isPinnedTarget) "Unpin 1st" else "Delete",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onReport()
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
                                    .testTag("dm_report_own_message_button")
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
                        } else {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onDeleteForMe()
                                },
                                enabled = !isPinnedTarget,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dm_delete_message_for_me_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = if (isPinnedTarget) "Unpin message before deleting" else "Delete message on your end",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isPinnedTarget) "Unpin 1st" else "Hide",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onReport()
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
                                    .testTag("dm_report_message_button")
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
                }
            }
        }
    }
}

/**
 * Snapchat-signature vertical bar chat block supporting text, voice notes, and snapped pictures.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SnapChatMessageBlock(
    message: DirectMessage,
    currentUserId: String,
    isMe: Boolean,
    isVoxOfficial: Boolean = false,
    isPinned: Boolean = false,
    isGroupedWithPrev: Boolean = false,
    isGroupedWithNext: Boolean = false,
    senderPhotoBase64: String = "",
    senderAvatarColorHex: String = "#0088FF",
    nowMs: Long,
    showReadReceipt: Boolean,
    isReadByOther: Boolean,
    showReadTimeLabel: Boolean,
    otherReadMillis: Long,
    isPlayingVoice: Boolean,
    voicePlaybackProgress: Float,
    isUnheardVoiceClip: Boolean = false,
    onToggleVoicePlay: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenViewOnceSnap: () -> Unit = {},
    onOpenQuickVideo: () -> Unit = {},
    onLongPressPhoto: () -> Unit = {},
    onTapSenderAvatar: (() -> Unit)? = null,
    isReactStripOpen: Boolean = false,
    onSingleTapMessage: () -> Unit = {},
    onDismissReactStrip: () -> Unit = {},
    onLongPressMessage: () -> Unit,
    onToggleReaction: (String) -> Unit,
    onQuickReply: (() -> Unit)? = null,
    onLongPressReaction: (emoji: String, userIds: List<String>) -> Unit = { _, _ -> },
    onTapVideoBroadcastNotice: ((broadcasterUid: String, broadcasterName: String) -> Unit)? = null,
    onMissedCallCallBack: (() -> Unit)? = null,
    onMissedCallVoiceToText: (() -> Unit)? = null,
    onPingReplyGoAhead: (() -> Unit)? = null,
    onPingReplyBusy: (() -> Unit)? = null
) {
    if (message.isPingKnock()) {
        com.example.ui.components.PingKnockMessageCard(
            message = message,
            currentUserId = currentUserId,
            canQuickReply = onPingReplyGoAhead != null && onPingReplyBusy != null,
            onReplyGoAhead = onPingReplyGoAhead,
            onReplyBusy = onPingReplyBusy
        )
        return
    }

    if (message.isPriorityChirp()) {
        com.example.ui.components.PriorityChirpMessageCard(
            message = message,
            currentUserId = currentUserId,
            onToggleReaction = onToggleReaction,
            onQuickReply = onQuickReply
        )
        return
    }

    if (message.isGroupUrgentAlert()) {
        com.example.ui.components.GroupUrgentAlertMessageCard(message = message)
        return
    }

    // Centered system banners for Screenshot alerts, Missed voice calls, Live Video notices, PTT disconnect, Enter/Exit presence, Group mod & Support handoffs
    if (message.isSystemNotice()) {
        val isScreenshot = message.isScreenshotNotice()
        val lowerText = message.text.lowercase()
        val isMissedVoiceCall = lowerText.contains("missed voice call")
        val isVideoBroadcastNotice = lowerText.contains("broadcasting live video") ||
            lowerText.contains("started live video")
        val isVideoStoppedNotice = lowerText.contains("stopped live video")
        val isVideoViewingNotice = lowerText.contains("is viewing") && lowerText.contains("live video")
        val isPttDisconnect = lowerText.contains("disconnected from push-to-talk")
        val isEntered = lowerText.endsWith("entered the chat")
        val isExited = lowerText.endsWith("exited the chat") || lowerText.endsWith("left the chat")
        val isRemovedNotice = lowerText.contains("was removed from the dm") ||
            lowerText.contains("was removed from this dm") ||
            lowerText.contains("was removed from the group")
        val isModNotice = isRemovedNotice ||
            lowerText.contains("was bounced") ||
            lowerText.contains("was banned") ||
            lowerText.contains("was unbanned") ||
            lowerText.contains("was muted") ||
            lowerText.contains("was unmuted") ||
            lowerText.contains("bounce was removed")
        val accent = when {
            isMissedVoiceCall -> LiveCoral
            isScreenshot -> LiveCoral
            isVideoBroadcastNotice -> LiveCoral
            isVideoStoppedNotice -> MaterialTheme.colorScheme.onSurfaceVariant
            isVideoViewingNotice -> VoiceCyan
            isPttDisconnect -> ModAmber
            isEntered -> SafetyEmerald
            isExited -> MaterialTheme.colorScheme.onSurfaceVariant
            isRemovedNotice -> LiveCoral
            isModNotice -> if (lowerText.contains("banned") || lowerText.contains("bounced")) LiveCoral else ModAmber
            else -> MaterialTheme.colorScheme.primary
        }
        val noticeIcon = when {
            isMissedVoiceCall -> Icons.Rounded.PhoneMissed
            isScreenshot -> Icons.Rounded.Screenshot
            isVideoBroadcastNotice -> Icons.Rounded.Videocam
            isVideoStoppedNotice -> Icons.Rounded.VideocamOff
            isVideoViewingNotice -> Icons.Rounded.Visibility
            isPttDisconnect -> Icons.Rounded.RecordVoiceOver
            isEntered -> Icons.AutoMirrored.Rounded.Login
            isExited -> Icons.AutoMirrored.Rounded.Logout
            isRemovedNotice -> Icons.Rounded.PersonRemove
            isModNotice -> Icons.Rounded.Gavel
            else -> Icons.Rounded.SupportAgent
        }
        val noticeDesc = when {
            isMissedVoiceCall -> "Missed voice call"
            isScreenshot -> "Screenshot taken"
            isVideoBroadcastNotice -> "Live video broadcast started"
            isVideoStoppedNotice -> "Live video broadcast stopped"
            isVideoViewingNotice -> "Live video viewer notification"
            isPttDisconnect -> "Push-to-Talk disconnected"
            isEntered -> "Entered chat"
            isExited -> "Exited chat"
            isRemovedNotice -> "Member removed from DM"
            isModNotice -> "Chat moderation notice"
            else -> "Support handoff"
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val pillTextColor = if (com.example.ui.theme.VoxTheme.colors.isDark) {
                accent
            } else {
                androidx.compose.ui.graphics.lerp(accent, MaterialTheme.colorScheme.onSurface, 0.22f)
            }
            Surface(
                shape = RoundedCornerShape(if (isMissedVoiceCall) 18.dp else 999.dp),
                color = accent.copy(alpha = if (com.example.ui.theme.VoxTheme.colors.isDark) 0.18f else 0.14f),
                border = BorderStroke(0.75.dp, accent.copy(alpha = 0.22f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(if (isMissedVoiceCall) 18.dp else 999.dp))
                    .then(
                        if (isVideoBroadcastNotice && onTapVideoBroadcastNotice != null && message.senderId.isNotBlank()) {
                            Modifier.clickable {
                                onTapVideoBroadcastNotice(message.senderId, message.senderName.ifBlank { "Member" })
                            }
                        } else {
                            Modifier
                        }
                    )
                    .testTag(
                        when {
                            isMissedVoiceCall -> "dm_missed_voice_call_notice_${message.id}"
                            isScreenshot -> "dm_screenshot_notice_${message.id}"
                            isVideoBroadcastNotice -> "dm_video_broadcast_notice_${message.id}"
                            isVideoViewingNotice -> "dm_video_viewing_notice_${message.id}"
                            isPttDisconnect -> "dm_ptt_disconnect_notice_${message.id}"
                            isEntered || isExited -> "dm_presence_notice_${message.id}"
                            isModNotice -> "dm_mod_notice_${message.id}"
                            else -> "dm_support_handoff_notice_${message.id}"
                        }
                    )
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = 16.dp,
                        vertical = if (isMissedVoiceCall) 9.dp else 8.dp
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = noticeIcon,
                            contentDescription = noticeDesc,
                            tint = pillTextColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${message.text} · ${formatTimestampShort(message.createdAt)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = pillTextColor,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (isMissedVoiceCall && (onMissedCallCallBack != null || onMissedCallVoiceToText != null)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onMissedCallCallBack != null) {
                                Surface(
                                    onClick = onMissedCallCallBack,
                                    shape = RoundedCornerShape(999.dp),
                                    color = SafetyEmerald.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, SafetyEmerald.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .testTag("dm_missed_call_callback_${message.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Call Back",
                                            tint = SafetyEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Call Back",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = SafetyEmerald
                                        )
                                    }
                                }
                            }
                            if (onMissedCallVoiceToText != null) {
                                Surface(
                                    onClick = onMissedCallVoiceToText,
                                    shape = RoundedCornerShape(999.dp),
                                    color = VoiceCyan.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, VoiceCyan.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .testTag("dm_missed_call_vtt_${message.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RecordVoiceOver,
                                            contentDescription = "Send Voice-to-Text",
                                            tint = VoiceCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Send Voice-to-Text",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = VoiceCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val isHiddenForViewer = message.isNameHiddenFor(currentUserId)
    val tier = message.senderTierEnum()
    val accentBarColor = if (isHiddenForViewer) {
        MaterialTheme.colorScheme.outline
    } else {
        usernameColor(tier, userId = message.senderId)
    }
    val isViewOnceSnap = message.isViewOnceSnap()
    val isQuickVideo = message.isQuickVideo()
    val snapBitmap = if (isViewOnceSnap || isQuickVideo) null else rememberBase64ImageBitmap(message.imageBase64)
    val hasVoice = message.hasVoiceNote()
    val isStandaloneThumbsUp = message.isStandaloneThumbsUp()
    val groupedReactions = remember(message.reactionsByUserId) { message.groupedReactions() }
    val myReaction = message.myReaction(currentUserId)
    var revealGroupedTimestamp by remember(message.id) { mutableStateOf(false) }

    val bubbleColors = com.example.ui.components.rememberVoxChatBubbleColors()
    val alignOutgoing = isMe && !isVoxOfficial
    val showTail = !isGroupedWithNext || showReadReceipt || hasVoice || groupedReactions.isNotEmpty()
    val msgTimeShort = formatTimestampShort(message.createdAt)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (alignOutgoing) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(if (isGroupedWithPrev) 3.dp else 5.dp)
    ) {
        val isGiftReceived = isVoxOfficial && DirectThread.isGiftReceivedThreadId(message.threadId)
        val isOfficialAnonymousVox = isVoxOfficial && message.senderName.equals("VOX", ignoreCase = true)
        val liveSenderName = if (isVoxOfficial || message.senderId == DirectThread.VOX_OFFICIAL_SENDER_ID) {
            message.senderName
        } else {
            com.example.ui.components.resolveLiveDisplayName(message.senderId, message.senderName)
        }
        if (!isGroupedWithPrev) {
            if (alignOutgoing) {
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
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned message badge",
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
                    }
                    if (message.isDisappearing()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ModAmber.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = "Disappearing countdown",
                                    tint = ModAmber,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = message.remainingExpiryLabel(nowMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ModAmber
                                )
                            }
                        }
                    }
                    if (!isHiddenForViewer) {
                        StaffTierBadge(tier = tier, userId = message.senderId)
                    }
                    val meHeaderLabel = buildString {
                        append(if (message.hideSenderName) "ME · HIDDEN" else "ME")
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
                    if (message.edited) {
                        Text(
                            text = "· edited",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("dm_message_edited_badge_${message.id}")
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = if (onTapSenderAvatar != null && !isHiddenForViewer && !isOfficialAnonymousVox) {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onTapSenderAvatar)
                            .testTag("dm_msg_sender_avatar_${message.id}")
                    } else {
                        Modifier
                    }
                ) {
                    if (!isHiddenForViewer && !isOfficialAnonymousVox) {
                        SpeakingAvatarCircle(
                            displayName = liveSenderName.ifBlank { "Member" },
                            colorHex = senderAvatarColorHex,
                            speakingLevel = 0f,
                            micActive = false,
                            size = 28.dp,
                            photoBase64 = senderPhotoBase64,
                            userId = message.senderId
                        )
                    }
                    Text(
                        text = when {
                            isVoxOfficial -> {
                                val base = message.senderName.ifBlank { "VOX" }
                                if (isMe && !isOfficialAnonymousVox) "$base · You" else base
                            }
                            isHiddenForViewer -> "Hidden Member"
                            else -> liveSenderName.ifBlank { "Member" }
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = when {
                            isGiftReceived -> ModAmber
                            isOfficialAnonymousVox -> SnapBlue
                            else -> accentBarColor
                        },
                        modifier = Modifier.openReportUsernameBorder(
                            if (!isMe && !isHiddenForViewer && !isOfficialAnonymousVox) message.senderId else null
                        )
                    )
                    if (isVoxOfficial) {
                        if (isGiftReceived) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ModAmber.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "GIFT RELAY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ModAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (isOfficialAnonymousVox) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SnapBlue.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "OFFICIAL",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SnapBlue,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            StaffTierBadge(tier = tier, userId = message.senderId)
                        }
                    } else if (!isHiddenForViewer) {
                        StaffTierBadge(tier = tier, userId = message.senderId)
                    }
                    if (msgTimeShort.isNotBlank()) {
                        Text(
                            text = "· $msgTimeShort",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }
                    if (message.edited) {
                        Text(
                            text = "· edited",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("dm_message_edited_badge_${message.id}")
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
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned message badge",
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
                    }
                    if (message.isDisappearing()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ModAmber.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = "Disappearing countdown",
                                    tint = ModAmber,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = message.remainingExpiryLabel(nowMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ModAmber
                                )
                            }
                        }
                    }
                }
            }
        } else if (isPinned || message.isDisappearing() || message.edited || revealGroupedTimestamp) {
            Row(
                modifier = Modifier.padding(
                    start = if (alignOutgoing) 0.dp else 34.dp,
                    end = if (alignOutgoing) 8.dp else 0.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (revealGroupedTimestamp && msgTimeShort.isNotBlank()) {
                    Text(
                        text = msgTimeShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (message.edited) {
                    Text(
                        text = if (revealGroupedTimestamp) "· edited" else "edited",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("dm_message_edited_badge_${message.id}")
                    )
                }
                if (isPinned) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned message badge",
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
                if (message.isDisappearing()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ModAmber.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Disappearing countdown",
                                tint = ModAmber,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = message.remainingExpiryLabel(nowMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ModAmber
                            )
                        }
                    }
                }
            }
        }

        val showReactStripBelowBubble = (isVoxOfficial && !isGiftReceived) || snapBitmap != null

        // Compact Single-Tap Emoji React Strip Banner (above bubble for standard text/voice DMs)
        if (!showReactStripBelowBubble) {
            DmEmojiReactStrip(
                visible = isReactStripOpen,
                messageId = message.id,
                myReaction = myReaction,
                onToggleReaction = onToggleReaction,
                onDismissReactStrip = onDismissReactStrip,
                onQuickReply = onQuickReply,
                modifier = Modifier.padding(
                    start = if (alignOutgoing) 0.dp else 30.dp,
                    end = if (alignOutgoing) 6.dp else 0.dp,
                    bottom = 2.dp
                )
            )
        }

        var swipeReplyOffsetX by remember(message.id) { mutableFloatStateOf(0f) }
        val bubbleIndentStart = if (!alignOutgoing && !isHiddenForViewer && !isOfficialAnonymousVox) 28.dp else 0.dp
        val bubblePad = when {
            snapBitmap != null -> PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            isStandaloneThumbsUp -> PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            hasVoice -> PaddingValues(horizontal = 10.dp, vertical = 7.dp)
            else -> PaddingValues(horizontal = 16.dp, vertical = 11.dp)
        }
        val bubbleTextColor = if (alignOutgoing) bubbleColors.outgoingContent else bubbleColors.incomingContent
        val vttMicTint = if (alignOutgoing) bubbleColors.outgoingContent.copy(alpha = 0.92f) else VoiceCyan

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .padding(start = bubbleIndentStart)
                .widthIn(max = if (hasVoice && message.text.isBlank()) 248.dp else 312.dp)
                .offset { IntOffset(swipeReplyOffsetX.roundToInt(), 0) }
                .then(
                    if (onQuickReply != null) {
                        Modifier.pointerInput(message.id) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, dragAmount ->
                                    swipeReplyOffsetX = (swipeReplyOffsetX + dragAmount).coerceIn(0f, 56.dp.toPx())
                                },
                                onDragEnd = {
                                    if (swipeReplyOffsetX >= 42.dp.toPx()) {
                                        onQuickReply()
                                    }
                                    swipeReplyOffsetX = 0f
                                },
                                onDragCancel = { swipeReplyOffsetX = 0f }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            com.example.ui.components.VoxTailedChatBubble(
                isMine = alignOutgoing,
                showTail = showTail,
                isGroupedWithPrev = isGroupedWithPrev,
                isTransparent = isStandaloneThumbsUp,
                highlightBorderColor = if (isUnheardVoiceClip && hasVoice) LiveCoral.copy(alpha = 0.72f) else null,
                highlightContainerColor = if (isUnheardVoiceClip && hasVoice && !alignOutgoing) LiveCoral.copy(alpha = 0.10f) else null,
                bubbleColors = bubbleColors,
                contentPadding = bubblePad,
                onClick = {
                    onSingleTapMessage()
                    if (isGroupedWithPrev) {
                        revealGroupedTimestamp = !revealGroupedTimestamp
                    }
                },
                onLongClick = onLongPressMessage,
                modifier = Modifier.testTag("dm_message_bubble_${message.id}")
            ) {
                if (isViewOnceSnap) {
                    if (isMe) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, bubbleTextColor.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .widthIn(min = 190.dp, max = 250.dp)
                                .testTag("dm_view_once_sent_card_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = bubbleTextColor.copy(alpha = 0.18f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = bubbleTextColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "View-Once Snap Sent",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = bubbleTextColor
                                    )
                                    Text(
                                        text = "Deletes after they view it",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = bubbleTextColor.copy(alpha = 0.80f)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = onOpenViewOnceSnap,
                            shape = RoundedCornerShape(14.dp),
                            color = LiveCoral.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, LiveCoral.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .widthIn(min = 205.dp, max = 264.dp)
                                .testTag("dm_view_now_snap_button_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = LiveCoral,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoCamera,
                                            contentDescription = "Open view-once snap",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Photo Snap",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Deletes once viewed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = LiveCoral
                                ) {
                                    Text(
                                        text = "View Now",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (isQuickVideo) {
                    val durSec = message.audioDurationSec.coerceIn(1L, 15L)
                    if (isMe) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, bubbleTextColor.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .widthIn(min = 190.dp, max = 250.dp)
                                .testTag("dm_view_once_video_sent_card_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = bubbleTextColor.copy(alpha = 0.18f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = bubbleTextColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "View-Once Video Sent (0:%02d)".format(durSec),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = bubbleTextColor
                                    )
                                    Text(
                                        text = "Deletes after they view it",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = bubbleTextColor.copy(alpha = 0.80f)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = onOpenQuickVideo,
                            shape = RoundedCornerShape(14.dp),
                            color = LiveCoral.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, LiveCoral.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .widthIn(min = 205.dp, max = 264.dp)
                                .testTag("dm_view_now_video_button_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = LiveCoral,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = "Open view-once video",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Video · 0:%02d".format(durSec),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Deletes once viewed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = LiveCoral
                                ) {
                                    Text(
                                        text = "View Now",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (snapBitmap != null) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 196.dp)
                            .heightIn(min = 90.dp, max = 185.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .combinedClickable(
                                onClick = { onOpenPhoto(message.imageBase64) },
                                onLongClick = onLongPressPhoto
                            )
                            .testTag("dm_snap_image_${message.id}")
                    ) {
                        Image(
                            bitmap = snapBitmap,
                            contentDescription = "Snapped photo from ${message.senderName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (hasVoice) {
                    val isPttClip = message.text.contains("PTT clip", ignoreCase = true)
                    com.example.ui.components.VoxChatVoiceClipContent(
                        messageId = message.id,
                        title = if (isPttClip) "PTT Clip" else "Voice Clip",
                        timeLabel = msgTimeShort,
                        durationLabel = formatVoiceDuration(message.audioDurationSec),
                        isMine = alignOutgoing,
                        isPlaying = isPlayingVoice,
                        playbackProgress = voicePlaybackProgress,
                        isUnheard = isUnheardVoiceClip,
                        bubbleColors = bubbleColors,
                        playButtonTestTag = "dm_voice_play_${message.id}",
                        containerTestTag = "dm_voice_bubble_${message.id}",
                        unheardBadgeTestTag = "dm_voice_unheard_badge_${message.id}",
                        onTogglePlay = onToggleVoicePlay
                    )
                }
                if (isStandaloneThumbsUp) {
                    Text(
                        text = message.text.trim(),
                        fontSize = 36.sp
                    )
                } else if (!isViewOnceSnap && !isQuickVideo && message.text.isNotBlank()) {
                    val isVttPrefixed = message.text.startsWith("🎙️ ") || message.text.startsWith("🎙 ")
                    if (isVttPrefixed) {
                        val cleanVttBody = message.text
                            .removePrefix("🎙️ ")
                            .removePrefix("🎙 ")
                            .trimStart()
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = if (snapBitmap != null) Modifier.padding(horizontal = 4.dp) else Modifier
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice-to-Text message",
                                tint = vttMicTint,
                                modifier = Modifier
                                    .padding(top = 3.dp)
                                    .size(16.dp)
                                    .testTag("dm_vtt_mic_icon_${message.id}")
                            )
                            Text(
                                text = cleanVttBody,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.5.sp,
                                    lineHeight = 22.sp
                                ),
                                color = bubbleTextColor
                            )
                        }
                    } else {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                lineHeight = 22.sp
                            ),
                            color = bubbleTextColor,
                            modifier = if (snapBitmap != null) Modifier.padding(horizontal = 4.dp) else Modifier
                        )
                    }
                }
            }

            if (groupedReactions.isNotEmpty() || (isVoxOfficial && !isGiftReceived) || snapBitmap != null) {
                val reactionTriples = remember(groupedReactions, myReaction) {
                    groupedReactions.map { (emoji, count) ->
                        Triple(emoji, count, myReaction == emoji)
                    }
                }
                com.example.ui.components.VoxFloatingReactionRow(
                    reactions = reactionTriples,
                    alignEnd = true,
                    overlapBubble = groupedReactions.isNotEmpty() && !isStandaloneThumbsUp,
                    testTagPrefix = "dm_reaction_chip_${message.id}",
                    onToggleReaction = onToggleReaction,
                    onLongPressReaction = { emoji ->
                        onLongPressReaction(emoji, message.reactorUserIdsFor(emoji))
                    },
                    extraTrailingContent = if ((snapBitmap != null && !isVoxOfficial) || (isVoxOfficial && !isGiftReceived)) {
                        {
                            if (snapBitmap != null && !isVoxOfficial) {
                                Surface(
                                    onClick = onSingleTapMessage,
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isReactStripOpen) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isReactStripOpen) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier.testTag("dm_photo_react_button_${message.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isReactStripOpen) Icons.Rounded.Close else Icons.Rounded.AddReaction,
                                            contentDescription = if (isReactStripOpen) "Close reaction picker" else "React to photo",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isReactStripOpen) "Close" else "React",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (isVoxOfficial && !isGiftReceived) {
                                Surface(
                                    onClick = onSingleTapMessage,
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isReactStripOpen) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isReactStripOpen) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier.testTag("dm_vox_react_trigger_${message.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isReactStripOpen) Icons.Rounded.Close else Icons.Rounded.AddReaction,
                                            contentDescription = if (isReactStripOpen) "Close reaction picker" else "React to message",
                                            tint = if (isReactStripOpen) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isReactStripOpen) "Close" else "React",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isReactStripOpen) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.padding(end = if (alignOutgoing) 10.dp else 6.dp)
                )
            }
        }

        // Open the emoji reaction strip right underneath the React button for Mass VOX & photo messages
        if (showReactStripBelowBubble) {
            DmEmojiReactStrip(
                visible = isReactStripOpen,
                messageId = message.id,
                myReaction = myReaction,
                onToggleReaction = onToggleReaction,
                onDismissReactStrip = onDismissReactStrip,
                onQuickReply = onQuickReply,
                modifier = Modifier.padding(
                    start = if (alignOutgoing) 0.dp else bubbleIndentStart,
                    top = 2.dp,
                    bottom = 2.dp
                )
            )
        }

        if (showReadReceipt) {
            Row(
                modifier = Modifier
                    .padding(
                        end = if (alignOutgoing) 8.dp else 0.dp,
                        start = if (alignOutgoing) 0.dp else bubbleIndentStart,
                        top = if (groupedReactions.isNotEmpty()) 0.dp else 1.dp
                    )
                    .testTag("dm_read_receipt_${message.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isReadByOther) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                    contentDescription = if (isReadByOther) "Read" else "Delivered",
                    tint = if (isReadByOther) bubbleColors.receiptAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                val receiptLabel = if (isReadByOther) {
                    if (showReadTimeLabel && otherReadMillis > 0L) {
                        val fmt = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                        "Read · ${fmt.format(java.util.Date(otherReadMillis))}"
                    } else {
                        "Read"
                    }
                } else {
                    "Delivered"
                }
                Text(
                    text = receiptLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isReadByOther) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = if (isReadByOther) bubbleColors.receiptAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DmEmojiReactStrip(
    visible: Boolean,
    messageId: String,
    myReaction: String?,
    onToggleReaction: (String) -> Unit,
    onDismissReactStrip: () -> Unit,
    onQuickReply: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        var showAllEmojis by remember(messageId, visible) { mutableStateOf(false) }
        Surface(
            shape = if (showAllEmojis) RoundedCornerShape(18.dp) else RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)),
            tonalElevation = 4.dp,
            shadowElevation = 4.dp,
            modifier = modifier.testTag("dm_react_strip_$messageId")
        ) {
            if (showAllEmojis) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "React (${DirectMessage.ALLOWED_REACTIONS.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { showAllEmojis = false },
                            modifier = Modifier.size(32.dp)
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
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DirectMessage.ALLOWED_REACTIONS.forEachIndexed { idx, emoji ->
                            val isSelected = myReaction == emoji
                            Surface(
                                onClick = {
                                    onToggleReaction(emoji)
                                    onDismissReactStrip()
                                },
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("dm_react_strip_all_${messageId}_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DirectMessage.QUICK_REACTIONS.forEachIndexed { idx, emoji ->
                        val isSelected = myReaction == emoji
                        Surface(
                            onClick = {
                                onToggleReaction(emoji)
                                onDismissReactStrip()
                            },
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("dm_react_strip_emoji_${messageId}_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 19.sp)
                            }
                        }
                    }
                    Surface(
                        onClick = { showAllEmojis = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("dm_react_strip_more_$messageId")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "More reaction emojis",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onQuickReply != null) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Surface(
                            onClick = {
                                onDismissReactStrip()
                                onQuickReply()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("dm_react_strip_reply_$messageId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                    contentDescription = "Reply to message",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Reply",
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
}

@Composable
private fun TypingIndicatorDots(
    color: Color,
    modifier: Modifier = Modifier,
    dotSizeDp: Float = 6f
) {
    val transition = rememberInfiniteTransition(label = "dm_typing_dots")
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (dotSizeDp < 5f) 2.dp else 3.dp)
    ) {
        repeat(3) { index ->
            val dotAlpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 480),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 160)
                ),
                label = "typing_dot_$index"
            )
            Box(
                modifier = Modifier
                    .size(dotSizeDp.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = dotAlpha))
            )
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitDmPttPointerRelease(pointerId: PointerId) {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
        if (!change.pressed) {
            change.consume()
            break
        }
        change.consume()
    }
}


