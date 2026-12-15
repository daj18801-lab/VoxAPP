package com.example.media

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.LiveDisplayNameRegistry
import com.example.data.StaffTier
import com.example.data.UrgentDmBannerAlert
import com.example.data.VoxStageRepository
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.FriendCustomizationPrefs
import com.example.notifications.LockScreenBackgroundPreset
import com.example.notifications.LockScreenLayoutOption
import com.example.notifications.LockScreenRecentDm
import com.example.ui.components.LocalBadgeOnDarkSurface
import com.example.ui.components.LocalCustomNameColors
import com.example.ui.components.LocalDisguisedAdminUserIds
import com.example.ui.components.LocalEffectiveStaffTiersByUserId
import com.example.ui.components.LocalLiveDisplayNamesByUserId
import com.example.ui.components.LocalProUserIds
import com.example.ui.components.LocalVipBadgeUserIds
import com.example.ui.components.ProMemberBadge
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.usernameColor
import com.example.ui.theme.AppLayoutOption
import com.example.ui.theme.AppLayoutPreferences
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.AppThemePreferences
import com.example.ui.theme.SafetyEmerald
import com.example.ui.theme.VoxStageTheme
import com.example.ui.theme.VoxTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lock-Screen Push-to-Talk & Recent DM Voice-to-Text Activity rendered over the Android lock screen
 * (`showWhenLocked="true"`) so users can transmit live PTT or select the most recent DM and reply
 * via Push-to-Talk voice-to-text without unlocking their phone.
 *
 * Uses zero sensitive permissions (no USE_FULL_SCREEN_INTENT, no DISABLE_KEYGUARD) and supports
 * both direct touch hold-to-talk and hardware Volume Down Push-to-Talk.
 */
class LockScreenPttActivity : ComponentActivity() {

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var dictationAudioPipe: FastSpeechCaptureHelper.InstantAudioPipe? = null
    private var dictationTargetDm: LockScreenRecentDm? = null
    private var fallbackCommitRunnable: Runnable? = null
    private var stopGraceRunnable: Runnable? = null
    private var dictationPipeWatchdogRunnable: Runnable? = null
    private var isDictationReady = false
    private var dictationServiceConfirmed = false
    private var dictationReadyAtMs = 0L
    private val markedReadDmKeys = mutableSetOf<String>()
    private val localSentOverridesByThreadId = java.util.concurrent.ConcurrentHashMap<String, LockScreenRecentDm>()
    private val localSentHistoryItemByThreadId = java.util.concurrent.ConcurrentHashMap<String, LockScreenDmMessageItem>()
    private val cachedDirectoryByUid = java.util.concurrent.ConcurrentHashMap<String, DirectoryEntry>()
    private var recentDmsSnapshotListener: ListenerRegistration? = null
    private var recentDmsProcessJob: Job? = null
    private var dictationLastEndedCleanly = true
    private var dictationUseOnDevice = false
    private var dictationRetriedBusy = false
    private var dictationRetriedOnDevice = false
    private var dictationRetriedWithoutPipe = false
    private var dictationSessionToken = 0L
    private var volumeDownDictationPressedAtMs = 0L
    private var volumeDownDictationStoppedOnDown = false

    private var isPreviewLaunch by mutableStateOf(false)
    private var isManualLaunchSession: Boolean = false
    private var userPresentReceiverRegistered: Boolean = false
    private val userPresentReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_USER_PRESENT) return
            if (isPreviewLaunch || isManualLaunchSession) return
            if (isDictating || typingReplyTargetDm != null || LivePttSessionManager.isTransmitting.value) return
            runCatching { dismissLockScreenUntilNextScreenOff() }
        }
    }
    private var showRecentDm by mutableStateOf(true)
    private var isControlsLocked by mutableStateOf(false)
    private var recentDms by mutableStateOf<List<LockScreenRecentDm>>(emptyList())
    private var selectedDmThreadId by mutableStateOf<String?>(null)
    private var isUserPinnedDm by mutableStateOf(false)
    private var isDmReplySelected by mutableStateOf(false)
    private var typingReplyTargetDm by mutableStateOf<LockScreenRecentDm?>(null)
    private var newMsgWhileLockedThreadIds by mutableStateOf<Set<String>>(emptySet())
    private var isDictating by mutableStateOf(false)
    private var isSendingReply by mutableStateOf(false)
    private var liveTranscript by mutableStateOf("")
    private var replyFeedbackMessage by mutableStateOf<String?>(null)
    private var replyFeedbackIsError by mutableStateOf(false)
    private var isVolumeAdjustMode by mutableStateOf(false)
    private var phoneVolumePercent by mutableIntStateOf(50)
    private var lockScreenBgPresetId by mutableStateOf(LockScreenBackgroundPreset.MATCH_APP_THEME.id)
    private var lockScreenBgPhotoBase64 by mutableStateOf("")
    private var isLockScreenCustomBgUnlocked by mutableStateOf(false)
    private var lockScreenLayoutId by mutableStateOf(LockScreenLayoutOption.MATCH_APP_LAYOUT.id)
    private var isLockScreenLayoutsUnlocked by mutableStateOf(false)
    private var matchedAppTheme by mutableStateOf(AppThemeOption.CLASSIC_LIGHT)
    private var matchedAppLayout by mutableStateOf(AppLayoutOption.FLOATING_PILL)
    private var reactionsByThreadId by mutableStateOf<Map<String, Map<String, String>>>(emptyMap())
    private var messageHistoryByThreadId by mutableStateOf<Map<String, List<LockScreenDmMessageItem>>>(emptyMap())
    private var isReactingToDm by mutableStateOf(false)
    private var isModifyingOwnMessage by mutableStateOf(false)
    private var pttSpamAlertDialog by mutableStateOf<LivePttSessionManager.PttSpamAlertEvent?>(null)
    private var pendingLockScreenPttConnect: Pair<String, String>? = null
    private var pendingLockScreenVoiceCall: Pair<String, String>? = null
    private val voiceCallRepository by lazy { VoxStageRepository(applicationContext) }
    private var lockScreenOutgoingCallThreadId by mutableStateOf<String?>(null)
    private var lockScreenOutgoingCallId by mutableStateOf<String?>(null)
    private var lockScreenOutgoingCallPeerName by mutableStateOf("")
    private var isLockScreenVoiceCallBusy by mutableStateOf(false)
    private var voiceCallSignalListener: ListenerRegistration? = null
    private var outgoingCallTimeoutJob: Job? = null
    private val lockScreenVoicePlayer by lazy { VoiceNotePlayer(applicationContext) }
    private var activeLockScreenPhotoItem by mutableStateOf<LockScreenDmMessageItem?>(null)
    private var activeLockScreenVideoItem by mutableStateOf<LockScreenDmMessageItem?>(null)
    private var activeLockScreenViewOnceItem by mutableStateOf<LockScreenDmMessageItem?>(null)
    private var volumeDownVoiceNotePressedAtMs = 0L
    private var volumeDownVoiceNoteStoppedOnDown = false
    private var pendingLockScreenVoiceNoteMic = false

    private fun resolveDmDisplayLabel(
        dm: LockScreenRecentDm,
        fallback: String = if (dm.isGroupConversation()) "Group DM" else "Private Chat"
    ): String {
        FriendCustomizationPrefs.ensureLoaded(applicationContext)
        val uid = runCatching { Firebase.auth.currentUser?.uid.orEmpty() }.getOrDefault("")
        return resolveLockScreenDmTitle(
            dm = dm,
            currentUserId = uid,
            liveNamesMap = LiveDisplayNameRegistry.namesFlow.value,
            friendNicknames = FriendCustomizationPrefs.nicknames.value,
            fallbackLabel = fallback
        )
    }

    private fun resolveLockScreenVoiceNoteTarget(): Pair<String, String>? {
        val pinnedId = LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.value
        if (!pinnedId.isNullOrBlank()) {
            val pinnedName = LivePttSessionManager.volumeDownVoiceNoteTargetPeerName.value
                .ifBlank {
                    recentDms.firstOrNull { it.threadId == pinnedId }
                        ?.let { resolveDmDisplayLabel(it) }
                        .orEmpty()
                }
                .ifBlank { "Private Chat" }
            return pinnedId to pinnedName
        }
        val activeDm = resolveActiveDm(DirectMessageNotificationHelper.recentDmForLockScreen.value)
        if (activeDm != null && !activeDm.voxOfficial && activeDm.threadId.isNotBlank()) {
            return activeDm.threadId to resolveDmDisplayLabel(activeDm)
        }
        val fallbackDm = recentDms.firstOrNull { !it.voxOfficial && it.threadId.isNotBlank() }
        if (fallbackDm != null) {
            return fallbackDm.threadId to resolveDmDisplayLabel(fallbackDm)
        }
        val liveTid = LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }
            ?: LivePttSessionManager.getSavedLastThreadId(this).takeIf { it.isNotBlank() }
        if (!liveTid.isNullOrBlank()) {
            val peer = LivePttSessionManager.activePeerName.value
                .ifBlank { LivePttSessionManager.getSavedLastPeerName(this) }
                .ifBlank { "Private Chat" }
            return liveTid to peer
        }
        return null
    }

    private fun startLockScreenVoiceNoteRecording() {
        val target = resolveLockScreenVoiceNoteTarget()
        if (target == null) {
            replyFeedbackIsError = true
            replyFeedbackMessage = "Open a DM in VOX first to send a voice note."
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            pendingLockScreenVoiceNoteMic = true
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                204
            )
            return
        }
        lockScreenVoicePlayer.stop()
        if (isDictating) cancelDictation()
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.setTransmitting(this, false)
        }
        LivePttSessionManager.triggerPttHaptic(this)
        LivePttSessionManager.startVolumeDownVoiceNoteRecording(
            context = this,
            dmThreadId = target.first,
            targetLabel = target.second
        )
    }

    private fun stopLockScreenVoiceNoteRecording() {
        LivePttSessionManager.stopAndSendVolumeDownVoiceNote(this)
    }

    private fun cancelLockScreenVoiceNoteRecording() {
        LivePttSessionManager.cancelVolumeDownVoiceNote()
        replyFeedbackIsError = false
        replyFeedbackMessage = "Voice note cancelled."
    }

    private fun togglePlayLockScreenVoiceNote(item: LockScreenDmMessageItem) {
        if (!item.hasVoiceNote()) return
        if (isDictating) cancelDictation()
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.setTransmitting(this, false)
        }
        LivePttSessionManager.triggerPttHaptic(this)
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (uid.isNotBlank() && item.id.isNotBlank() && item.senderId != uid) {
            PttReplayPrefs.markClipHeard(applicationContext, uid, item.id)
        }
        lockScreenVoicePlayer.togglePlay(
            messageId = item.id.ifBlank { "ls_voice_${item.timestampMillis}" },
            audioBase64 = item.audioBase64,
            scope = activityScope,
            onError = { errMsg ->
                replyFeedbackIsError = true
                replyFeedbackMessage = errMsg
            }
        )
    }

    private fun openLockScreenPhoto(item: LockScreenDmMessageItem) {
        if (!item.hasPhoto()) return
        LivePttSessionManager.triggerPttHaptic(this)
        activeLockScreenPhotoItem = item
    }

    private fun openLockScreenVideo(item: LockScreenDmMessageItem) {
        if (!item.isQuickVideo) return
        lockScreenVoicePlayer.stop()
        if (isDictating) cancelDictation()
        LivePttSessionManager.triggerPttHaptic(this)
        activeLockScreenVideoItem = item
    }

    private fun openLockScreenViewOnceSnap(item: LockScreenDmMessageItem) {
        if (!item.isViewOnceSnap) return
        LivePttSessionManager.triggerPttHaptic(this)
        activeLockScreenViewOnceItem = item
    }

    private fun consumeLockScreenViewOnceSnap(item: LockScreenDmMessageItem, reactionEmoji: String?) {
        activeLockScreenViewOnceItem = null
        activeLockScreenVideoItem = null
        val tid = item.threadId.ifBlank { selectedDmThreadId.orEmpty() }
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        if (!reactionEmoji.isNullOrBlank() && tid.isNotBlank()) {
            val targetDm = recentDms.firstOrNull { it.threadId == tid }
            if (targetDm != null) {
                reactToLockScreenDm(targetDm, reactionEmoji, item.id.takeIf { it.isNotBlank() })
            }
        }
        if (tid.isBlank() || item.id.isBlank()) return
        // Only consume/delete when viewed by a recipient (or remove locally for viewer)
        if (uid.isNotBlank() && item.senderId != uid) {
            activityScope.launch(Dispatchers.IO) {
                runCatching { voiceCallRepository.consumeViewOnceSnap(tid, item.id) }
                launch(Dispatchers.Main.immediate) {
                    val isGroup = recentDms.firstOrNull { it.threadId == tid }?.isGroup == true
                    loadLatestMessageReactionsForThread(tid, isGroup = isGroup)
                }
            }
        }
    }

    private fun clearLockScreenVoiceCallSignalTracking(stopRingtone: Boolean) {
        outgoingCallTimeoutJob?.cancel()
        outgoingCallTimeoutJob = null
        voiceCallSignalListener?.remove()
        voiceCallSignalListener = null
        lockScreenOutgoingCallThreadId = null
        lockScreenOutgoingCallId = null
        lockScreenOutgoingCallPeerName = ""
        if (stopRingtone) {
            CallRingtoneEngine.stopAll()
        }
    }

    private fun resolveMyDisplayNameForThread(thread: DirectThread, uid: String): String {
        val fromThread = when (uid) {
            thread.userAId -> thread.userAName
            thread.userBId -> thread.userBName
            else -> thread.participantNamesById[uid].orEmpty()
        }.trim()
        if (fromThread.isNotBlank()) return fromThread.take(40)
        return Firebase.auth.currentUser?.displayName?.trim()?.ifBlank { "Member" }?.take(40) ?: "Member"
    }

    private fun toggleLockScreenVoiceCall(threadId: String, peerName: String) {
        if (isLockScreenVoiceCallBusy) return
        LivePttSessionManager.triggerPttHaptic(this)

        // 1) If already in an active voice call, end it immediately (and restore paused PTT).
        if (PrivateVoiceCallSessionManager.isVoiceCallActive.value) {
            endActiveLockScreenVoiceCall()
            return
        }

        // 2) If currently ringing an outgoing call from lock screen, cancel it.
        val outgoingTid = lockScreenOutgoingCallThreadId
        val outgoingCallId = lockScreenOutgoingCallId
        if (!outgoingTid.isNullOrBlank()) {
            cancelLockScreenOutgoingVoiceCall(outgoingTid, outgoingCallId, timedOut = false)
            return
        }

        // 3) Otherwise start or answer a voice call with the target DM.
        val cleanThreadId = threadId.trim()
        val cleanPeer = peerName.trim().ifBlank { "Private Chat" }
        if (cleanThreadId.isBlank()) {
            replyFeedbackIsError = false
            replyFeedbackMessage = "Open or select a DM first to start a voice call."
            return
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            pendingLockScreenVoiceCall = cleanThreadId to cleanPeer
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                203
            )
            return
        }

        val (allowed, reason) = PrivateVoiceCallSessionManager.canStartOrJoinVoiceCall(cleanThreadId)
        if (!allowed) {
            replyFeedbackIsError = true
            replyFeedbackMessage = reason ?: "You can only be in 1 voice call at a time."
            return
        }
        val (quotaOk, quotaMsg) = UsageQuotaManager.canUseVoiceCall(triggerPrompt = false)
        if (!quotaOk) {
            replyFeedbackIsError = true
            replyFeedbackMessage = quotaMsg ?: "Voice call limit reached."
            return
        }

        if (isDictating) cancelDictation()
        isLockScreenVoiceCallBusy = true
        activityScope.launch {
            try {
                val uid = Firebase.auth.currentUser?.uid.orEmpty()
                if (uid.isBlank()) {
                    replyFeedbackIsError = true
                    replyFeedbackMessage = "Sign in to VOX to start a voice call."
                    return@launch
                }
                val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
                val snap = db.collection("directThreads").document(cleanThreadId).get().await()
                val thread = snap.toObject(DirectThread::class.java)?.copy(id = snap.id)
                if (thread == null) {
                    replyFeedbackIsError = true
                    replyFeedbackMessage = "Could not load that chat for a voice call."
                    return@launch
                }
                if (thread.voxOfficial || thread.hasAnyBlock() || thread.isUserKicked(uid)) {
                    replyFeedbackIsError = true
                    replyFeedbackMessage = "Voice calls are not available in this chat."
                    return@launch
                }
                if (thread.isBlockedByGroupAdminTalking(uid)) {
                    replyFeedbackIsError = true
                    replyFeedbackMessage = "Group DM Admin has priority mic right now."
                    return@launch
                }

                val myName = resolveMyDisplayNameForThread(thread, uid)
                val displayPeer = thread.displayTitle(uid).ifBlank { cleanPeer }

                // If someone is already ringing us OR a voice call is already active in this thread, join right away.
                if (thread.isIncomingVoiceCallRingingFor(uid) ||
                    (thread.voiceCallState == DirectThread.VOICE_CALL_ACTIVE && thread.voiceCallId.isNotBlank())
                ) {
                    CallRingtoneEngine.stopAll()
                    voiceCallRepository.acceptDirectThreadVoiceCall(thread)
                        .onSuccess {
                            connectLockScreenAcceptedVoiceCall(
                                thread = thread,
                                uid = uid,
                                myName = myName,
                                peerName = displayPeer,
                                callId = thread.voiceCallId
                            )
                        }
                        .onFailure { err ->
                            replyFeedbackIsError = true
                            replyFeedbackMessage = err.message ?: "Could not join voice call."
                        }
                    return@launch
                }

                // If this is a 1-on-1 DM and the peer has Do Not Disturb mode ON, inform the caller
                // and log a silent missed voice call notice without ringing their device.
                if (!thread.isGroup) {
                    val peerUid = thread.otherUserId(uid)
                    if (peerUid.isNotBlank()) {
                        val peerHasDnd = thread.isPttDndEnabledFor(peerUid) ||
                            runCatching { voiceCallRepository.isUserOnDoNotDisturb(peerUid) }.getOrDefault(false)
                        if (peerHasDnd) {
                            replyFeedbackIsError = true
                            replyFeedbackMessage = "$displayPeer has Do Not Disturb mode ON — voice call couldn't go through."
                            runCatching {
                                voiceCallRepository.sendDirectMessage(
                                    thread = thread,
                                    senderName = myName,
                                    senderTier = com.example.data.StaffTier.USER,
                                    text = com.example.notifications.DND_MISSED_VOICE_CALL_PREFIX
                                )
                            }
                            return@launch
                        }
                    }
                }

                // Start a fresh outgoing ringing voice call.
                voiceCallRepository.startDirectThreadVoiceCallRing(thread, myName)
                    .onSuccess { callId ->
                        lockScreenOutgoingCallThreadId = thread.id
                        lockScreenOutgoingCallId = callId
                        lockScreenOutgoingCallPeerName = displayPeer
                        CallRingtoneEngine.startOutgoingRingback(applicationContext, callId)
                        replyFeedbackIsError = false
                        replyFeedbackMessage = "Calling $displayPeer…"
                        attachLockScreenVoiceCallListener(
                            db = db,
                            thread = thread,
                            uid = uid,
                            myName = myName,
                            peerName = displayPeer,
                            expectedCallId = callId
                        )
                        outgoingCallTimeoutJob?.cancel()
                        outgoingCallTimeoutJob = activityScope.launch {
                            delay(45_000L)
                            if (lockScreenOutgoingCallThreadId == thread.id &&
                                lockScreenOutgoingCallId == callId &&
                                !PrivateVoiceCallSessionManager.isVoiceCallActive.value
                            ) {
                                cancelLockScreenOutgoingVoiceCall(thread.id, callId, timedOut = true)
                            }
                        }
                    }
                    .onFailure { err ->
                        clearLockScreenVoiceCallSignalTracking(stopRingtone = true)
                        replyFeedbackIsError = true
                        replyFeedbackMessage = err.message ?: "Could not start voice call."
                    }
            } catch (e: Exception) {
                clearLockScreenVoiceCallSignalTracking(stopRingtone = true)
                replyFeedbackIsError = true
                replyFeedbackMessage = e.message ?: "Unable to start voice call right now."
            } finally {
                isLockScreenVoiceCallBusy = false
            }
        }
    }

    private fun attachLockScreenVoiceCallListener(
        db: FirebaseFirestore,
        thread: DirectThread,
        uid: String,
        myName: String,
        peerName: String,
        expectedCallId: String
    ) {
        voiceCallSignalListener?.remove()
        voiceCallSignalListener = db.collection("directThreads").document(thread.id)
            .addSnapshotListener { snapshot, _ ->
                val updated = runCatching {
                    snapshot?.toObject(DirectThread::class.java)?.copy(id = snapshot.id)
                }.getOrNull() ?: return@addSnapshotListener
                if (expectedCallId.isNotBlank() && updated.voiceCallId != expectedCallId) return@addSnapshotListener

                when (updated.voiceCallState) {
                    DirectThread.VOICE_CALL_ACTIVE -> {
                        if (lockScreenOutgoingCallId == expectedCallId &&
                            !PrivateVoiceCallSessionManager.isVoiceCallActiveFor(thread.id)
                        ) {
                            outgoingCallTimeoutJob?.cancel()
                            outgoingCallTimeoutJob = null
                            lockScreenOutgoingCallThreadId = null
                            lockScreenOutgoingCallId = null
                            lockScreenOutgoingCallPeerName = ""
                            CallRingtoneEngine.stopAll()
                            activityScope.launch {
                                connectLockScreenAcceptedVoiceCall(
                                    thread = updated,
                                    uid = uid,
                                    myName = myName,
                                    peerName = peerName,
                                    callId = expectedCallId
                                )
                            }
                        }
                    }

                    DirectThread.VOICE_CALL_REJECTED -> {
                        clearLockScreenVoiceCallSignalTracking(stopRingtone = true)
                        replyFeedbackIsError = false
                        replyFeedbackMessage = "$peerName declined the voice call."
                    }

                    DirectThread.VOICE_CALL_ENDED -> {
                        val wasActiveHere = PrivateVoiceCallSessionManager.isVoiceCallActiveFor(thread.id)
                        clearLockScreenVoiceCallSignalTracking(stopRingtone = true)
                        if (wasActiveHere) {
                            val restored = PrivateVoiceCallSessionManager.endCallForThread(applicationContext, thread.id)
                            replyFeedbackIsError = false
                            replyFeedbackMessage = if (restored) {
                                "$peerName ended the call — PTT restored."
                            } else {
                                "$peerName ended the voice call."
                            }
                        }
                    }
                }
            }
    }

    private suspend fun connectLockScreenAcceptedVoiceCall(
        thread: DirectThread,
        uid: String,
        myName: String,
        peerName: String,
        callId: String
    ) {
        LivePttSessionManager.pauseAllPttForVoiceCall(applicationContext)
        PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
        val result = PrivateVoiceCallSessionManager.connectForThread(
            context = applicationContext,
            threadId = thread.id,
            peerName = peerName,
            userId = uid,
            displayName = myName,
            markAsVoiceCall = true,
            isExplicitVoiceCall = true,
            isListenOnly = false,
            startForegroundService = true
        )
        if (result.isFailure) {
            PrivateVoiceCallSessionManager.setActiveVoiceCallId(null)
            LivePttSessionManager.resumePausedPttAfterVoiceCall(applicationContext)
            replyFeedbackIsError = true
            replyFeedbackMessage = result.exceptionOrNull()?.message ?: "Could not connect voice call."
            return
        }
        PrivateVoiceCallSessionManager.setActiveVoiceCallId(callId)
        PrivateVoiceCallSessionManager.setRemoteAudioMuted(applicationContext, false)
        PrivateVoiceCallSessionManager.setMicEnabled(
            context = applicationContext,
            threadId = thread.id,
            peerName = peerName,
            enabled = true,
            markExplicitVoiceCall = true
        )
        if (thread.isGroupAdmin(uid)) {
            runCatching { voiceCallRepository.setGroupDmAdminTalking(thread.id, true) }
        }
        if (voiceCallSignalListener == null && callId.isNotBlank()) {
            val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
            attachLockScreenVoiceCallListener(
                db = db,
                thread = thread,
                uid = uid,
                myName = myName,
                peerName = peerName,
                expectedCallId = callId
            )
        }
        refreshPhoneVolumePercent()
        replyFeedbackIsError = false
        replyFeedbackMessage = "Voice call connected with $peerName"
    }

    private fun cancelLockScreenOutgoingVoiceCall(
        threadId: String,
        callId: String?,
        timedOut: Boolean
    ) {
        val peerName = lockScreenOutgoingCallPeerName.ifBlank { "Private Chat" }
        clearLockScreenVoiceCallSignalTracking(stopRingtone = true)
        replyFeedbackIsError = false
        replyFeedbackMessage = if (timedOut) "No answer from $peerName." else "Call cancelled."
        activityScope.launch {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid.orEmpty()
                val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
                val snap = db.collection("directThreads").document(threadId).get().await()
                val thread = snap.toObject(DirectThread::class.java)?.copy(id = snap.id) ?: return@runCatching
                voiceCallRepository.endDirectThreadVoiceCall(
                    thread = thread,
                    expectedCallId = callId,
                    endedByName = resolveMyDisplayNameForThread(thread, uid),
                    wasMissed = !thread.isGroup
                )
            }
        }
    }

    private fun endActiveLockScreenVoiceCall() {
        val activeTid = PrivateVoiceCallSessionManager.activeThreadId.value
        val activeCallId = PrivateVoiceCallSessionManager.activeVoiceCallId.value
        clearLockScreenVoiceCallSignalTracking(stopRingtone = true)
        val restoredPtt = PrivateVoiceCallSessionManager.endAnyActiveCall(applicationContext)
        replyFeedbackIsError = false
        replyFeedbackMessage = if (restoredPtt) {
            "Voice call ended — PTT restored."
        } else {
            "Voice call ended."
        }
        if (!activeTid.isNullOrBlank()) {
            activityScope.launch {
                runCatching {
                    val uid = Firebase.auth.currentUser?.uid.orEmpty()
                    val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
                    val snap = db.collection("directThreads").document(activeTid).get().await()
                    val thread = snap.toObject(DirectThread::class.java)?.copy(id = snap.id) ?: return@runCatching
                    voiceCallRepository.endDirectThreadVoiceCall(
                        thread = thread,
                        expectedCallId = activeCallId,
                        endedByName = resolveMyDisplayNameForThread(thread, uid),
                        forceEndSession = true
                    )
                }
            }
        }
    }

    private fun connectPttLiveForTarget(threadId: String, peerName: String) {
        val cleanThreadId = threadId.trim()
        val cleanPeer = peerName.trim().ifBlank { "Private Chat" }
        if (cleanThreadId.isBlank()) {
            replyFeedbackIsError = false
            replyFeedbackMessage = "Open a DM in VOX first to connect PTT Live."
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            pendingLockScreenPttConnect = cleanThreadId to cleanPeer
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                202
            )
            return
        }
        if (isDictating) cancelDictation()
        isDmReplySelected = false
        typingReplyTargetDm = null
        liveTranscript = ""
        LivePttSessionManager.triggerPttHaptic(this)
        LivePttSessionManager.connectLivePttFromLockScreen(
            context = this,
            threadId = cleanThreadId,
            peerName = cleanPeer
        ).onSuccess { msg ->
            replyFeedbackIsError = false
            replyFeedbackMessage = msg
        }.onFailure { err ->
            replyFeedbackIsError = true
            replyFeedbackMessage = err.message ?: "Unable to connect PTT Live right now."
        }
    }

    @Suppress("DEPRECATION")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 202) {
            val pending = pendingLockScreenPttConnect
            pendingLockScreenPttConnect = null
            if (pending != null && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                connectPttLiveForTarget(pending.first, pending.second)
            } else if (pending != null) {
                replyFeedbackIsError = true
                replyFeedbackMessage = "Microphone permission is needed to connect PTT Live."
            }
        } else if (requestCode == 203) {
            val pending = pendingLockScreenVoiceCall
            pendingLockScreenVoiceCall = null
            if (pending != null && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                toggleLockScreenVoiceCall(pending.first, pending.second)
            } else if (pending != null) {
                replyFeedbackIsError = true
                replyFeedbackMessage = "Microphone permission is needed for voice calls."
            }
        } else if (requestCode == 204) {
            val pending = pendingLockScreenVoiceNoteMic
            pendingLockScreenVoiceNoteMic = false
            if (pending && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                startLockScreenVoiceNoteRecording()
            } else if (pending) {
                replyFeedbackIsError = true
                replyFeedbackMessage = "Microphone permission is needed to record voice notes."
            }
        }
    }

    private fun refreshLockScreenBackgroundPrefs() {
        lockScreenBgPresetId = DirectMessageNotificationPrefs.getLockScreenBgPresetId(this)
        lockScreenBgPhotoBase64 = DirectMessageNotificationPrefs.getLockScreenBgPhotoBase64(this)
        isLockScreenCustomBgUnlocked = DirectMessageNotificationPrefs.isLockScreenCustomBgUnlocked(this)
        lockScreenLayoutId = DirectMessageNotificationPrefs.getLockScreenLayoutId(this)
        isLockScreenLayoutsUnlocked = DirectMessageNotificationPrefs.isLockScreenLayoutsUnlocked(this)
        matchedAppTheme = AppThemePreferences.getLastResolvedTheme(this)
        matchedAppLayout = AppLayoutPreferences.getLastResolvedLayout(this)
    }

    private fun isInCommunicationOrPtt(): Boolean {
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager
        val inComm = am?.mode == AudioManager.MODE_IN_COMMUNICATION ||
            am?.mode == AudioManager.MODE_IN_CALL
        val pttActive = LivePttSessionManager.isConnected.value ||
            LivePttSessionManager.isConnecting.value
        val voiceCallActive = PrivateVoiceCallSessionManager.isVoiceCallActive.value ||
            PrivateVoiceCallSessionManager.isConnecting.value
        return inComm || pttActive || voiceCallActive
    }

    private fun activeVolumeStream(): Int {
        // When in active PTT / communication mode, WebRTC plays on STREAM_VOICE_CALL (routed to
        // built-in speakerphone when Loudspeaker is ON, or earpiece when OFF).
        // When NOT in active communication, loudspeaker audio (alerts/beeps/media) plays on
        // STREAM_MUSIC — targeting STREAM_MUSIC avoids adjusting the earpiece stream instead!
        return if (isInCommunicationOrPtt()) {
            AudioManager.STREAM_VOICE_CALL
        } else {
            AudioManager.STREAM_MUSIC
        }
    }

    private fun readStreamPercent(am: AudioManager, stream: Int): Int {
        val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            am.getStreamMinVolume(stream).coerceAtLeast(0)
        } else {
            0
        }
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(min + 1)
        val current = am.getStreamVolume(stream).coerceIn(min, max)
        val span = (max - min).coerceAtLeast(1)
        return (((current - min) * 100f) / span).toInt().coerceIn(0, 100)
    }

    private fun setStreamToPercent(am: AudioManager, stream: Int, percent: Int, flags: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            am.getStreamMinVolume(stream).coerceAtLeast(0)
        } else {
            0
        }
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(min + 1)
        val span = (max - min).coerceAtLeast(1)
        val targetIndex = (min + kotlin.math.round((clamped / 100f) * span).toInt()).coerceIn(min, max)
        am.setStreamVolume(stream, targetIndex, flags)
        return (((targetIndex - min) * 100f) / span).toInt().coerceIn(0, 100)
    }

    private fun applyRemoteLoudspeakerGainForPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val gain = when {
            clamped <= 0 -> 0.0
            clamped >= 100 -> 1.0
            else -> (clamped / 100.0).coerceIn(0.06, 1.0)
        }
        LivePttSessionManager.setRemoteAudioVolumeGain(gain)
    }

    private fun ensureLoudspeakerOutputRouteBeforeVolumeAdjust(am: AudioManager) {
        if (!LivePttSessionManager.isLoudspeakerEnabled.value) return
        if (!isInCommunicationOrPtt()) return
        // Android stores separate STREAM_VOICE_CALL volume levels for earpiece vs built-in speaker.
        // Re-enforcing loudspeaker routing right before adjusting ensures Android adjusts the
        // loudspeaker speakerphone curve instead of the earpiece curve.
        LivePttSessionManager.ensureActiveAudioOutputRoute()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val speaker = am.availableCommunicationDevices.firstOrNull {
                    it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                }
                if (speaker != null && am.communicationDevice?.type != android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) {
                    am.setCommunicationDevice(speaker)
                }
            } else {
                @Suppress("DEPRECATION")
                if (!am.isSpeakerphoneOn) am.isSpeakerphoneOn = true
            }
        }
    }

    private fun refreshPhoneVolumePercent() {
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            val stream = activeVolumeStream()
            volumeControlStream = stream
            phoneVolumePercent = readStreamPercent(am, stream)
        }
    }

    private fun updateVolumeAdjustMode(enabled: Boolean) {
        if (isVolumeAdjustMode == enabled) {
            if (enabled) refreshPhoneVolumePercent()
            return
        }
        isVolumeAdjustMode = enabled
        LivePttSessionManager.setLockScreenVolumeAdjustActive(enabled)
        if (enabled) {
            if (isDictating) cancelDictation()
            if (LivePttSessionManager.isTransmitting.value) {
                LivePttSessionManager.setTransmitting(this, false)
            }
            refreshPhoneVolumePercent()
        }
        LivePttSessionManager.triggerPttHaptic(this)
    }

    private fun stepPhoneVolume(direction: Int) {
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            val loudspeakerOn = LivePttSessionManager.isLoudspeakerEnabled.value
            val inComm = isInCommunicationOrPtt()
            val stream = activeVolumeStream()
            volumeControlStream = stream
            if (loudspeakerOn && inComm) {
                ensureLoudspeakerOutputRouteBeforeVolumeAdjust(am)
            }

            val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                am.getStreamMinVolume(stream).coerceAtLeast(0)
            } else {
                0
            }
            val currentIndex = am.getStreamVolume(stream)

            am.adjustStreamVolume(stream, direction, AudioManager.FLAG_SHOW_UI)
            var updatedPercent = readStreamPercent(am, stream)

            // Android's STREAM_VOICE_CALL hardware minimum is often 1 (still loud on loudspeaker).
            // When lowering at the hardware floor on loudspeaker, step remote audio gain down to 0%.
            if (loudspeakerOn && stream == AudioManager.STREAM_VOICE_CALL &&
                direction == AudioManager.ADJUST_LOWER && currentIndex <= min
            ) {
                updatedPercent = 0
            }

            phoneVolumePercent = updatedPercent

            if (loudspeakerOn) {
                // Keep loudspeaker media stream synced silently when in active call/PTT so
                // loudspeaker tones/playback also turn down alongside speakerphone voice volume.
                if (stream == AudioManager.STREAM_VOICE_CALL) {
                    runCatching {
                        setStreamToPercent(am, AudioManager.STREAM_MUSIC, updatedPercent, 0)
                    }
                }
                applyRemoteLoudspeakerGainForPercent(updatedPercent)
            } else {
                LivePttSessionManager.setRemoteAudioVolumeGain(if (updatedPercent <= 0) 0.0 else 1.0)
            }
        }
    }

    private fun applyPhoneVolumePercent(percent: Int) {
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        val clamped = percent.coerceIn(0, 100)
        runCatching {
            val loudspeakerOn = LivePttSessionManager.isLoudspeakerEnabled.value
            val inComm = isInCommunicationOrPtt()
            val stream = activeVolumeStream()
            volumeControlStream = stream
            if (loudspeakerOn && inComm) {
                ensureLoudspeakerOutputRouteBeforeVolumeAdjust(am)
            }

            val appliedPercent = setStreamToPercent(am, stream, clamped, AudioManager.FLAG_SHOW_UI)
            val effectivePercent = if (loudspeakerOn && clamped == 0) 0 else appliedPercent
            phoneVolumePercent = effectivePercent

            if (loudspeakerOn) {
                if (stream == AudioManager.STREAM_VOICE_CALL) {
                    runCatching {
                        setStreamToPercent(am, AudioManager.STREAM_MUSIC, effectivePercent, 0)
                    }
                }
                applyRemoteLoudspeakerGainForPercent(effectivePercent)
            } else {
                LivePttSessionManager.setRemoteAudioVolumeGain(if (effectivePercent <= 0) 0.0 else 1.0)
            }
        }
    }

    private fun isDmSelectionLocked(): Boolean =
        isUserPinnedDm || isDmReplySelected || isDictating || typingReplyTargetDm != null

    private fun ensureDmPinnedInList(dm: LockScreenRecentDm) {
        if (recentDms.none { it.threadId == dm.threadId }) {
            recentDms = (listOf(dm) + recentDms).take(3)
        }
    }

    private fun resolveActiveDm(fallback: LockScreenRecentDm?): LockScreenRecentDm? {
        val list = recentDms
        val lockedId = selectedDmThreadId ?: typingReplyTargetDm?.threadId
        if (list.isNotEmpty()) {
            return list.firstOrNull { it.threadId == lockedId }
                ?: typingReplyTargetDm
                ?: list.first()
        }
        return typingReplyTargetDm ?: fallback
    }

    private fun selectDmForQuickReply(dm: LockScreenRecentDm) {
        if (isDictating) cancelDictation()
        ensureDmPinnedInList(dm)
        selectedDmThreadId = dm.threadId
        isUserPinnedDm = true
        newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds - dm.threadId
        liveTranscript = ""
        loadLatestMessageReactionsForThread(dm.threadId, isGroup = dm.isGroup)
        if (dm.voxOfficial) {
            isDmReplySelected = false
            replyFeedbackIsError = false
            replyFeedbackMessage = "Official VOX update messages are read-only."
        } else {
            replyFeedbackMessage = null
            replyFeedbackIsError = false
            isDmReplySelected = true
            LivePttSessionManager.triggerPttHaptic(this)
        }
    }

    private fun cycleRecentDm(delta: Int) {
        val list = recentDms
        if (list.size <= 1) return
        val currentIdx = list.indexOfFirst { it.threadId == selectedDmThreadId }.takeIf { it >= 0 } ?: 0
        val nextIdx = (currentIdx + delta + list.size) % list.size
        selectDmForQuickReply(list[nextIdx])
    }

    /**
     * Immediately reflects a voice-to-text or quick-reply message sent from the lock screen
     * inside the Recent DM card (and persists it to DirectMessageNotificationHelper) so the user
     * always sees the message they just sent without waiting on Firestore round-trips.
     */
    private fun applySentMessageToRecentDm(
        threadId: String,
        spokenText: String,
        fallbackDm: LockScreenRecentDm? = null,
        messageId: String = "",
        audioBase64: String = "",
        audioDurationSec: Long = 0L,
        threadTitleOverride: String = "",
        isGroupOverride: Boolean? = null,
        participantCountOverride: Int? = null,
        timestampMillisOverride: Long = 0L
    ) {
        val cleanText = spokenText.trim().take(480)
        if (threadId.isBlank() || cleanText.isBlank()) return
        val uid = Firebase.auth.currentUser?.uid.orEmpty()
        val nowMs = timestampMillisOverride.takeIf { it > 0L } ?: System.currentTimeMillis()
        val rawBody = cleanText.removePrefix("You: ").trim()
        val formattedText = if (cleanText.startsWith("You: ")) cleanText else "You: $cleanText"

        val existing = recentDms.firstOrNull { it.threadId == threadId }
            ?: fallbackDm?.takeIf { it.threadId == threadId }
            ?: DirectMessageNotificationHelper.recentDmForLockScreen.value?.takeIf { it.threadId == threadId }

        val myTierName = LiveDisplayNameRegistry.resolveTier(uid, StaffTier.USER).name
        val updatedDm = if (existing != null) {
            existing.copy(
                senderId = uid.ifBlank { existing.senderId },
                senderName = if (uid.isNotBlank()) "You" else existing.senderName,
                senderTier = if (uid.isNotBlank()) myTierName else existing.senderTier,
                threadTitle = threadTitleOverride.ifBlank { existing.threadTitle },
                messageText = formattedText.take(500),
                timestampMillis = nowMs,
                isGroup = isGroupOverride ?: existing.isGroup,
                participantCount = participantCountOverride ?: existing.participantCount
            )
        } else {
            val peerTitle = threadTitleOverride
                .ifBlank { LivePttSessionManager.activePeerName.value }
                .ifBlank { LivePttSessionManager.getSavedLastPeerName(this) }
                .ifBlank { "Private Message" }
            val isGroupPtt = isGroupOverride ?: LivePttSessionManager.activeThreadIsGroup.value
            LockScreenRecentDm(
                threadId = threadId,
                senderId = uid,
                senderName = if (uid.isNotBlank()) "You" else peerTitle,
                threadTitle = peerTitle,
                messageText = formattedText.take(500),
                timestampMillis = nowMs,
                isGroup = isGroupPtt,
                senderTier = myTierName,
                participantCount = participantCountOverride ?: if (isGroupPtt) 3 else 2
            )
        }

        localSentOverridesByThreadId[threadId] = updatedDm
        val existingHistory = messageHistoryByThreadId[threadId].orEmpty()
        val resolvedId = messageId.ifBlank { "local_${nowMs}" }
        val sentHistoryItem = LockScreenDmMessageItem(
            id = resolvedId,
            threadId = threadId,
            senderId = uid,
            senderName = "You",
            senderTier = myTierName,
            messageText = formattedText.take(500),
            timestampMillis = nowMs,
            reactionsByUserId = emptyMap(),
            rawText = if (audioBase64.isNotBlank()) "" else rawBody,
            messageType = DirectMessage.TYPE_TEXT,
            isEdited = false,
            audioBase64 = audioBase64,
            audioDurationSec = audioDurationSec
        )
        localSentHistoryItemByThreadId[threadId] = sentHistoryItem
        messageHistoryByThreadId = messageHistoryByThreadId + (
            threadId to (listOf(sentHistoryItem) + existingHistory.filterNot { it.id == resolvedId }).take(30)
        )
        recentDms = listOf(updatedDm) + recentDms.filterNot { it.threadId == threadId }
        val lockedId = selectedDmThreadId ?: typingReplyTargetDm?.threadId
        if (!isDmSelectionLocked() || lockedId.isNullOrBlank() || lockedId == threadId) {
            selectedDmThreadId = threadId
        }
        DirectMessageNotificationHelper.updateRecentDmWithSentMessage(applicationContext, updatedDm)
    }

    private fun dismissLockScreenUntilNextScreenOff() {
        if (!isPreviewLaunch) {
            dismissedUntilNextScreenOff = true
        }
        LivePttSessionManager.setLockScreenOpen(this, false)
        isVolumeAdjustMode = false
        LivePttSessionManager.setLockScreenVolumeAdjustActive(false)
        runCatching { cancelDictation() }
        runCatching {
            if (LivePttSessionManager.isSpeechCaptureActive()) {
                LivePttSessionManager.cancelPttSpeechCapture()
            }
            if (LivePttSessionManager.isTransmitting.value) {
                LivePttSessionManager.setTransmitting(this, false)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching { setShowWhenLocked(false) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED) }
        }
        finish()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (LivePttSessionManager.isLockScreenRestrictedByAdmin) {
            val msg = LivePttSessionManager.lockScreenRestrictionNotice
                ?: "Lockscreen PTT has been restricted by an administrator."
            runCatching {
                android.widget.Toast.makeText(applicationContext, msg, android.widget.Toast.LENGTH_LONG).show()
            }
            finish()
            return
        }
        runCatching {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        activeInstanceRef = java.lang.ref.WeakReference(this)
        isPreviewLaunch = intent?.getBooleanExtra(EXTRA_PREVIEW_MODE, false) == true
        val isManualLaunch = intent?.getBooleanExtra(EXTRA_MANUAL_LAUNCH, false) == true
        isManualLaunchSession = isManualLaunch
        if (isPreviewLaunch || isManualLaunch) {
            dismissedUntilNextScreenOff = false
        } else if (dismissedUntilNextScreenOff) {
            finish()
            return
        }
        if (!userPresentReceiverRegistered) {
            runCatching {
                ContextCompat.registerReceiver(
                    this,
                    userPresentReceiver,
                    android.content.IntentFilter(Intent.ACTION_USER_PRESENT),
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                userPresentReceiverRegistered = true
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching { setShowWhenLocked(true) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED) }
        }
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            )
        }
        runCatching { LivePttSessionManager.setLockScreenOpen(this, true) }

        showRecentDm = if (LivePttSessionManager.isViewingDmsRestrictedByAdmin) {
            false
        } else {
            runCatching {
                DirectMessageNotificationPrefs.isLockScreenRecentDmEnabled(this)
            }.getOrDefault(true)
        }
        runCatching { refreshLockScreenBackgroundPrefs() }
        runCatching { DirectMessageNotificationHelper.ensureRecentDmLoaded(this) }
        DirectMessageNotificationHelper.recentDmForLockScreen.value?.let { cached ->
            if (recentDms.isEmpty()) {
                recentDms = listOf(cached)
                selectedDmThreadId = cached.threadId
            }
        }
        startRecentDmsSnapshotListener()
        runCatching { LivePttSessionManager.syncAudioPrefs(this) }
        runCatching {
            val uid = Firebase.auth.currentUser?.uid.orEmpty()
            if (uid.isNotBlank()) {
                LivePttSessionManager.loadAlwaysPttThreadsForUser(this, uid)
            }
        }
        warmUpSpeechRecognizers()

        // Ensure voice-to-text messages sent through the main lock-screen PTT button also appear
        // immediately on the Recent DM box.
        activityScope.launch {
            LivePttSessionManager.vttMessageSentEvents.collect { (sentThreadId, sentText) ->
                applySentMessageToRecentDm(threadId = sentThreadId, spokenText = sentText)
            }
        }

        activityScope.launch {
            LivePttSessionManager.alwaysPttAutoConnectedEvents.collect { statusMsg ->
                replyFeedbackIsError = false
                replyFeedbackMessage = statusMsg
            }
        }

        activityScope.launch {
            LivePttSessionManager.pttSpamAlertEvents.collect { event ->
                pttSpamAlertDialog = event
                replyFeedbackIsError = true
                replyFeedbackMessage = event.message
            }
        }

        activityScope.launch {
            LivePttSessionManager.directVoiceNoteSentEvents.collect { event ->
                replyFeedbackIsError = false
                replyFeedbackMessage = "Voice note sent (${formatVoiceDuration(event.durationSec)})"
                applySentMessageToRecentDm(
                    threadId = event.threadId,
                    spokenText = event.previewText,
                    messageId = event.messageId,
                    audioBase64 = event.audioBase64,
                    audioDurationSec = event.durationSec,
                    threadTitleOverride = event.targetLabel,
                    isGroupOverride = event.isGroup,
                    participantCountOverride = event.participantCount,
                    timestampMillisOverride = event.timestampMillis
                )
            }
        }

        activityScope.launch {
            LivePttSessionManager.voiceNoteErrorEvents.collect { errMsg ->
                replyFeedbackIsError = true
                replyFeedbackMessage = errMsg
            }
        }

        setContent {
            val liveDisplayNamesByUserId by LiveDisplayNameRegistry.namesFlow.collectAsStateWithLifecycle()
            val disguisedAdminUserIds by LiveDisplayNameRegistry.disguisedAdminIdsFlow.collectAsStateWithLifecycle()
            val effectiveStaffTiersByUserId by LiveDisplayNameRegistry.effectiveTiersFlow.collectAsStateWithLifecycle()
            val proUserIds by LiveDisplayNameRegistry.proUserIdsFlow.collectAsStateWithLifecycle()
            val vipBadgeUserIds by LiveDisplayNameRegistry.vipBadgeUserIdsFlow.collectAsStateWithLifecycle()
            val customNameColorsByUserId by LiveDisplayNameRegistry.customNameColorsFlow.collectAsStateWithLifecycle()

            CompositionLocalProvider(
                LocalLiveDisplayNamesByUserId provides liveDisplayNamesByUserId,
                LocalDisguisedAdminUserIds provides disguisedAdminUserIds,
                LocalEffectiveStaffTiersByUserId provides effectiveStaffTiersByUserId,
                LocalProUserIds provides proUserIds,
                LocalVipBadgeUserIds provides vipBadgeUserIds,
                LocalCustomNameColors provides customNameColorsByUserId
            ) {
            val effectiveLockBgPreset = remember(lockScreenBgPresetId, isLockScreenCustomBgUnlocked) {
                val requested = LockScreenBackgroundPreset.fromId(lockScreenBgPresetId)
                if (requested.requiresPro && !isLockScreenCustomBgUnlocked) {
                    LockScreenBackgroundPreset.MIDNIGHT_NAVY
                } else {
                    requested
                }
            }
            val isDarkLockCanvas = remember(effectiveLockBgPreset, lockScreenBgPhotoBase64, matchedAppTheme) {
                (effectiveLockBgPreset == LockScreenBackgroundPreset.CUSTOM_PHOTO && lockScreenBgPhotoBase64.isNotBlank()) ||
                    (effectiveLockBgPreset != LockScreenBackgroundPreset.MATCH_APP_THEME) ||
                    matchedAppTheme.isDark
            }
            VoxStageTheme(
                themeOption = matchedAppTheme,
                forceDarkStatusBarBackground = isDarkLockCanvas
            ) {
                val playingVoiceMessageId by lockScreenVoicePlayer.playingMessageId.collectAsStateWithLifecycle()
                val voicePlaybackProgress by lockScreenVoicePlayer.progressFraction.collectAsStateWithLifecycle()
                LockScreenPttContent(
                    contentState = LockScreenPttContentState(
                        isPreviewLaunch = isPreviewLaunch,
                        showRecentDm = showRecentDm,
                        isControlsLocked = isControlsLocked,
                        lockScreenBgPresetId = lockScreenBgPresetId,
                        lockScreenBgPhotoBase64 = lockScreenBgPhotoBase64,
                        isLockScreenCustomBgUnlocked = isLockScreenCustomBgUnlocked,
                        lockScreenLayoutId = lockScreenLayoutId,
                        isLockScreenLayoutsUnlocked = isLockScreenLayoutsUnlocked,
                        matchedAppTheme = matchedAppTheme,
                        matchedAppLayout = matchedAppLayout,
                        recentDms = recentDms,
                        selectedDmThreadId = selectedDmThreadId,
                        isUserPinnedDm = isUserPinnedDm,
                        isDmReplySelected = isDmReplySelected,
                        typingReplyTargetDm = typingReplyTargetDm,
                        newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds,
                        isDictating = isDictating,
                        isSendingReply = isSendingReply,
                        liveTranscript = liveTranscript,
                        replyFeedbackMessage = replyFeedbackMessage,
                        replyFeedbackIsError = replyFeedbackIsError,
                        currentUserId = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty(),
                        reactionsByThreadId = reactionsByThreadId,
                        messageHistoryByThreadId = messageHistoryByThreadId,
                        isReactingToDm = isReactingToDm,
                        isModifyingOwnMessage = isModifyingOwnMessage,
                        isVolumeAdjustMode = isVolumeAdjustMode,
                        phoneVolumePercent = phoneVolumePercent,
                        isOutgoingVoiceCallRinging = !lockScreenOutgoingCallThreadId.isNullOrBlank(),
                        outgoingVoiceCallPeerName = lockScreenOutgoingCallPeerName,
                        isVoiceCallBusy = isLockScreenVoiceCallBusy,
                        playingVoiceMessageId = playingVoiceMessageId,
                        voicePlaybackProgress = voicePlaybackProgress
                    ),
                    contentActions = LockScreenPttContentActions(
                        onSelectLockScreenLayout = { option ->
                            if (!option.requiresVipProOrStaff || isLockScreenLayoutsUnlocked) {
                                lockScreenLayoutId = option.id
                                DirectMessageNotificationPrefs.setLockScreenLayoutId(this, option.id)
                                LivePttSessionManager.triggerPttHaptic(this)
                            }
                        },
                        onSelectLockScreenBgPreset = { preset ->
                            if (!preset.requiresPro || isLockScreenCustomBgUnlocked) {
                                lockScreenBgPresetId = preset.id
                                DirectMessageNotificationPrefs.setLockScreenBgPresetId(this, preset.id)
                                LivePttSessionManager.triggerPttHaptic(this)
                            }
                        },
                        onToggleShowRecentDm = {
                            LivePttSessionManager.triggerPttHaptic(this)
                            when {
                                isControlsLocked -> {
                                    isControlsLocked = false
                                    showRecentDm = true
                                    DirectMessageNotificationPrefs.setLockScreenRecentDmEnabled(this, true)
                                }
                                showRecentDm -> {
                                    showRecentDm = false
                                    DirectMessageNotificationPrefs.setLockScreenRecentDmEnabled(this, false)
                                    cancelDictation()
                                    isUserPinnedDm = false
                                    isDmReplySelected = false
                                    typingReplyTargetDm = null
                                }
                                else -> {
                                    isControlsLocked = true
                                    showRecentDm = true
                                    DirectMessageNotificationPrefs.setLockScreenRecentDmEnabled(this, true)
                                    cancelDictation()
                                    isUserPinnedDm = false
                                    isDmReplySelected = false
                                    typingReplyTargetDm = null
                                    isVolumeAdjustMode = false
                                    LivePttSessionManager.setLockScreenVolumeAdjustActive(false)
                                }
                            }
                        },
                        onShowRecentDm = {
                            if (!isControlsLocked) {
                                showRecentDm = true
                                DirectMessageNotificationPrefs.setLockScreenRecentDmEnabled(this, true)
                            }
                        },
                        onToggleSelectRecentDm = { dm ->
                            if (dm?.voxOfficial == true) {
                                isDmReplySelected = false
                                replyFeedbackIsError = false
                                replyFeedbackMessage = "Official VOX update messages are read-only."
                            } else {
                                if (isDictating) cancelDictation()
                                replyFeedbackMessage = null
                                replyFeedbackIsError = false
                                liveTranscript = ""
                                isDmReplySelected = !isDmReplySelected
                                if (isDmReplySelected && dm != null) {
                                    ensureDmPinnedInList(dm)
                                    selectedDmThreadId = dm.threadId
                                    isUserPinnedDm = true
                                    newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds - dm.threadId
                                    loadLatestMessageReactionsForThread(dm.threadId, isGroup = dm.isGroup)
                                    LivePttSessionManager.triggerPttHaptic(this)
                                }
                            }
                        },
                        onSetTypingReplyTarget = { target ->
                            typingReplyTargetDm = target
                            if (target != null && !target.voxOfficial) {
                                ensureDmPinnedInList(target)
                                selectedDmThreadId = target.threadId
                                isUserPinnedDm = true
                                isDmReplySelected = true
                                newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds - target.threadId
                                loadLatestMessageReactionsForThread(target.threadId, isGroup = target.isGroup)
                            }
                        },
                        onSelectDmThread = { dm ->
                            selectDmForQuickReply(dm)
                        },
                        onCycleDm = { delta ->
                            cycleRecentDm(delta)
                        },
                        onSendQuickTextReply = { dm, quickText ->
                            if (dm.voxOfficial) {
                                replyFeedbackIsError = false
                                replyFeedbackMessage = "Official VOX update messages are read-only."
                            } else if (!isSendingReply) {
                                sendVoiceToTextDmReply(dm, quickText, isQuickText = true)
                            }
                        },
                        onStartVoiceToTextReply = { dm ->
                            if (dm.voxOfficial) {
                                replyFeedbackIsError = false
                                replyFeedbackMessage = "Official VOX update messages are read-only."
                            } else {
                                startVoiceToTextDictation(dm)
                            }
                        },
                        onStopVoiceToTextReply = { keepListeningIfNotReady ->
                            stopVoiceToTextDictation(keepListeningIfNotReady = keepListeningIfNotReady)
                        },
                        onCancelDictation = {
                            if (isDictating) cancelDictation()
                        },
                        onShowReadOnlyNotice = {
                            replyFeedbackIsError = false
                            replyFeedbackMessage = "Official VOX update messages are read-only."
                        },
                        onMarkDmViewed = { dm ->
                            newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds - dm.threadId
                            markLockScreenDmAsRead(dm)
                            loadLatestMessageReactionsForThread(dm.threadId, isGroup = dm.isGroup)
                        },
                        onRefreshRecentDms = { incomingThreadId ->
                            if (!incomingThreadId.isNullOrBlank() &&
                                isDmSelectionLocked() &&
                                incomingThreadId != (selectedDmThreadId ?: typingReplyTargetDm?.threadId)
                            ) {
                                newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds + incomingThreadId
                            }
                            refreshRecentDmFromFirestoreIfNeeded(preferIncomingThreadId = incomingThreadId)
                        },
                        onReactToDm = { dm, emoji, targetMessageId ->
                            reactToLockScreenDm(dm, emoji, targetMessageId)
                        },
                        onPinDmForEdit = { dm ->
                            ensureDmPinnedInList(dm)
                            selectedDmThreadId = dm.threadId
                            isUserPinnedDm = true
                            newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds - dm.threadId
                        },
                        onEditOwnMessage = { dm, item, updatedText, onDone ->
                            editLockScreenOwnMessage(dm, item, updatedText, onDone)
                        },
                        onDeleteOwnMessage = { dm, item, onDone ->
                            deleteLockScreenOwnMessage(dm, item, onDone)
                        },
                        onToggleVolumeAdjustMode = {
                            updateVolumeAdjustMode(!isVolumeAdjustMode)
                        },
                        onStepPhoneVolume = { direction ->
                            stepPhoneVolume(direction)
                        },
                        onSetPhoneVolumePercent = { percent ->
                            applyPhoneVolumePercent(percent)
                        },
                        onConnectPttLive = { threadId, peerName ->
                            connectPttLiveForTarget(threadId, peerName)
                        },
                        onDisconnectPttLive = { threadId ->
                            LivePttSessionManager.triggerPttHaptic(this)
                            LivePttSessionManager.endPttSessionAndDisableInThread(
                                context = this,
                                threadId = threadId,
                                disconnectAllDmThreads = false,
                                notifyDmUsers = true
                            )
                            replyFeedbackIsError = false
                            replyFeedbackMessage = "Disconnected from Live PTT."
                        },
                        onToggleVoiceCall = { threadId, peerName ->
                            toggleLockScreenVoiceCall(threadId, peerName)
                        },
                        onTogglePlayVoiceNote = { item -> togglePlayLockScreenVoiceNote(item) },
                        onOpenPhoto = { item -> openLockScreenPhoto(item) },
                        onOpenViewOnceSnap = { item -> openLockScreenViewOnceSnap(item) },
                        onOpenVideo = { item -> openLockScreenVideo(item) },
                        onStartVoiceNote = { startLockScreenVoiceNoteRecording() },
                        onStopVoiceNote = { stopLockScreenVoiceNoteRecording() },
                        onCancelVoiceNote = { cancelLockScreenVoiceNoteRecording() },
                        onSelectAudioOutputRoute = { route -> selectLockScreenAudioOutputRoute(route) },
                        onCycleAudioOutputRoute = { cycleLockScreenAudioOutputRoute() },
                        onSendPingKnock = { targetDm -> sendLockScreenPingKnock(targetDm) },
                        onReplyToPingKnock = { dm, isGoAhead -> replyToLockScreenPingKnock(dm, isGoAhead) },
                        onClose = { dismissLockScreenUntilNextScreenOff() }
                    )
                )
                val observedLoudspeaker by LivePttSessionManager.isLoudspeakerEnabled.collectAsStateWithLifecycle()
                val observedAudioRoute by AudioOutputRouteManager.currentRoute.collectAsStateWithLifecycle()
                val observedPttConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
                val observedLockScreenDnd by LivePttSessionManager.isLockScreenDndEnabled.collectAsStateWithLifecycle()
                val dndMissedSummary by DirectMessageNotificationHelper.dndMissedSummaryToShow.collectAsStateWithLifecycle()
                LaunchedEffect(observedLoudspeaker, observedAudioRoute, observedPttConnected) {
                    refreshPhoneVolumePercent()
                }
                LaunchedEffect(Unit) {
                    PingKnockManager.pingAcceptedTarget.collect { accepted ->
                        val matching = recentDms.firstOrNull { it.threadId == accepted.threadId }
                            ?: LockScreenRecentDm(
                                threadId = accepted.threadId,
                                threadTitle = accepted.peerName,
                                senderId = "",
                                senderName = accepted.peerName,
                                messageText = PingKnockManager.PING_ACCEPTED_REPLY_TEXT,
                                timestampMillis = accepted.timestampMillis
                            )
                        selectDmForQuickReply(matching)
                        replyFeedbackIsError = false
                        replyFeedbackMessage = "✅ ${accepted.peerName}: 10-4, go ahead — ready to talk!"
                    }
                }
                if (!observedLockScreenDnd && dndMissedSummary.isNotEmpty()) {
                    com.example.ui.components.DndMissedSummaryDialog(
                        items = dndMissedSummary,
                        onDismiss = { DirectMessageNotificationHelper.dismissDndMissedSummary(this) }
                    )
                }
                pttSpamAlertDialog?.let { spamEvent ->
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { pttSpamAlertDialog = null },
                        title = {
                            Text(
                                text = spamEvent.title,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (spamEvent.isSuspended) Color(0xFFFF6B6B) else Color(0xFFFFB74D)
                            )
                        },
                        text = {
                            Text(
                                text = spamEvent.message,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            androidx.compose.material3.Button(
                                onClick = { pttSpamAlertDialog = null },
                                modifier = Modifier.testTag("lockscreen_ptt_spam_ok_button")
                            ) {
                                Text("Understood")
                            }
                        }
                    )
                }
                activeLockScreenPhotoItem?.let { photoItem ->
                    LockScreenPhotoViewerDialog(
                        item = photoItem,
                        onDismiss = { activeLockScreenPhotoItem = null }
                    )
                }
                activeLockScreenVideoItem?.let { videoItem ->
                    com.example.ui.components.DmQuickVideoPlayerDialog(
                        message = videoItem.toDirectMessage(),
                        onFinishViewing = { selectedEmoji ->
                            consumeLockScreenViewOnceSnap(videoItem, selectedEmoji)
                        }
                    )
                }
                activeLockScreenViewOnceItem?.let { snapItem ->
                    com.example.ui.components.DmViewOnceSnapViewerDialog(
                        message = snapItem.toDirectMessage(),
                        onFinishViewing = { selectedEmoji ->
                            consumeLockScreenViewOnceSnap(snapItem, selectedEmoji)
                        }
                    )
                }
                BackHandler {
                    dismissLockScreenUntilNextScreenOff()
                }
            }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        startRecentDmsSnapshotListener()
    }

    override fun onResume() {
        super.onResume()
        startRecentDmsSnapshotListener()
        runCatching { LivePttSessionManager.setLockScreenOpen(this, true) }
        val isManualOrPreview = isPreviewLaunch || intent?.getBooleanExtra(EXTRA_MANUAL_LAUNCH, false) == true
        runCatching {
            com.example.notifications.PresenceCoordinator.onScreenOrLockscreenOpened(
                context = this,
                openedExplicitly = isManualOrPreview
            )
        }
        runCatching { refreshLockScreenBackgroundPrefs() }
        runCatching {
            val uid = Firebase.auth.currentUser?.uid.orEmpty()
            if (uid.isNotBlank()) {
                LivePttSessionManager.loadAlwaysPttThreadsForUser(this, uid)
            }
        }
        runCatching {
            AudioOutputRouteManager.ensureInitialized(this)
            AudioOutputRouteManager.refreshAvailableDevices(this)
        }
        refreshPhoneVolumePercent()
        warmUpSpeechRecognizers()
    }

    private fun selectLockScreenAudioOutputRoute(route: AudioOutputRoute) {
        AudioOutputRouteManager.ensureInitialized(this)
        val btAvailable = AudioOutputRouteManager.refreshAvailableDevices(this)
        LivePttSessionManager.triggerPttHaptic(this)
        if (route == AudioOutputRoute.BLUETOOTH && !btAvailable) {
            replyFeedbackIsError = false
            replyFeedbackMessage = "Connect a Bluetooth headset to route speaker & mic through Bluetooth."
            return
        }
        val applied = AudioOutputRouteManager.setRoute(this, route)
        refreshPhoneVolumePercent()
        replyFeedbackIsError = false
        replyFeedbackMessage = when (applied) {
            AudioOutputRoute.SPEAKER -> "Audio switched to Loudspeaker"
            AudioOutputRoute.EARPIECE -> "Audio switched to Phone Speaker"
            AudioOutputRoute.BLUETOOTH -> if (AudioOutputRouteManager.hasBluetoothCommunicationDevice(this)) {
                "Bluetooth active — speaker & mic routed to headset"
            } else {
                "Bluetooth speaker active"
            }
        }
    }

    private fun cycleLockScreenAudioOutputRoute() {
        AudioOutputRouteManager.ensureInitialized(this)
        LivePttSessionManager.triggerPttHaptic(this)
        val switched = AudioOutputRouteManager.cycleRoute(this)
        refreshPhoneVolumePercent()
        replyFeedbackIsError = false
        replyFeedbackMessage = when (switched) {
            AudioOutputRoute.SPEAKER -> "Audio switched to Loudspeaker"
            AudioOutputRoute.EARPIECE -> "Audio switched to Phone Speaker"
            AudioOutputRoute.BLUETOOTH -> if (AudioOutputRouteManager.hasBluetoothCommunicationDevice(this)) {
                "Bluetooth active — speaker & mic routed to headset"
            } else {
                "Bluetooth speaker active"
            }
        }
    }

    private fun warmUpSpeechRecognizers() {
        if (isFinishing || isDestroyed) return
        runCatching { LivePttSessionManager.warmUpPttSpeechRecognizer(this) }
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic && !isDictating && FastSpeechCaptureHelper.isAnyInlineRecognitionAvailable(applicationContext)) {
            val preferOnDevice = FastSpeechCaptureHelper.shouldPreferOnDevice(applicationContext)
            runCatching {
                val recognizer = ensureSpeechRecognizer(
                    useOnDevice = preferOnDevice,
                    forceRecreate = !dictationLastEndedCleanly
                )
                FastSpeechCaptureHelper.prebindAndVerifySupport(
                    context = applicationContext,
                    recognizer = recognizer,
                    isOnDeviceRecognizer = preferOnDevice,
                    onOnDeviceLocaleUnavailable = {
                        if (!isFinishing && !isDestroyed && !isDictating &&
                            FastSpeechCaptureHelper.isDefaultRecognitionAvailable(applicationContext)
                        ) {
                            runCatching {
                                val fallback = ensureSpeechRecognizer(
                                    useOnDevice = false,
                                    forceRecreate = true
                                )
                                FastSpeechCaptureHelper.prebindAndVerifySupport(
                                    context = applicationContext,
                                    recognizer = fallback,
                                    isOnDeviceRecognizer = false
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isPreviewLaunch = intent.getBooleanExtra(EXTRA_PREVIEW_MODE, false) == true
        val isManualLaunch = intent.getBooleanExtra(EXTRA_MANUAL_LAUNCH, false) == true
        isManualLaunchSession = isManualLaunch
        if (isPreviewLaunch || isManualLaunch) {
            dismissedUntilNextScreenOff = false
        } else if (dismissedUntilNextScreenOff) {
            dismissLockScreenUntilNextScreenOff()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching { setShowWhenLocked(true) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED) }
        }
        runCatching { LivePttSessionManager.setLockScreenOpen(this, true) }
        if (!isControlsLocked) {
            showRecentDm = runCatching {
                DirectMessageNotificationPrefs.isLockScreenRecentDmEnabled(this)
            }.getOrDefault(true)
        }
        runCatching { refreshLockScreenBackgroundPrefs() }
        runCatching { DirectMessageNotificationHelper.ensureRecentDmLoaded(this) }
        refreshRecentDmFromFirestoreIfNeeded()
        runCatching { LivePttSessionManager.syncAudioPrefs(this) }
        warmUpSpeechRecognizers()
    }

    private fun startRecentDmsSnapshotListener() {
        if (recentDmsSnapshotListener != null || isFinishing || isDestroyed) return
        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        val appContext = applicationContext
        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        recentDmsSnapshotListener = db.collection("directThreads")
            .whereArrayContains("participantIds", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.w(TAG, "Lock screen recent DMs live listener error", error)
                    return@addSnapshotListener
                }
                if (snap == null || isFinishing || isDestroyed) return@addSnapshotListener
                val threads = snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
                processDirectThreadsSnapshot(threads = threads, uid = uid, preferIncomingThreadId = null)
            }
    }

    private fun stopRecentDmsSnapshotListener() {
        runCatching { recentDmsSnapshotListener?.remove() }
        recentDmsSnapshotListener = null
        recentDmsProcessJob?.cancel()
        recentDmsProcessJob = null
    }

    private fun refreshRecentDmFromFirestoreIfNeeded(preferIncomingThreadId: String? = null) {
        val appContext = applicationContext
        if (recentDmsSnapshotListener == null) {
            startRecentDmsSnapshotListener()
        }
        activityScope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val snap = db.collection("directThreads")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val threads = snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
                processDirectThreadsSnapshot(
                    threads = threads,
                    uid = uid,
                    preferIncomingThreadId = preferIncomingThreadId
                )
            }
        }
    }

    private fun processDirectThreadsSnapshot(
        threads: List<DirectThread>,
        uid: String,
        preferIncomingThreadId: String?
    ) {
        val appContext = applicationContext
        val pinnedThreadIdSnapshot = selectedDmThreadId ?: typingReplyTargetDm?.threadId ?: dictationTargetDm?.threadId
        recentDmsProcessJob?.cancel()
        recentDmsProcessJob = activityScope.launch(Dispatchers.IO) {
            runCatching {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val eligibleThreads = threads
                    .filter { thread ->
                        thread.id.isNotBlank() &&
                            !thread.hasAnyBlock() &&
                            !thread.isUserKicked(uid)
                    }
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }

                val baseTopThreads = eligibleThreads.take(3)
                val pinnedOutsideTop = pinnedThreadIdSnapshot?.takeIf { id ->
                    id.isNotBlank() && baseTopThreads.none { it.id == id }
                }?.let { id -> eligibleThreads.firstOrNull { it.id == id } }
                val topThreads = if (pinnedOutsideTop != null) {
                    (baseTopThreads.take(2) + pinnedOutsideTop).distinctBy { it.id }
                } else {
                    baseTopThreads
                }
                val activePttThreadId = LivePttSessionManager.activeThreadId.value
                    ?: LivePttSessionManager.getSavedLastThreadId(appContext).takeIf { it.isNotBlank() }
                val activePttThread = activePttThreadId?.let { id ->
                    eligibleThreads.firstOrNull { it.id == id }
                }
                val peerIdsToLookup = ((topThreads + listOfNotNull(activePttThread))
                    .flatMap { thread ->
                        when {
                            thread.voxOfficial -> emptyList()
                            thread.isGroupConversation() -> {
                                buildList {
                                    thread.effectiveLastSenderId().takeIf { it.isNotBlank() }?.let(::add)
                                    addAll(thread.participantIds.filter { it.isNotBlank() }.take(12))
                                }
                            }
                            else -> listOfNotNull(
                                thread.otherUserId(uid).takeIf { it.isNotBlank() },
                                thread.effectiveLastSenderId().takeIf { it.isNotBlank() }
                            )
                        }
                    } + uid)
                    .distinct()

                val missingPeerIds = peerIdsToLookup.filter { !cachedDirectoryByUid.containsKey(it) }
                if (missingPeerIds.isNotEmpty()) {
                    val fetched = coroutineScope {
                        missingPeerIds.map { peerId ->
                            async(Dispatchers.IO) {
                                val entry = runCatching {
                                    db.collection("userDirectory").document(peerId).get().await()
                                        .toObject(DirectoryEntry::class.java)
                                }.getOrNull()
                                if (entry != null) {
                                    val normalized = if (entry.userId.isBlank()) entry.copy(userId = peerId) else entry
                                    peerId to normalized
                                } else {
                                    null
                                }
                            }
                        }.awaitAll().filterNotNull().toMap()
                    }
                    cachedDirectoryByUid.putAll(fetched)
                    if (fetched.isNotEmpty()) {
                        LiveDisplayNameRegistry.mergeDirectoryEntries(fetched.values)
                    }
                }
                val directoryByUid: Map<String, DirectoryEntry> = peerIdsToLookup
                    .mapNotNull { id -> cachedDirectoryByUid[id]?.let { id to it } }
                    .toMap()

                val nowMs = System.currentTimeMillis()
                val latestIncoming = eligibleThreads.firstOrNull { thread ->
                    val ts = thread.updatedAt?.toDate()?.time ?: 0L
                    val notExpired = thread.isUnreadFor(uid) || ts == 0L || (nowMs - ts) < DirectMessage.DEFAULT_SELF_DELETE_MILLIS
                    val senderId = thread.effectiveLastSenderId()
                    notExpired &&
                        senderId.isNotBlank() &&
                        senderId != uid &&
                        thread.lastMessageText.isNotBlank()
                }
                if (latestIncoming != null && DirectMessageNotificationHelper.recentDmForLockScreen.value == null) {
                    val latestIsGroup = latestIncoming.isGroupConversation()
                    val latestSenderId = latestIncoming.effectiveLastSenderId()
                    val latestPeerId = if (latestIsGroup) {
                        latestSenderId
                    } else {
                        latestIncoming.otherUserId(uid)
                    }
                    val latestDir = directoryByUid[latestPeerId]
                    val resolvedLatestName = latestDir?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
                    val resolvedLatestTier = latestDir?.tierEnum()
                        ?: LiveDisplayNameRegistry.resolveTier(
                            latestPeerId,
                            if (!latestIsGroup) latestIncoming.otherTier(uid) else StaffTier.USER
                        )
                    DirectMessageNotificationHelper.updateRecentDmFromThread(
                        context = appContext,
                        thread = latestIncoming,
                        currentUserId = uid,
                        resolvedDisplayName = resolvedLatestName,
                        resolvedTier = resolvedLatestTier
                    )
                }

                val mappedDms = topThreads
                    .map { thread ->
                        val isGroupThread = thread.isGroupConversation()
                        val actualSenderId = thread.effectiveLastSenderId()
                        val ts = thread.updatedAt?.toDate()?.time ?: 0L
                        val isPreviewExpired = !thread.voxOfficial &&
                            !thread.isUnreadFor(uid) &&
                            ts > 0L &&
                            (nowMs - ts) >= DirectMessage.DEFAULT_SELF_DELETE_MILLIS
                        val rawLast = if (isPreviewExpired) "" else thread.lastMessageText.trim()
                        val formattedPreview = when {
                            rawLast.isBlank() -> "Tap to send a quick reply"
                            actualSenderId == uid -> "You: $rawLast"
                            else -> rawLast
                        }
                        val peerUid = when {
                            thread.voxOfficial -> ""
                            isGroupThread -> actualSenderId.takeIf { it.isNotBlank() && it != uid }.orEmpty()
                            else -> thread.otherUserId(uid)
                        }
                        val peerDir = directoryByUid[peerUid]
                        val actualSenderDir = directoryByUid[actualSenderId]
                        val resolvedPeerName = peerDir?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
                            ?: peerUid.takeIf { it.isNotBlank() }?.let { LiveDisplayNameRegistry.resolveOrNull(it) }
                        val resolvedActualSenderName = actualSenderDir?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
                            ?: actualSenderId.takeIf { it.isNotBlank() }?.let { LiveDisplayNameRegistry.resolveOrNull(it) }
                        val resolvedPeerTier = when {
                            thread.voxOfficial || isGroupThread -> StaffTier.USER
                            peerDir != null -> peerDir.tierEnum()
                            peerUid.isNotBlank() -> LiveDisplayNameRegistry.resolveTier(peerUid, thread.otherTier(uid))
                            else -> thread.otherTier(uid)
                        }
                        val effectiveSenderId = if (rawLast.isBlank() && !isGroupThread && !thread.voxOfficial) {
                            peerUid
                        } else {
                            actualSenderId
                        }
                        val resolvedSenderTier = when {
                            thread.voxOfficial -> StaffTier.USER
                            rawLast.isBlank() && !isGroupThread -> resolvedPeerTier
                            actualSenderId.isNotBlank() -> actualSenderDir?.tierEnum()
                                ?: LiveDisplayNameRegistry.resolveTier(
                                    actualSenderId,
                                    if (!isGroupThread && actualSenderId != uid) thread.otherTier(uid) else StaffTier.USER
                                )
                            peerDir != null -> peerDir.tierEnum()
                            !isGroupThread -> thread.otherTier(uid)
                            else -> StaffTier.USER
                        }
                        val isGiftReceived = thread.isGiftReceivedThread()
                        val rawContactTitle = when {
                            isGiftReceived -> DirectThread.GIFT_RECEIVED_TITLE
                            thread.voxOfficial -> "VOX"
                            isGroupThread -> thread.lockScreenGroupTitle(uid) { pid, name ->
                                FriendCustomizationPrefs.resolveDisplayName(appContext, pid, name)
                            }.ifBlank { "Group DM" }
                            !resolvedPeerName.isNullOrBlank() -> resolvedPeerName
                            else -> thread.otherName(uid).ifBlank { "Private Message" }
                        }
                        val contactTitle = if (!thread.voxOfficial && !isGroupThread && peerUid.isNotBlank()) {
                            FriendCustomizationPrefs.resolveDisplayName(appContext, peerUid, rawContactTitle)
                        } else {
                            rawContactTitle
                        }
                        val rawDisplaySender = when {
                            isGiftReceived -> DirectThread.GIFT_RECEIVED_TITLE
                            thread.voxOfficial -> "VOX"
                            rawLast.isBlank() -> if (isGroupThread) contactTitle else contactTitle
                            actualSenderId == uid -> "You"
                            isGroupThread && actualSenderId.isNotBlank() ->
                                resolvedActualSenderName
                                    ?: thread.resolveLastSenderName(uid).ifBlank { "Member" }
                            isGroupThread -> "Member"
                            else -> contactTitle
                        }
                        val displaySender = if (
                            !thread.voxOfficial &&
                            effectiveSenderId.isNotBlank() &&
                            effectiveSenderId != uid &&
                            !rawDisplaySender.equals("Hidden Member", ignoreCase = true)
                        ) {
                            FriendCustomizationPrefs.resolveDisplayName(appContext, effectiveSenderId, rawDisplaySender)
                        } else {
                            rawDisplaySender
                        }
                        LockScreenRecentDm(
                            threadId = thread.id,
                            senderId = effectiveSenderId,
                            senderName = displaySender,
                            threadTitle = contactTitle,
                            messageText = formattedPreview.take(500),
                            timestampMillis = ts,
                            isGroup = isGroupThread,
                            voxOfficial = thread.voxOfficial,
                            senderTier = resolvedSenderTier.name,
                            peerTier = resolvedPeerTier.name,
                            peerUserId = peerUid,
                            participantCount = thread.participantIds.size.coerceAtLeast(if (isGroupThread) 3 else 2)
                        )
                    }

                if (mappedDms.isNotEmpty() || localSentOverridesByThreadId.isNotEmpty()) {
                    launch(Dispatchers.Main.immediate) {
                        if (isFinishing || isDestroyed) return@launch
                        runCatching {
                        val mergeNowMs = System.currentTimeMillis()
                        // Prune stale local sent overrides older than 60s
                        val iter = localSentOverridesByThreadId.entries.iterator()
                        while (iter.hasNext()) {
                            val entry = iter.next()
                            if (mergeNowMs - entry.value.timestampMillis > 60_000L) {
                                localSentHistoryItemByThreadId.remove(entry.key)
                                iter.remove()
                            }
                        }

                        val existingByThreadId = recentDms.associateBy { it.threadId }
                        val mergedList = mappedDms.map { serverDm ->
                            val localSent = localSentOverridesByThreadId[serverDm.threadId]
                            val existing = existingByThreadId[serverDm.threadId]
                            if (localSent != null) {
                                val serverCaughtUp = serverDm.timestampMillis >= localSent.timestampMillis - 2_000L &&
                                    (serverDm.senderId == uid || serverDm.timestampMillis > localSent.timestampMillis + 2_000L)
                                if (serverCaughtUp) {
                                    localSentOverridesByThreadId.remove(serverDm.threadId)
                                    localSentHistoryItemByThreadId.remove(serverDm.threadId)
                                    serverDm
                                } else {
                                    // Preserve fresh local sent VTT message against stale Firestore cache/lag,
                                    // while still picking up resolved group title & participant metadata from serverDm.
                                    serverDm.copy(
                                        senderId = localSent.senderId,
                                        senderName = localSent.senderName,
                                        senderTier = localSent.senderTier,
                                        messageText = localSent.messageText,
                                        timestampMillis = maxOf(serverDm.timestampMillis, localSent.timestampMillis)
                                    )
                                }
                            } else if (existing != null &&
                                existing.senderId == serverDm.senderId &&
                                existing.messageText == serverDm.messageText &&
                                existing.timestampMillis > 0L
                            ) {
                                // Keep original message timestamp stable across non-message metadata updates
                                serverDm.copy(timestampMillis = existing.timestampMillis)
                            } else {
                                serverDm
                            }
                        }.toMutableList()

                        // Ensure any fresh local sent override whose thread wasn't in topThreads stays visible.
                        localSentOverridesByThreadId.values.forEach { localOnly ->
                            if (mergedList.none { it.threadId == localOnly.threadId }) {
                                mergedList.add(0, localOnly)
                            }
                        }

                        val selectionLocked = isDmSelectionLocked()
                        val lockedThreadId = selectedDmThreadId
                            ?: typingReplyTargetDm?.threadId
                            ?: dictationTargetDm?.threadId

                        // If the user has a DM selected/locked (for VTT or keyboard reply), never drop
                        // that thread from the list even if a burst of messages pushed it down.
                        if (selectionLocked && !lockedThreadId.isNullOrBlank() &&
                            mergedList.none { it.threadId == lockedThreadId }
                        ) {
                            val preserved = existingByThreadId[lockedThreadId]
                                ?: typingReplyTargetDm?.takeIf { it.threadId == lockedThreadId }
                                ?: dictationTargetDm?.takeIf { it.threadId == lockedThreadId }
                            if (preserved != null) {
                                mergedList.add(preserved)
                            }
                        }

                        // Flag other threads that received a new incoming message while selection is locked
                        // so the user sees a subtle indicator without being pulled off their selected user.
                        if (selectionLocked && !lockedThreadId.isNullOrBlank()) {
                            val newlyArrivedOtherIds = mergedList.mapNotNull { updated ->
                                val prev = existingByThreadId[updated.threadId]
                                val isOther = updated.threadId != lockedThreadId
                                val isIncoming = updated.senderId.isNotBlank() && updated.senderId != uid
                                val changed = prev != null &&
                                    (prev.messageText != updated.messageText || prev.senderId != updated.senderId)
                                if (isOther && isIncoming && changed) updated.threadId else null
                            }
                            if (newlyArrivedOtherIds.isNotEmpty()) {
                                newMsgWhileLockedThreadIds = newMsgWhileLockedThreadIds + newlyArrivedOtherIds
                            }
                        }

                        val rawSorted = mergedList.sortedByDescending { it.timestampMillis }
                        val sortedMerged = if (selectionLocked && !lockedThreadId.isNullOrBlank()) {
                            val lockedItem = rawSorted.firstOrNull { it.threadId == lockedThreadId }
                            val topThree = rawSorted.take(3)
                            if (lockedItem != null && topThree.none { it.threadId == lockedThreadId }) {
                                topThree.take(2) + lockedItem
                            } else {
                                topThree
                            }
                        } else {
                            rawSorted.take(3)
                        }
                        if (sortedMerged.isNotEmpty()) {
                            if (sortedMerged != recentDms) {
                                recentDms = sortedMerged
                            }
                            if (selectionLocked && !lockedThreadId.isNullOrBlank()) {
                                // Keep user strictly pinned on their selected DM so incoming messages
                                // never hijack the screen or redirect VTT / keyboard replies.
                                selectedDmThreadId = lockedThreadId
                            } else {
                                val currentId = selectedDmThreadId
                                val preferredIncoming = preferIncomingThreadId
                                    ?.takeIf { id -> id.isNotBlank() && sortedMerged.any { it.threadId == id } }
                                when {
                                    preferredIncoming != null -> {
                                        selectedDmThreadId = preferredIncoming
                                    }
                                    currentId == null || sortedMerged.none { it.threadId == currentId } -> {
                                        selectedDmThreadId = sortedMerged.firstOrNull { !it.voxOfficial }?.threadId
                                            ?: sortedMerged.first().threadId
                                    }
                                }
                            }
                            val activeAfterMerge = sortedMerged.firstOrNull { it.threadId == selectedDmThreadId }
                                ?: sortedMerged.firstOrNull()
                            if (activeAfterMerge != null && activeAfterMerge.threadId.isNotBlank()) {
                                loadLatestMessageReactionsForThread(
                                    threadId = activeAfterMerge.threadId,
                                    isGroup = activeAfterMerge.isGroup
                                )
                            }
                        }
                        }.onFailure { err ->
                            Log.w(TAG, "Failed to merge recent DMs on lock screen", err)
                        }
                    }
                }
            }
        }
    }

    /**
     * Marks a DM thread as read in Firestore (and clears its Android notification) as soon as
     * the user views it on the lock screen.
     */
    private fun markLockScreenDmAsRead(dm: LockScreenRecentDm) {
        if (dm.threadId.isBlank()) return
        val pm = getSystemService(POWER_SERVICE) as? android.os.PowerManager
        if (pm?.isInteractive == false) return
        val dedupeKey = "${dm.threadId}|${dm.senderId}|${dm.messageText.hashCode()}"
        if (!markedReadDmKeys.add(dedupeKey)) return
        val appContext = applicationContext
        // Keep the system notification alive when Smartwatch DM forwarding is enabled so
        // Wear OS / Galaxy Watch / Garmin / Fitbit bridges always receive and mirror the DM.
        if (!DirectMessageNotificationPrefs.isSmartwatchDmEnabled(appContext)) {
            DirectMessageNotificationHelper.cancelThreadNotification(appContext, dm.threadId)
        }
        activityScope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(dm.threadId)
                val thread = threadRef.get().await().toObject(DirectThread::class.java) ?: return@runCatching
                if (!thread.participantIds.contains(uid)) return@runCatching

                val needsClearUnread = thread.unreadByUserIds.contains(uid)
                val globalReceiptsOn = DirectMessageNotificationPrefs.isReadReceiptsEnabled(appContext)
                val allowReceipt = globalReceiptsOn && thread.isReadReceiptsEnabledFor(uid)
                val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                val myLastReadMs = thread.lastReadMillisFor(uid)
                val needsReceiptBump = allowReceipt &&
                    thread.lastMessageSenderId.isNotBlank() &&
                    thread.lastMessageSenderId != uid &&
                    (needsClearUnread || myLastReadMs < threadUpdatedMs)
                val needsAckPriorityChirp = thread.hasActivePriorityChirpFor(uid)

                if (!needsClearUnread && !needsReceiptBump && !needsAckPriorityChirp) {
                    return@runCatching
                }

                // Do NOT overwrite thread.updatedAt when marking read, otherwise serverTimestamp
                // bumps updatedAt forward and makes the already-seen DM look like a new message.
                val updates = mutableMapOf<String, Any>(
                    "unreadByUserIds" to thread.unreadByUserIds.filter { it != uid }
                )
                if (allowReceipt && !thread.hasAnyBlock()) {
                    val updatedMap = thread.readTimestampsByUserId.toMutableMap()
                    updatedMap[uid] = maxOf(System.currentTimeMillis(), threadUpdatedMs + 1L)
                    updates["readTimestampsByUserId"] = updatedMap
                }
                if (needsAckPriorityChirp) {
                    updates["lastPriorityChirpAcknowledgedBy"] =
                        (thread.lastPriorityChirpAcknowledgedBy + uid).distinct().take(20)
                }
                threadRef.update(updates).await()

                val msgKey = DirectMessageNotificationPrefs.buildMessageKey(thread)
                DirectMessageNotificationPrefs.markPopupMessageDismissed(
                    context = appContext,
                    uid = uid,
                    threadId = thread.id,
                    key = msgKey
                )
            }.onFailure { err ->
                Log.w(TAG, "Failed to mark lock-screen DM as read", err)
                launch(Dispatchers.Main.immediate) {
                    markedReadDmKeys.remove(dedupeKey)
                }
            }
        }
    }

    private fun formatHistoryMessageText(
        msg: DirectMessage,
        currentUserId: String,
        isGroup: Boolean
    ): String {
        val rawBody = when {
            msg.isQuickVideo() -> "🎬 Video (${msg.audioDurationSec.coerceIn(1L, 15L)}s)"
            msg.isViewOnceSnap() -> {
                val cap = msg.viewOnceCaption().trim()
                if (cap.isNotBlank()) "📸 View-once photo · $cap" else "📸 View-once photo"
            }
            msg.text.isNotBlank() -> msg.text.trim()
            msg.imageBase64.isNotBlank() && msg.audioBase64.isNotBlank() ->
                "📷 Photo & 🎤 Voice (${msg.audioDurationSec}s)"
            msg.imageBase64.isNotBlank() -> "📷 Photo"
            msg.audioBase64.isNotBlank() -> "🎤 Voice note (${msg.audioDurationSec}s)"
            else -> ""
        }
        if (rawBody.isBlank()) return ""
        return when {
            msg.senderId == currentUserId -> if (rawBody.startsWith("You: ")) rawBody else "You: $rawBody"
            else -> rawBody
        }.take(500)
    }

    private fun buildHistoryItem(
        threadId: String,
        msg: DirectMessage,
        currentUserId: String,
        isGroup: Boolean
    ): LockScreenDmMessageItem? {
        val formatted = formatHistoryMessageText(msg, currentUserId, isGroup)
        if (formatted.isBlank()) return null
        val isQuickVid = msg.isQuickVideo()
        val isViewOnce = msg.isViewOnceSnap()
        val isHiddenSender = msg.isNameHiddenFor(currentUserId)
        val resolvedSenderName = when {
            msg.senderId == currentUserId -> "You"
            isHiddenSender -> "Hidden Member"
            msg.senderId.isNotBlank() -> {
                val baseName = LiveDisplayNameRegistry.resolve(msg.senderId, msg.senderName)
                    .ifBlank { msg.senderName }
                    .ifBlank { "Member" }
                FriendCustomizationPrefs.resolveDisplayName(applicationContext, msg.senderId, baseName)
            }
            else -> msg.senderName
        }
        val resolvedSenderTier = if (isHiddenSender) {
            StaffTier.USER
        } else {
            LiveDisplayNameRegistry.resolveTier(msg.senderId, msg.senderTierEnum())
        }
        return LockScreenDmMessageItem(
            id = msg.id,
            threadId = threadId,
            senderId = msg.senderId,
            senderName = resolvedSenderName,
            senderTier = resolvedSenderTier.name,
            messageText = formatted,
            timestampMillis = msg.createdAt?.toDate()?.time ?: 0L,
            reactionsByUserId = msg.reactionsByUserId,
            rawText = when {
                isQuickVid -> ""
                isViewOnce -> msg.viewOnceCaption().trim()
                else -> msg.text.trim()
            },
            messageType = msg.messageType,
            isEdited = msg.edited,
            audioBase64 = msg.audioBase64,
            audioDurationSec = msg.audioDurationSec,
            imageBase64 = msg.imageBase64,
            isQuickVideo = isQuickVid,
            isViewOnceSnap = isViewOnce,
            viewOnceCaption = if (isViewOnce) msg.viewOnceCaption().trim() else "",
            expiresAtMillis = msg.expiresAtMillis
        )
    }

    private fun loadLatestMessageReactionsForThread(threadId: String, isGroup: Boolean = false) {
        if (threadId.isBlank()) return
        val appContext = applicationContext
        activityScope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadDoc = runCatching {
                    db.collection("directThreads").document(threadId).get().await()
                        .toObject(DirectThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull()
                val effectiveIsGroup = threadDoc?.isGroupConversation() ?: isGroup
                val snap = db.collection("directThreads").document(threadId)
                    .collection("messages")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val nowMs = System.currentTimeMillis()
                val allMessages = snap.documents
                    .mapNotNull { doc ->
                        runCatching {
                            doc.toObject(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        }.getOrNull()
                    }
                val pinnedIds = threadDoc?.allPinnedMessageIds()?.toSet().orEmpty()
                val unreadProtectedIds = DirectMessage.computeUnreadProtectedTailIds(
                    messages = allMessages,
                    thread = threadDoc,
                    currentUserId = uid,
                    nowMs = nowMs,
                    includeRemoteReadGrace = true
                )
                val ordered = allMessages
                    .filter { msg ->
                        val isPinned = pinnedIds.contains(msg.id)
                        val isProtectedUnread = unreadProtectedIds.contains(msg.id)
                        msg.id.isNotBlank() &&
                            !msg.isHiddenFor(uid) &&
                            !msg.isSystemNotice() &&
                            (isProtectedUnread || !msg.isExpired(nowMs = nowMs, isPinned = isPinned))
                    }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                val missingHistorySenderIds = ordered
                    .take(30)
                    .map { it.senderId.trim() }
                    .filter { sid ->
                        sid.isNotBlank() &&
                            !cachedDirectoryByUid.containsKey(sid) &&
                            LiveDisplayNameRegistry.resolveOrNull(sid).isNullOrBlank()
                    }
                    .distinct()
                if (missingHistorySenderIds.isNotEmpty()) {
                    val fetchedSenders = coroutineScope {
                        missingHistorySenderIds.map { sid ->
                            async(Dispatchers.IO) {
                                val entry = runCatching {
                                    db.collection("userDirectory").document(sid).get().await()
                                        .toObject(DirectoryEntry::class.java)
                                }.getOrNull()
                                if (entry != null) {
                                    val normalized = if (entry.userId.isBlank()) entry.copy(userId = sid) else entry
                                    sid to normalized
                                } else {
                                    null
                                }
                            }
                        }.awaitAll().filterNotNull().toMap()
                    }
                    cachedDirectoryByUid.putAll(fetchedSenders)
                    if (fetchedSenders.isNotEmpty()) {
                        LiveDisplayNameRegistry.mergeDirectoryEntries(fetchedSenders.values)
                    }
                }
                val historyItems = ordered
                    .mapNotNull { msg -> buildHistoryItem(threadId, msg, uid, effectiveIsGroup) }
                    .take(30)
                val latestMap = ordered.firstOrNull()?.reactionsByUserId.orEmpty()
                launch(Dispatchers.Main.immediate) {
                    if (isFinishing || isDestroyed) return@launch
                    runCatching {
                        reactionsByThreadId = reactionsByThreadId + (threadId to latestMap)
                        if (historyItems.isNotEmpty()) {
                            val localSent = localSentOverridesByThreadId[threadId]
                            val localHistory = localSentHistoryItemByThreadId[threadId]
                            val newestServerTs = historyItems.firstOrNull()?.timestampMillis ?: 0L
                            val alreadyPresentById = localHistory != null &&
                                localHistory.id.isNotBlank() &&
                                historyItems.any { it.id == localHistory.id }
                            val mergedHistory = if (localSent != null && !alreadyPresentById && localSent.timestampMillis > newestServerTs + 2_000L) {
                                val localItem = localHistory ?: LockScreenDmMessageItem(
                                    id = "local_${localSent.timestampMillis}",
                                    threadId = threadId,
                                    senderId = localSent.senderId,
                                    senderName = "You",
                                    senderTier = localSent.senderTier,
                                    messageText = localSent.messageText,
                                    timestampMillis = localSent.timestampMillis,
                                    reactionsByUserId = emptyMap(),
                                    rawText = localSent.messageText.removePrefix("You: ").trim(),
                                    messageType = DirectMessage.TYPE_TEXT,
                                    isEdited = false
                                )
                                (listOf(localItem) + historyItems).take(30)
                            } else {
                                historyItems
                            }
                            messageHistoryByThreadId = messageHistoryByThreadId + (threadId to mergedHistory)
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "Failed to apply reaction/history update on lock screen", err)
                    }
                }
            }
        }
    }

    private fun reactToLockScreenDm(
        dm: LockScreenRecentDm,
        emoji: String,
        targetMessageId: String? = null
    ) {
        if (dm.threadId.isBlank() || emoji !in DirectMessage.ALLOWED_REACTIONS || isReactingToDm) return
        isReactingToDm = true
        val appContext = applicationContext
        val targetLabel = resolveDmDisplayLabel(dm)
        activityScope.launch(Dispatchers.IO) {
            val outcome = runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: throw IllegalStateException("Please sign in to VOX first.")
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(dm.threadId)
                val snap = threadRef.collection("messages")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val candidates = snap.documents
                    .mapNotNull { it.toObject(DirectMessage::class.java) }
                    .filter { msg ->
                        msg.id.isNotBlank() && !msg.isHiddenFor(uid) && !msg.isSystemNotice()
                    }
                val latestMsg = candidates.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                val cleanTargetId = targetMessageId?.takeIf { it.isNotBlank() && !it.startsWith("local_") }
                val targetMsg = cleanTargetId?.let { id -> candidates.firstOrNull { it.id == id } }
                    ?: latestMsg
                    ?: throw IllegalStateException("No message found to react to.")
                val next = targetMsg.reactionsByUserId.toMutableMap()
                val removed = next[uid] == emoji
                if (removed) {
                    next.remove(uid)
                } else {
                    next[uid] = emoji
                }
                if (DirectThread.isGiftReceivedThreadId(dm.threadId)) return@runCatching Triple("", emptyMap<String, String>(), false to false)
                threadRef.collection("messages").document(targetMsg.id)
                    .update("reactionsByUserId", next)
                    .await()
                if (dm.voxOfficial || dm.threadId.startsWith("vox_official_")) {
                    val msgKey = VoxStageRepository.voxOfficialReactionKey(targetMsg)
                    val sharedRef = db.collection("voxOfficialReactions").document("${msgKey}__${uid}")
                    if (removed) {
                        runCatching { sharedRef.delete().await() }
                    } else {
                        runCatching {
                            sharedRef.set(
                                mapOf(
                                    "messageId" to msgKey,
                                    "userId" to uid,
                                    "emoji" to emoji,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
                Triple(targetMsg.id, next.toMap(), removed to (targetMsg.id == latestMsg?.id))
            }
            launch(Dispatchers.Main.immediate) {
                isReactingToDm = false
                outcome.onSuccess { (reactedMsgId, updatedReactions, flags) ->
                    val (removed, isLatest) = flags
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                    if (isLatest) {
                        reactionsByThreadId = reactionsByThreadId + (dm.threadId to updatedReactions)
                    }
                    val existingHistory = messageHistoryByThreadId[dm.threadId].orEmpty()
                    if (existingHistory.isNotEmpty()) {
                        messageHistoryByThreadId = messageHistoryByThreadId + (
                            dm.threadId to existingHistory.map { item ->
                                if (item.id == reactedMsgId) item.copy(reactionsByUserId = updatedReactions) else item
                            }
                        )
                    }
                    replyFeedbackIsError = false
                    replyFeedbackMessage = if (removed) {
                        "Removed reaction on $targetLabel's message"
                    } else {
                        "Reacted $emoji to $targetLabel"
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Failed to react to lock-screen DM", err)
                    replyFeedbackIsError = true
                    replyFeedbackMessage = err.message ?: "Unable to react right now."
                }
            }
        }
    }

    private fun editLockScreenOwnMessage(
        dm: LockScreenRecentDm,
        targetItem: LockScreenDmMessageItem?,
        newText: String,
        onCompleted: () -> Unit
    ) {
        if (dm.threadId.isBlank() || dm.voxOfficial || isModifyingOwnMessage) return
        val draftTrimmed = newText.trim()
        if (draftTrimmed.isEmpty()) {
            replyFeedbackIsError = true
            replyFeedbackMessage = "Message cannot be empty."
            return
        }
        isModifyingOwnMessage = true
        val appContext = applicationContext
        activityScope.launch(Dispatchers.IO) {
            val outcome = runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: throw IllegalStateException("Please sign in to VOX first.")
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(dm.threadId)
                val threadSnap = threadRef.get().await()
                val thread = threadSnap.toObject(DirectThread::class.java)
                val staffSnap = runCatching {
                    db.collection("staffRoles").document(uid).get().await()
                }.getOrNull()
                val actorTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
                val cleanText = draftTrimmed.take(DirectMessage.maxMessageLengthFor(actorTier))
                if (cleanText.isEmpty()) {
                    throw IllegalArgumentException("Message cannot be empty.")
                }

                val snap = threadRef.collection("messages")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val ordered = snap.documents
                    .mapNotNull { doc -> runCatching { doc.toObject(DirectMessage::class.java) }.getOrNull() }
                    .filter { msg -> msg.id.isNotBlank() && !msg.isHiddenFor(uid) && !msg.isSystemNotice() }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                val cleanTargetId = targetItem?.id?.takeIf { it.isNotBlank() && !it.startsWith("local_") }
                val targetMsg = cleanTargetId?.let { id ->
                    ordered.firstOrNull { it.id == id && it.senderId == uid }
                } ?: ordered.firstOrNull { it.senderId == uid && it.messageType == DirectMessage.TYPE_TEXT }
                    ?: throw IllegalStateException("Your message could not be found.")
                if (targetMsg.senderId != uid) {
                    throw IllegalStateException("You can only edit your own messages.")
                }
                if (targetMsg.messageType != DirectMessage.TYPE_TEXT) {
                    throw IllegalStateException("This message cannot be edited.")
                }

                threadRef.collection("messages").document(targetMsg.id)
                    .update(
                        mapOf(
                            "text" to cleanText,
                            "edited" to true
                        )
                    )
                    .await()

                val isNewestMessage = ordered.firstOrNull()?.id == targetMsg.id
                val oldSnippet = targetMsg.text.trim().take(40)
                if (thread != null &&
                    !thread.voxOfficial &&
                    !thread.hasAnyBlock() &&
                    thread.lastMessageSenderId == uid &&
                    (isNewestMessage || (oldSnippet.isNotBlank() && thread.lastMessageText.contains(oldSnippet)))
                ) {
                    runCatching {
                        threadRef.update(
                            mapOf(
                                "lastMessageText" to cleanText.replace('\n', ' ').take(300),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                Triple(targetMsg.id, cleanText, isNewestMessage)
            }

            launch(Dispatchers.Main.immediate) {
                isModifyingOwnMessage = false
                outcome.onSuccess { (editedMsgId, cleanText, isNewestMessage) ->
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                    val formatted = "You: $cleanText".take(500)
                    val existingHistory = messageHistoryByThreadId[dm.threadId].orEmpty()
                    if (existingHistory.isNotEmpty()) {
                        messageHistoryByThreadId = messageHistoryByThreadId + (
                            dm.threadId to existingHistory.map { item ->
                                val matches = item.id == editedMsgId ||
                                    (targetItem != null &&
                                        ((targetItem.id.isNotBlank() && item.id == targetItem.id) ||
                                            (item.id.startsWith("local_") && item.timestampMillis == targetItem.timestampMillis)))
                                if (matches) {
                                    item.copy(
                                        id = editedMsgId,
                                        messageText = formatted,
                                        rawText = cleanText,
                                        isEdited = true
                                    )
                                } else {
                                    item
                                }
                            }
                        )
                    }
                    if (isNewestMessage) {
                        val updatedDm = (recentDms.firstOrNull { it.threadId == dm.threadId } ?: dm).copy(
                            messageText = formatted
                        )
                        localSentOverridesByThreadId[dm.threadId] = updatedDm
                        recentDms = recentDms.map { if (it.threadId == dm.threadId) updatedDm else it }
                        DirectMessageNotificationHelper.updateRecentDmWithSentMessage(applicationContext, updatedDm)
                    }
                    replyFeedbackIsError = false
                    replyFeedbackMessage = "Message updated"
                    onCompleted()
                }.onFailure { err ->
                    Log.w(TAG, "Failed to edit lock-screen DM message", err)
                    replyFeedbackIsError = true
                    replyFeedbackMessage = err.message ?: "Could not edit message right now."
                }
            }
        }
    }

    private fun deleteLockScreenOwnMessage(
        dm: LockScreenRecentDm,
        targetItem: LockScreenDmMessageItem?,
        onCompleted: () -> Unit
    ) {
        if (dm.threadId.isBlank() || dm.voxOfficial || isModifyingOwnMessage) return
        isModifyingOwnMessage = true
        val appContext = applicationContext
        activityScope.launch(Dispatchers.IO) {
            val outcome = runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: throw IllegalStateException("Please sign in to VOX first.")
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(dm.threadId)
                val threadSnap = threadRef.get().await()
                val thread = threadSnap.toObject(DirectThread::class.java)
                val rawPinnedIds = (threadSnap.get("pinnedMessageIds") as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    .orEmpty()
                val legacyPinnedIds = threadSnap.getString("pinnedMessageId").orEmpty()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val allPinnedIds = (rawPinnedIds + legacyPinnedIds + thread?.allPinnedMessageIds().orEmpty()).toSet()

                val snap = threadRef.collection("messages")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val ordered = snap.documents
                    .mapNotNull { doc -> runCatching { doc.toObject(DirectMessage::class.java) }.getOrNull() }
                    .filter { msg -> msg.id.isNotBlank() && !msg.isHiddenFor(uid) && !msg.isSystemNotice() }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                val cleanTargetId = targetItem?.id?.takeIf { it.isNotBlank() && !it.startsWith("local_") }
                val targetMsg = cleanTargetId?.let { id ->
                    ordered.firstOrNull { it.id == id && it.senderId == uid }
                } ?: ordered.firstOrNull { it.senderId == uid }
                    ?: throw IllegalStateException("Your message could not be found.")
                if (targetMsg.senderId != uid) {
                    throw IllegalStateException("You can only delete your own messages.")
                }
                if (allPinnedIds.contains(targetMsg.id)) {
                    throw IllegalStateException("Unpin this message before deleting it.")
                }

                // Permanently delete for sender and everyone in the DM
                threadRef.collection("messages").document(targetMsg.id)
                    .delete()
                    .await()

                val remaining = ordered.filterNot { it.id == targetMsg.id }
                val nextLatest = remaining.firstOrNull()
                val wasNewest = ordered.firstOrNull()?.id == targetMsg.id
                if (wasNewest && thread != null && !thread.voxOfficial && !thread.hasAnyBlock()) {
                    val nextSnippet = nextLatest?.let { msg ->
                        when {
                            msg.text.isNotBlank() -> msg.text.trim().replace('\n', ' ').take(300)
                            msg.imageBase64.isNotBlank() -> "📷 Photo"
                            msg.audioBase64.isNotBlank() -> "🎤 Voice note"
                            else -> "Message deleted"
                        }
                    } ?: "Message deleted"
                    val nextSenderId = nextLatest?.senderId ?: uid
                    runCatching {
                        threadRef.update(
                            mapOf(
                                "lastMessageText" to nextSnippet,
                                "lastMessageSenderId" to nextSenderId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                val rebuiltHistory = remaining.mapNotNull { msg ->
                    buildHistoryItem(dm.threadId, msg, uid, dm.isGroup)
                }.take(30)
                Triple(targetMsg.id, rebuiltHistory, nextLatest?.reactionsByUserId.orEmpty())
            }

            launch(Dispatchers.Main.immediate) {
                isModifyingOwnMessage = false
                outcome.onSuccess { (_, rebuiltHistory, latestReactions) ->
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                    localSentOverridesByThreadId.remove(dm.threadId)
                    messageHistoryByThreadId = messageHistoryByThreadId + (dm.threadId to rebuiltHistory)
                    reactionsByThreadId = reactionsByThreadId + (dm.threadId to latestReactions)
                    val newestItem = rebuiltHistory.firstOrNull()
                    val baseDm = recentDms.firstOrNull { it.threadId == dm.threadId } ?: dm
                    val updatedDm = if (newestItem != null) {
                        baseDm.copy(
                            senderId = newestItem.senderId,
                            messageText = newestItem.messageText,
                            timestampMillis = newestItem.timestampMillis
                        )
                    } else {
                        baseDm.copy(
                            messageText = "Message deleted",
                            timestampMillis = System.currentTimeMillis()
                        )
                    }
                    recentDms = recentDms.map { if (it.threadId == dm.threadId) updatedDm else it }
                    DirectMessageNotificationHelper.updateRecentDmWithSentMessage(applicationContext, updatedDm)
                    replyFeedbackIsError = false
                    replyFeedbackMessage = "Message deleted for everyone"
                    onCompleted()
                }.onFailure { err ->
                    Log.w(TAG, "Failed to delete lock-screen DM message", err)
                    replyFeedbackIsError = true
                    replyFeedbackMessage = err.message ?: "Could not delete message right now."
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val volumeDownPttOn = DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)
        val isVolumeUp = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
        val isVolumeDown = event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        // Route Volume Up always (and Volume Down whenever Volume Mode is ON or Vol-Down PTT is OFF)
        // directly to activeVolumeStream() so Loudspeaker volume turns up/down immediately.
        if (isVolumeUp || (isVolumeDown && (isVolumeAdjustMode || !volumeDownPttOn))) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (isVolumeUp && volumeDownPttOn && !isVolumeAdjustMode) {
                    val nowMs = SystemClock.elapsedRealtime()
                    if (event.repeatCount == 0) {
                        if (LivePttSessionManager.onVolumeUpHardwarePressCheckQuickVolume(this, nowMs)) {
                            volumeDownVoiceNoteStoppedOnDown = false
                            volumeDownDictationStoppedOnDown = false
                            cancelLockScreenVoiceNoteRecording()
                            cancelDictation()
                        }
                    } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                        LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                    }
                }
                val direction = if (isVolumeUp) {
                    AudioManager.ADJUST_RAISE
                } else {
                    AudioManager.ADJUST_LOWER
                }
                stepPhoneVolume(direction)
            }
            return true
        }
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN && volumeDownPttOn) {
            // Quick double-press Volume Down (or ongoing quick volume grace window) cancels any
            // capture started by press #1 and steps phone volume down instead of sending/transmitting.
            when (event.action) {
                KeyEvent.ACTION_DOWN -> {
                    val nowMs = SystemClock.elapsedRealtime()
                    if (event.repeatCount == 0) {
                        if (LivePttSessionManager.onVolumeDownHardwarePressCheckQuickVolume(this, nowMs)) {
                            volumeDownVoiceNoteStoppedOnDown = false
                            volumeDownDictationStoppedOnDown = false
                            cancelLockScreenVoiceNoteRecording()
                            cancelDictation()
                            stepPhoneVolume(AudioManager.ADJUST_LOWER)
                            return true
                        }
                    } else if (LivePttSessionManager.isQuickVolumeAdjustWindowActive(nowMs)) {
                        LivePttSessionManager.extendQuickVolumeAdjustWindow(nowMs)
                        stepPhoneVolume(AudioManager.ADJUST_LOWER)
                        return true
                    }
                }
                KeyEvent.ACTION_UP -> {
                    if (LivePttSessionManager.isQuickVolumeAdjustWindowActive()) {
                        volumeDownVoiceNoteStoppedOnDown = false
                        volumeDownDictationStoppedOnDown = false
                        return true
                    }
                }
            }
            val hasPinnedVoiceNote = !LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.value.isNullOrBlank()
            val isGlobalVolVoiceNote = DirectMessageNotificationPrefs.isVolumeDownVoiceNoteEnabled(this)
            val isAnyLiveSession = LivePttSessionManager.isAnyPttVoiceOrVideoSessionLive()
            val isVoiceCallActive = PrivateVoiceCallSessionManager.isVoiceCallActive.value
            if (!isVoiceCallActive && (isGlobalVolVoiceNote || (!isAnyLiveSession && hasPinnedVoiceNote))) {
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            if (LivePttSessionManager.isRecordingVolVoiceNote.value) {
                                volumeDownVoiceNoteStoppedOnDown = true
                                stopLockScreenVoiceNoteRecording()
                            } else if (!LivePttSessionManager.isSendingVolVoiceNote.value) {
                                volumeDownVoiceNoteStoppedOnDown = false
                                volumeDownVoiceNotePressedAtMs = SystemClock.elapsedRealtime()
                                startLockScreenVoiceNoteRecording()
                            }
                        }
                        return true
                    }
                    KeyEvent.ACTION_UP -> {
                        if (volumeDownVoiceNoteStoppedOnDown) {
                            volumeDownVoiceNoteStoppedOnDown = false
                        } else if (LivePttSessionManager.isRecordingVolVoiceNote.value) {
                            val heldMs = SystemClock.elapsedRealtime() - volumeDownVoiceNotePressedAtMs
                            if (heldMs >= 400L) {
                                stopLockScreenVoiceNoteRecording()
                            }
                        }
                        return true
                    }
                }
            }
            val activeDm = resolveActiveDm(DirectMessageNotificationHelper.recentDmForLockScreen.value)
            val hasLivePtt = (LivePttSessionManager.isConnected.value || LivePttSessionManager.isConnecting.value) &&
                !LivePttSessionManager.activeThreadId.value.isNullOrBlank()
            val useVoiceToTextMode = activeDm != null && !activeDm.voxOfficial &&
                ((showRecentDm && isDmReplySelected) || !hasLivePtt)
            if (useVoiceToTextMode && activeDm != null) {
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            if (isDictating) {
                                volumeDownDictationStoppedOnDown = true
                                stopVoiceToTextDictation(keepListeningIfNotReady = false)
                            } else {
                                volumeDownDictationStoppedOnDown = false
                                volumeDownDictationPressedAtMs = SystemClock.elapsedRealtime()
                                startVoiceToTextDictation(activeDm)
                                LivePttSessionManager.triggerPttHaptic(this)
                            }
                        }
                        return true
                    }
                    KeyEvent.ACTION_UP -> {
                        if (volumeDownDictationStoppedOnDown) {
                            volumeDownDictationStoppedOnDown = false
                        } else {
                            val heldMs = SystemClock.elapsedRealtime() - volumeDownDictationPressedAtMs
                            if (heldMs >= 300L) {
                                stopVoiceToTextDictation(keepListeningIfNotReady = true)
                            }
                        }
                        return true
                    }
                }
            } else {
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            if (LivePttSessionManager.handleHardwarePttKey(this, pressed = true)) {
                                LivePttSessionManager.triggerPttHaptic(this)
                                return true
                            }
                        } else if (!LivePttSessionManager.activeThreadId.value.isNullOrBlank() ||
                            LivePttSessionManager.getSavedLastThreadId(this).isNotBlank()
                        ) {
                            return true
                        }
                    }
                    KeyEvent.ACTION_UP -> {
                        if (LivePttSessionManager.handleHardwarePttKey(this, pressed = false)) {
                            return true
                        }
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() {
        super.onPause()
        LivePttSessionManager.setLockScreenOpen(this, false)
        // Release transmission, dictation, and temporary volume adjust mode safely when leaving lock screen
        if (isVolumeAdjustMode) {
            isVolumeAdjustMode = false
            LivePttSessionManager.setLockScreenVolumeAdjustActive(false)
        }
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.setTransmitting(this, false)
        }
        lockScreenVoicePlayer.stop()
        if (LivePttSessionManager.isRecordingVolVoiceNote.value) {
            LivePttSessionManager.cancelVolumeDownVoiceNote()
        }
        cancelDictation()
    }

    override fun onStop() {
        super.onStop()
        stopRecentDmsSnapshotListener()
        LivePttSessionManager.setLockScreenOpen(this, false)
    }

    override fun onDestroy() {
        stopRecentDmsSnapshotListener()
        if (userPresentReceiverRegistered) {
            userPresentReceiverRegistered = false
            runCatching { unregisterReceiver(userPresentReceiver) }
        }
        if (activeInstanceRef?.get() === this) {
            activeInstanceRef = null
        }
        LivePttSessionManager.setLockScreenOpen(this, false)
        isVolumeAdjustMode = false
        LivePttSessionManager.setLockScreenVolumeAdjustActive(false)
        lockScreenVoicePlayer.release()
        cancelStopGrace()
        cancelFallbackCommit()
        clearLockScreenVoiceCallSignalTracking(stopRingtone = !lockScreenOutgoingCallThreadId.isNullOrBlank())
        destroySpeechRecognizer()
        activityScope.cancel()
        super.onDestroy()
    }

    private fun buildDictationSpeechIntent(
        useOnDevice: Boolean = dictationUseOnDevice,
        audioSourceReadFd: android.os.ParcelFileDescriptor? = null
    ): Intent {
        return FastSpeechCaptureHelper.buildFastSpeechIntent(
            context = applicationContext,
            useOnDevice = useOnDevice,
            audioSourceReadFd = audioSourceReadFd
        )
    }

    private fun stopDictationAudioPipe() {
        val pipe = dictationAudioPipe
        dictationAudioPipe = null
        pipe?.stopAndCloseWriteEnd()
    }

    private fun cancelDictationPipeWatchdog() {
        dictationPipeWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        dictationPipeWatchdogRunnable = null
    }

    private fun restartDictationWithoutAudioPipe(sessionToken: Long): Boolean {
        if (!isDictating || dictationSessionToken != sessionToken) return false
        if (dictationRetriedWithoutPipe || liveTranscript.isNotBlank()) return false
        dictationRetriedWithoutPipe = true
        FastSpeechCaptureHelper.markAudioSourcePipeUnsupported()
        stopDictationAudioPipe()
        cancelDictationPipeWatchdog()
        isDictationReady = false
        dictationServiceConfirmed = false
        dictationReadyAtMs = 0L
        return runCatching {
            val useOnDevice = FastSpeechCaptureHelper.shouldPreferOnDevice(applicationContext)
            val fresh = ensureSpeechRecognizer(useOnDevice = useOnDevice, forceRecreate = true)
            dictationLastEndedCleanly = false
            fresh.startListening(buildDictationSpeechIntent(useOnDevice = useOnDevice, audioSourceReadFd = null))
            true
        }.getOrDefault(false)
    }

    private fun startVoiceToTextDictation(targetDm: LockScreenRecentDm) {
        if (isSendingReply || isDictating) return
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            replyFeedbackIsError = true
            replyFeedbackMessage = "Microphone permission is required in VOX to send voice-to-text replies."
            return
        }
        if (!FastSpeechCaptureHelper.isAnyInlineRecognitionAvailable(applicationContext)) {
            replyFeedbackIsError = true
            replyFeedbackMessage = "On-device voice-to-text recognition is unavailable on this device."
            return
        }

        // Stop any active lock-screen voice note playback and walkie/PTT capture before dictation
        lockScreenVoicePlayer.stop()
        if (LivePttSessionManager.isSpeechCaptureActive()) {
            LivePttSessionManager.cancelPttSpeechCapture()
        }
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.setTransmitting(this, false)
        }
        val routedBluetoothMic = AudioOutputRouteManager.activateBluetoothMicIfSelected(this)
        if (!routedBluetoothMic) {
            runCatching {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (audioManager != null && audioManager.mode != AudioManager.MODE_NORMAL) {
                    audioManager.mode = AudioManager.MODE_NORMAL
                }
            }
        }

        val sessionToken = ++dictationSessionToken
        cancelStopGrace()
        cancelFallbackCommit()
        cancelDictationPipeWatchdog()
        stopDictationAudioPipe()
        dictationTargetDm = targetDm
        liveTranscript = ""
        replyFeedbackMessage = null
        replyFeedbackIsError = false
        isDictationReady = false
        dictationServiceConfirmed = false
        dictationReadyAtMs = 0L
        dictationRetriedBusy = false
        dictationRetriedOnDevice = false
        dictationRetriedWithoutPipe = false
        isDictating = true

        try {
            val useOnDevice = FastSpeechCaptureHelper.shouldPreferOnDevice(applicationContext)
            val instantPipe = if (FastSpeechCaptureHelper.canUseInstantAudioPipe(
                    isVttOnly = true,
                    useBluetoothMic = routedBluetoothMic
                )
            ) {
                FastSpeechCaptureHelper.startInstantAudioPipe(
                    onRmsLevel = {},
                    onPipeRejectedByRecognizer = {
                        if (isDictating && dictationSessionToken == sessionToken) {
                            restartDictationWithoutAudioPipe(sessionToken)
                        }
                    }
                )
            } else {
                null
            }
            dictationAudioPipe = instantPipe
            if (instantPipe != null) {
                isDictationReady = true
                dictationReadyAtMs = SystemClock.elapsedRealtime()
            }

            val recognizer = ensureSpeechRecognizer(
                useOnDevice = useOnDevice,
                forceRecreate = !dictationLastEndedCleanly
            )
            dictationLastEndedCleanly = false
            recognizer.startListening(
                buildDictationSpeechIntent(
                    useOnDevice = useOnDevice,
                    audioSourceReadFd = instantPipe?.readFd
                )
            )
            instantPipe?.closeLocalReadEnd()
            if (instantPipe != null) {
                val watchdog = Runnable {
                    if (isDictating && dictationSessionToken == sessionToken && !dictationServiceConfirmed) {
                        restartDictationWithoutAudioPipe(sessionToken)
                    }
                }
                dictationPipeWatchdogRunnable = watchdog
                mainHandler.postDelayed(watchdog, 750L)
            }
        } catch (err: Exception) {
            Log.w(TAG, "Failed to start lock-screen SpeechRecognizer", err)
            stopDictationAudioPipe()
            cancelDictationPipeWatchdog()
            isDictating = false
            isDictationReady = false
            dictationServiceConfirmed = false
            dictationReadyAtMs = 0L
            dictationTargetDm = null
            destroySpeechRecognizer()
            replyFeedbackIsError = true
            replyFeedbackMessage = "Unable to start voice-to-text. Hold PTT to try again."
        }
    }

    private fun stopVoiceToTextDictation(keepListeningIfNotReady: Boolean = false) {
        if (!isDictating) return
        val readyElapsedMs = if (isDictationReady && dictationReadyAtMs > 0L) {
            SystemClock.elapsedRealtime() - dictationReadyAtMs
        } else {
            0L
        }
        val pipeDetectedSpeech = dictationAudioPipe?.hadVoiceEnergy == true
        val minReadyWindowMs = if (dictationAudioPipe != null) 180L else 280L
        if (keepListeningIfNotReady &&
            (!isDictationReady || (!pipeDetectedSpeech && readyElapsedMs < minReadyWindowMs)) &&
            liveTranscript.isBlank()
        ) {
            // Mic was still starting up or had just opened — stay hands-free so we don't drop the user's words
            return
        }
        cancelStopGrace()
        cancelDictationPipeWatchdog()
        val graceDelayMs = if (keepListeningIfNotReady) 95L else 20L
        val grace = Runnable {
            stopGraceRunnable = null
            if (!isDictating) return@Runnable
            stopDictationAudioPipe()
            try {
                speechRecognizer?.stopListening()
            } catch (err: Exception) {
                Log.w(TAG, "Error stopping SpeechRecognizer", err)
            }
            // Safety fallback: if the speech service takes too long after release, commit any captured partial text
            cancelFallbackCommit()
            val runnable = Runnable {
                if (isDictating) {
                    val target = dictationTargetDm
                    val captured = liveTranscript.trim()
                    isDictating = false
                    isDictationReady = false
                    dictationServiceConfirmed = false
                    dictationReadyAtMs = 0L
                    dictationTargetDm = null
                    destroySpeechRecognizer()
                    mainHandler.postDelayed({ warmUpSpeechRecognizers() }, 40L)
                    if (target != null && captured.isNotBlank()) {
                        sendVoiceToTextDmReply(target, captured)
                    } else {
                        replyFeedbackIsError = true
                        replyFeedbackMessage = "Didn't catch any speech — tap or hold PTT and speak clearly."
                    }
                }
            }
            fallbackCommitRunnable = runnable
            val fallbackMs = if (liveTranscript.isNotBlank()) 550L else 850L
            mainHandler.postDelayed(runnable, fallbackMs)
        }
        stopGraceRunnable = grace
        mainHandler.postDelayed(grace, graceDelayMs)
    }

    private fun cancelDictation() {
        dictationSessionToken++
        cancelStopGrace()
        cancelFallbackCommit()
        cancelDictationPipeWatchdog()
        stopDictationAudioPipe()
        isDictating = false
        isDictationReady = false
        dictationServiceConfirmed = false
        dictationReadyAtMs = 0L
        dictationTargetDm = null
        dictationLastEndedCleanly = false
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {
            // Ignored
        }
    }

    private fun cancelStopGrace() {
        stopGraceRunnable?.let { mainHandler.removeCallbacks(it) }
        stopGraceRunnable = null
    }

    private fun cancelFallbackCommit() {
        fallbackCommitRunnable?.let { mainHandler.removeCallbacks(it) }
        fallbackCommitRunnable = null
    }

    private fun destroySpeechRecognizer() {
        cancelDictationPipeWatchdog()
        stopDictationAudioPipe()
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
            // Ignored
        }
        speechRecognizer = null
        dictationLastEndedCleanly = true
    }

    private fun ensureSpeechRecognizer(
        useOnDevice: Boolean = FastSpeechCaptureHelper.shouldPreferOnDevice(applicationContext),
        forceRecreate: Boolean = false
    ): SpeechRecognizer {
        if (!forceRecreate && dictationUseOnDevice == useOnDevice) {
            speechRecognizer?.let { return it }
        } else {
            runCatching { speechRecognizer?.cancel() }
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
        val recognizer = if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(applicationContext)
        } else {
            SpeechRecognizer.createSpeechRecognizer(applicationContext)
        }
        dictationUseOnDevice = useOnDevice
        dictationLastEndedCleanly = true
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (!isDictating) return
                cancelDictationPipeWatchdog()
                dictationServiceConfirmed = true
                if (!isDictationReady) {
                    isDictationReady = true
                    dictationReadyAtMs = SystemClock.elapsedRealtime()
                }
            }

            override fun onBeginningOfSpeech() {
                if (!isDictating) return
                cancelDictationPipeWatchdog()
                dictationServiceConfirmed = true
                isDictationReady = true
                if (dictationReadyAtMs == 0L) {
                    dictationReadyAtMs = SystemClock.elapsedRealtime()
                }
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (!isDictating) return
                stopDictationAudioPipe()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!isDictating) return
                cancelDictationPipeWatchdog()
                dictationServiceConfirmed = true
                isDictationReady = true
                if (dictationReadyAtMs == 0L) {
                    dictationReadyAtMs = SystemClock.elapsedRealtime()
                }
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    liveTranscript = partial
                }
            }

            override fun onResults(results: Bundle?) {
                if (!isDictating) return
                cancelStopGrace()
                cancelFallbackCommit()
                cancelDictationPipeWatchdog()
                stopDictationAudioPipe()
                val target = dictationTargetDm
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                    .ifBlank { liveTranscript.trim() }
                isDictating = false
                isDictationReady = false
                dictationServiceConfirmed = false
                dictationReadyAtMs = 0L
                dictationLastEndedCleanly = true
                dictationTargetDm = null
                if (target != null && spoken.isNotBlank()) {
                    liveTranscript = spoken
                    sendVoiceToTextDmReply(target, spoken)
                } else {
                    replyFeedbackIsError = true
                    replyFeedbackMessage = "Didn't catch any speech — tap or hold PTT and speak clearly."
                }
            }

            override fun onError(error: Int) {
                if (!isDictating) return
                cancelStopGrace()
                cancelFallbackCommit()
                cancelDictationPipeWatchdog()
                val currentToken = dictationSessionToken
                val activePipe = dictationAudioPipe
                val pipeHadVoice = activePipe?.hadVoiceEnergy == true
                stopDictationAudioPipe()

                if (activePipe != null &&
                    FastSpeechCaptureHelper.isPipeFailureError(error, pipeHadVoice) &&
                    restartDictationWithoutAudioPipe(currentToken)
                ) {
                    return
                }

                if (dictationUseOnDevice && FastSpeechCaptureHelper.isOnDevicePermanentError(error)) {
                    FastSpeechCaptureHelper.markOnDeviceUnsupported()
                }
                if (!dictationUseOnDevice &&
                    (error == SpeechRecognizer.ERROR_NETWORK ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        FastSpeechCaptureHelper.isOnDevicePermanentError(error))
                ) {
                    FastSpeechCaptureHelper.markOfflineExtraUnsupported()
                }

                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY &&
                    !dictationRetriedBusy &&
                    liveTranscript.isBlank()
                ) {
                    dictationRetriedBusy = true
                    runCatching {
                        val fresh = ensureSpeechRecognizer(
                            useOnDevice = dictationUseOnDevice,
                            forceRecreate = true
                        )
                        dictationLastEndedCleanly = false
                        fresh.startListening(buildDictationSpeechIntent(useOnDevice = dictationUseOnDevice))
                        return
                    }
                }

                val onDeviceAvailableForRetry = FastSpeechCaptureHelper.shouldPreferOnDevice(applicationContext)
                val defaultAvailableForRetry = FastSpeechCaptureHelper.isDefaultRecognitionAvailable(applicationContext)
                val targetRetryOnDevice: Boolean? = when {
                    !dictationUseOnDevice && onDeviceAvailableForRetry -> true
                    dictationUseOnDevice && defaultAvailableForRetry -> false
                    else -> null
                }
                if (targetRetryOnDevice != null &&
                    !dictationRetriedOnDevice &&
                    liveTranscript.isBlank() &&
                    error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS &&
                    error != SpeechRecognizer.ERROR_NO_MATCH &&
                    error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                ) {
                    dictationRetriedOnDevice = true
                    runCatching {
                        val alternate = ensureSpeechRecognizer(
                            useOnDevice = targetRetryOnDevice,
                            forceRecreate = true
                        )
                        dictationLastEndedCleanly = false
                        alternate.startListening(buildDictationSpeechIntent(useOnDevice = targetRetryOnDevice))
                        return
                    }
                }

                val target = dictationTargetDm
                val partial = liveTranscript.trim()
                val isSilenceError =
                    error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                isDictating = false
                isDictationReady = false
                dictationServiceConfirmed = false
                dictationReadyAtMs = 0L
                dictationTargetDm = null
                if (isSilenceError) {
                    dictationLastEndedCleanly = true
                } else {
                    destroySpeechRecognizer()
                    mainHandler.postDelayed({ warmUpSpeechRecognizers() }, 200L)
                }
                // If user released button after speaking and we already have partial text, send it!
                if (target != null && partial.isNotBlank() && isSilenceError) {
                    sendVoiceToTextDmReply(target, partial)
                    return
                }
                replyFeedbackIsError = true
                replyFeedbackMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error — check microphone."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network error during voice-to-text."
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that — tap or hold PTT and speak clearly."
                    else -> "Voice-to-text interrupted. Tap or hold PTT to try again."
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        speechRecognizer = recognizer
        return recognizer
    }

    private fun sendVoiceToTextDmReply(
        targetDm: LockScreenRecentDm,
        spokenText: String,
        isQuickText: Boolean = false,
        customSendingFeedback: String? = null,
        customSuccessFeedback: String? = null,
        onFailureCallback: (() -> Unit)? = null
    ) {
        val cleanText = spokenText.trim().take(500)
        if (cleanText.isBlank()) return

        isSendingReply = true
        replyFeedbackIsError = false
        val targetLabel = resolveDmDisplayLabel(targetDm)
        replyFeedbackMessage = customSendingFeedback ?: if (isQuickText) {
            "Sending quick reply to $targetLabel…"
        } else {
            "Sending voice-to-text reply to $targetLabel…"
        }

        val appContext = applicationContext
        activityScope.launch(Dispatchers.IO) {
            val outcome = runCatching {
                val uid = Firebase.auth.currentUser?.uid
                    ?: throw IllegalStateException("Please sign in to VOX first.")
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val threadRef = db.collection("directThreads").document(targetDm.threadId)
                val threadSnap = threadRef.get().await()
                val thread = threadSnap.toObject(DirectThread::class.java)
                    ?: throw IllegalStateException("Conversation is no longer available.")
                if (thread.voxOfficial) {
                    throw IllegalStateException("Official VOX update messages are read-only.")
                }
                if (!thread.participantIds.contains(uid) || thread.isUserKicked(uid) || thread.hasAnyBlock()) {
                    throw IllegalStateException("You can no longer message this conversation.")
                }

                val profileSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
                if (profileSnap?.getBoolean("disableMessaging") == true ||
                    profileSnap?.getBoolean("messagingDisabled") == true
                ) {
                    throw IllegalStateException("Messaging is currently disabled on your account.")
                }
                val staffSnap = runCatching { db.collection("staffRoles").document(uid).get().await() }.getOrNull()
                val senderName = profileSnap?.getString("customDisplayName")?.trim()?.ifBlank { null }
                    ?: profileSnap?.getString("displayName")?.trim()?.ifBlank { null }
                    ?: Firebase.auth.currentUser?.displayName?.trim()?.ifBlank { null }
                    ?: "Member"
                val realTier = StaffTier.fromRaw(staffSnap?.getString("staffTier"))
                val senderTier = when (profileSnap?.getString("customMembershipTier")?.trim()?.uppercase()) {
                    "ADMIN" -> StaffTier.ADMIN
                    "SUPPORT" -> StaffTier.SUPPORT
                    "FREE", "PRO", "VIP_PRO", "BUSINESS" -> StaffTier.USER
                    else -> realTier
                }

                val maxLen = DirectMessage.maxMessageLengthFor(realTier)
                val formattedReplyText = if (!isQuickText && !cleanText.startsWith("🎙")) {
                    "🎙️ $cleanText".take(maxLen)
                } else {
                    cleanText.take(maxLen)
                }

                val msgRef = threadRef.collection("messages").document()
                val msgPayload = mapOf(
                    "threadId" to targetDm.threadId,
                    "participantIds" to thread.participantIds,
                    "senderId" to uid,
                    "senderName" to senderName.take(40),
                    "senderTier" to senderTier.name,
                    "text" to formattedReplyText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                val msgKey = DirectMessageNotificationPrefs.buildMessageKey(thread)
                DirectMessageNotificationPrefs.markPopupMessageDismissed(appContext, uid, targetDm.threadId, msgKey)
                DirectMessageNotificationHelper.cancelThreadNotification(appContext, targetDm.threadId)

                val unreadRecipients = thread.participantIds.filter { it != uid }
                val threadUpdatedMs = thread.updatedAt?.toDate()?.time ?: 0L
                val allowReceipt = DirectMessageNotificationPrefs.isReadReceiptsEnabled(appContext) &&
                    thread.isReadReceiptsEnabledFor(uid) &&
                    !thread.hasAnyBlock()
                val threadUpdates = mutableMapOf<String, Any>(
                    "lastMessageText" to formattedReplyText.take(300),
                    "lastMessageSenderId" to uid,
                    "lastSenderId" to uid,
                    "lastSenderName" to senderName.take(40),
                    "unreadByUserIds" to unreadRecipients,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (allowReceipt) {
                    val updatedReadMap = thread.readTimestampsByUserId.toMutableMap()
                    updatedReadMap[uid] = maxOf(System.currentTimeMillis(), threadUpdatedMs + 1L)
                    threadUpdates["readTimestampsByUserId"] = updatedReadMap
                }
                if (thread.hasActivePriorityChirpFor(uid)) {
                    threadUpdates["lastPriorityChirpAcknowledgedBy"] =
                        (thread.lastPriorityChirpAcknowledgedBy + uid).distinct().take(20)
                }

                try {
                    val batch = db.batch()
                    batch.set(msgRef, msgPayload)
                    batch.update(threadRef, threadUpdates)
                    batch.commit().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        val legacyUpdates = threadUpdates.toMutableMap().apply {
                            remove("lastSenderId")
                            remove("lastSenderName")
                        }
                        val retryBatch = db.batch()
                        retryBatch.set(msgRef, msgPayload)
                        retryBatch.update(threadRef, legacyUpdates)
                        retryBatch.commit().await()
                    } else {
                        throw e
                    }
                }
                DirectMessageNotificationHelper.cancelThreadNotification(appContext, targetDm.threadId)
                msgRef.id to formattedReplyText
            }

            launch(Dispatchers.Main.immediate) {
                isSendingReply = false
                outcome.onSuccess { (sentMsgId, sentDisplayText) ->
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                    replyFeedbackIsError = false
                    replyFeedbackMessage = customSuccessFeedback ?: "Sent to $targetLabel: \"$sentDisplayText\""
                    liveTranscript = ""
                    applySentMessageToRecentDm(
                        threadId = targetDm.threadId,
                        spokenText = sentDisplayText,
                        fallbackDm = targetDm,
                        messageId = sentMsgId
                    )
                }.onFailure { err ->
                    onFailureCallback?.invoke()
                    Log.w(TAG, "Failed to send lock-screen voice-to-text DM reply", err)
                    replyFeedbackIsError = true
                    replyFeedbackMessage = err.message ?: "Unable to send reply right now."
                }
            }
        }
    }

    private fun sendLockScreenPingKnock(targetDm: LockScreenRecentDm?) {
        val resolvedTarget = targetDm?.takeIf { !it.voxOfficial && !it.isGroupConversation() && it.threadId.isNotBlank() }
            ?: resolveActiveDm(DirectMessageNotificationHelper.recentDmForLockScreen.value)
                ?.takeIf { !it.voxOfficial && !it.isGroup && it.threadId.isNotBlank() }
            ?: LivePttSessionManager.activeThreadId.value?.takeIf { it.isNotBlank() }?.let { activeId ->
                val peer = LivePttSessionManager.activePeerName.value.ifBlank { "Friend" }
                LockScreenRecentDm(
                    threadId = activeId,
                    threadTitle = peer,
                    senderId = "",
                    senderName = peer,
                    messageText = "",
                    timestampMillis = System.currentTimeMillis()
                )
            }
        if (resolvedTarget == null) {
            replyFeedbackIsError = false
            replyFeedbackMessage = "Select a 1-on-1 DM first to send a Ping."
            return
        }
        if (isSendingReply) return
        val remainingCooldown = PingKnockManager.tryAcquireSendCooldown(resolvedTarget.threadId)
        if (remainingCooldown > 0) {
            replyFeedbackIsError = false
            replyFeedbackMessage = PingKnockManager.formatCooldownNotice(remainingCooldown)
            return
        }
        val targetLabel = resolveDmDisplayLabel(resolvedTarget, fallback = "Friend")
        LivePttSessionManager.triggerPttHaptic(this)
        PingKnockManager.playSenderConfirmationChirp(this)
        sendVoiceToTextDmReply(
            targetDm = resolvedTarget,
            spokenText = PingKnockManager.PING_MESSAGE_TEXT,
            isQuickText = true,
            customSendingFeedback = "Sending Ping to $targetLabel…",
            customSuccessFeedback = "📡 Ping sent to $targetLabel",
            onFailureCallback = {
                PingKnockManager.releaseCooldownOnFailure(resolvedTarget.threadId)
            }
        )
    }

    private fun replyToLockScreenPingKnock(dm: LockScreenRecentDm, isGoAhead: Boolean) {
        if (dm.voxOfficial || isSendingReply) return
        val targetLabel = resolveDmDisplayLabel(dm, fallback = "Friend")
        if (isGoAhead) {
            LivePttSessionManager.triggerPttHaptic(this)
            PingKnockManager.playReplyConfirmationChirp(this)
            selectDmForQuickReply(dm)
            sendVoiceToTextDmReply(
                targetDm = dm,
                spokenText = PingKnockManager.PING_ACCEPTED_REPLY_TEXT,
                isQuickText = true,
                customSendingFeedback = "Sending 10-4 to $targetLabel…",
                customSuccessFeedback = "✅ 10-4 sent to $targetLabel — ready to talk!"
            )
        } else {
            LivePttSessionManager.triggerPttHaptic(this)
            sendVoiceToTextDmReply(
                targetDm = dm,
                spokenText = PingKnockManager.PING_BUSY_REPLY_TEXT,
                isQuickText = true,
                customSendingFeedback = "Sending reply to $targetLabel…",
                customSuccessFeedback = "Replied to $targetLabel: Busy — talk later"
            )
        }
    }

    companion object {
        private const val TAG = "LockScreenPttActivity"
        const val EXTRA_PREVIEW_MODE = "extra_lock_screen_preview_mode"
        const val EXTRA_MANUAL_LAUNCH = "extra_lock_screen_manual_launch"

        /**
         * Set to true when the user taps X (or Back) to dismiss the lock-screen PTT overlay.
         * Stays true across screen wakes (ACTION_SCREEN_ON) until the user turns the screen off
         * again (ACTION_SCREEN_OFF) or explicitly opens Lock Screen PTT manually.
         */
        @Volatile
        var dismissedUntilNextScreenOff: Boolean = false

        @Volatile
        private var activeInstanceRef: java.lang.ref.WeakReference<LockScreenPttActivity>? = null

        fun finishIfRunning() {
            val activity = activeInstanceRef?.get() ?: return
            activeInstanceRef = null
            runCatching {
                activity.runOnUiThread {
                    runCatching {
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            activity.finish()
                        }
                    }
                }
            }
        }

        private tailrec fun Context.findActivityOrNull(): android.app.Activity? = when (this) {
            is android.app.Activity -> this
            is android.content.ContextWrapper -> baseContext.findActivityOrNull()
            else -> null
        }

        fun createPreviewIntent(context: Context): Intent =
            Intent(context, LockScreenPttActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                if (context.findActivityOrNull() == null) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                putExtra(EXTRA_PREVIEW_MODE, true)
                putExtra(EXTRA_MANUAL_LAUNCH, true)
            }

        fun launchPreview(context: Context): Boolean {
            if (LivePttSessionManager.isLockScreenRestrictedByAdmin) {
                val msg = LivePttSessionManager.lockScreenRestrictionNotice
                    ?: "Lockscreen PTT has been restricted by an administrator."
                runCatching {
                    android.widget.Toast.makeText(context.applicationContext, msg, android.widget.Toast.LENGTH_LONG).show()
                }
                return true
            }
            return runCatching {
                val targetContext = context.findActivityOrNull() ?: context.applicationContext
                targetContext.startActivity(createPreviewIntent(targetContext))
                true
            }.onFailure { err ->
                Log.w(TAG, "Unable to launch LockScreenPttActivity preview", err)
            }.getOrDefault(false)
        }
    }
}

private data class LockScreenPttContentState(
    val isPreviewLaunch: Boolean,
    val showRecentDm: Boolean,
    val isControlsLocked: Boolean,
    val lockScreenBgPresetId: String,
    val lockScreenBgPhotoBase64: String,
    val isLockScreenCustomBgUnlocked: Boolean,
    val lockScreenLayoutId: String,
    val isLockScreenLayoutsUnlocked: Boolean,
    val matchedAppTheme: AppThemeOption,
    val matchedAppLayout: AppLayoutOption,
    val recentDms: List<LockScreenRecentDm>,
    val selectedDmThreadId: String?,
    val isUserPinnedDm: Boolean,
    val isDmReplySelected: Boolean,
    val typingReplyTargetDm: LockScreenRecentDm?,
    val newMsgWhileLockedThreadIds: Set<String>,
    val isDictating: Boolean,
    val isSendingReply: Boolean,
    val liveTranscript: String,
    val replyFeedbackMessage: String?,
    val replyFeedbackIsError: Boolean,
    val currentUserId: String,
    val reactionsByThreadId: Map<String, Map<String, String>>,
    val messageHistoryByThreadId: Map<String, List<LockScreenDmMessageItem>>,
    val isReactingToDm: Boolean,
    val isModifyingOwnMessage: Boolean,
    val isVolumeAdjustMode: Boolean,
    val phoneVolumePercent: Int,
    val isOutgoingVoiceCallRinging: Boolean,
    val outgoingVoiceCallPeerName: String,
    val isVoiceCallBusy: Boolean,
    val playingVoiceMessageId: String? = null,
    val voicePlaybackProgress: Float = 0f
)

private data class LockScreenPttContentActions(
    val onSelectLockScreenLayout: (LockScreenLayoutOption) -> Unit,
    val onSelectLockScreenBgPreset: (LockScreenBackgroundPreset) -> Unit,
    val onToggleShowRecentDm: () -> Unit,
    val onShowRecentDm: () -> Unit,
    val onToggleSelectRecentDm: (LockScreenRecentDm?) -> Unit,
    val onSetTypingReplyTarget: (LockScreenRecentDm?) -> Unit,
    val onSelectDmThread: (LockScreenRecentDm) -> Unit,
    val onCycleDm: (Int) -> Unit,
    val onSendQuickTextReply: (LockScreenRecentDm, String) -> Unit,
    val onStartVoiceToTextReply: (LockScreenRecentDm) -> Unit,
    val onStopVoiceToTextReply: (keepListeningIfNotReady: Boolean) -> Unit,
    val onCancelDictation: () -> Unit,
    val onShowReadOnlyNotice: () -> Unit,
    val onMarkDmViewed: (LockScreenRecentDm) -> Unit,
    val onRefreshRecentDms: (incomingThreadId: String?) -> Unit,
    val onReactToDm: (LockScreenRecentDm, String, String?) -> Unit,
    val onPinDmForEdit: (LockScreenRecentDm) -> Unit,
    val onEditOwnMessage: (LockScreenRecentDm, LockScreenDmMessageItem?, String, () -> Unit) -> Unit,
    val onDeleteOwnMessage: (LockScreenRecentDm, LockScreenDmMessageItem?, () -> Unit) -> Unit,
    val onToggleVolumeAdjustMode: () -> Unit,
    val onStepPhoneVolume: (Int) -> Unit,
    val onSetPhoneVolumePercent: (Int) -> Unit,
    val onConnectPttLive: (threadId: String, peerName: String) -> Unit,
    val onDisconnectPttLive: (threadId: String?) -> Unit,
    val onToggleVoiceCall: (threadId: String, peerName: String) -> Unit,
    val onTogglePlayVoiceNote: (LockScreenDmMessageItem) -> Unit = {},
    val onOpenPhoto: (LockScreenDmMessageItem) -> Unit = {},
    val onOpenViewOnceSnap: (LockScreenDmMessageItem) -> Unit = {},
    val onOpenVideo: (LockScreenDmMessageItem) -> Unit = {},
    val onStartVoiceNote: () -> Unit = {},
    val onStopVoiceNote: () -> Unit = {},
    val onCancelVoiceNote: () -> Unit = {},
    val onSelectAudioOutputRoute: (AudioOutputRoute) -> Unit = {},
    val onCycleAudioOutputRoute: () -> Unit = {},
    val onSendPingKnock: (LockScreenRecentDm?) -> Unit = {},
    val onReplyToPingKnock: (LockScreenRecentDm, Boolean) -> Unit = { _, _ -> },
    val onClose: () -> Unit
)

@Composable
private fun LockScreenPttContent(
    contentState: LockScreenPttContentState,
    contentActions: LockScreenPttContentActions
) {
    val isPreviewLaunch = contentState.isPreviewLaunch
    val showRecentDm = contentState.showRecentDm
    val isControlsLocked = contentState.isControlsLocked
    val lockScreenBgPresetId = contentState.lockScreenBgPresetId
    val lockScreenBgPhotoBase64 = contentState.lockScreenBgPhotoBase64
    val isLockScreenCustomBgUnlocked = contentState.isLockScreenCustomBgUnlocked
    val lockScreenLayoutId = contentState.lockScreenLayoutId
    val isLockScreenLayoutsUnlocked = contentState.isLockScreenLayoutsUnlocked
    val matchedAppTheme = contentState.matchedAppTheme
    val matchedAppLayout = contentState.matchedAppLayout
    val recentDms = contentState.recentDms
    val selectedDmThreadId = contentState.selectedDmThreadId
    val isUserPinnedDm = contentState.isUserPinnedDm
    val isDmReplySelected = contentState.isDmReplySelected
    val typingReplyTargetDm = contentState.typingReplyTargetDm
    val newMsgWhileLockedThreadIds = contentState.newMsgWhileLockedThreadIds
    val isDictating = contentState.isDictating
    val isSendingReply = contentState.isSendingReply
    val liveTranscript = contentState.liveTranscript
    val replyFeedbackMessage = contentState.replyFeedbackMessage
    val replyFeedbackIsError = contentState.replyFeedbackIsError
    val currentUserId = contentState.currentUserId
    val reactionsByThreadId = contentState.reactionsByThreadId
    val messageHistoryByThreadId = contentState.messageHistoryByThreadId
    val isReactingToDm = contentState.isReactingToDm
    val isModifyingOwnMessage = contentState.isModifyingOwnMessage
    val isVolumeAdjustMode = contentState.isVolumeAdjustMode
    val phoneVolumePercent = contentState.phoneVolumePercent
    val isOutgoingVoiceCallRinging = contentState.isOutgoingVoiceCallRinging
    val outgoingVoiceCallPeerName = contentState.outgoingVoiceCallPeerName
    val isVoiceCallBusy = contentState.isVoiceCallBusy
    val playingVoiceMessageId = contentState.playingVoiceMessageId
    val voicePlaybackProgress = contentState.voicePlaybackProgress

    val onSelectLockScreenLayout = contentActions.onSelectLockScreenLayout
    val onSelectLockScreenBgPreset = contentActions.onSelectLockScreenBgPreset
    val onToggleShowRecentDm = contentActions.onToggleShowRecentDm
    val onShowRecentDm = contentActions.onShowRecentDm
    val onToggleSelectRecentDm = contentActions.onToggleSelectRecentDm
    val onSetTypingReplyTarget = contentActions.onSetTypingReplyTarget
    val onSelectDmThread = contentActions.onSelectDmThread
    val onCycleDm = contentActions.onCycleDm
    val onSendQuickTextReply = contentActions.onSendQuickTextReply
    val onStartVoiceToTextReply = contentActions.onStartVoiceToTextReply
    val onStopVoiceToTextReply = contentActions.onStopVoiceToTextReply
    val onCancelDictation = contentActions.onCancelDictation
    val onShowReadOnlyNotice = contentActions.onShowReadOnlyNotice
    val onMarkDmViewed = contentActions.onMarkDmViewed
    val onRefreshRecentDms = contentActions.onRefreshRecentDms
    val onReactToDm = contentActions.onReactToDm
    val onPinDmForEdit = contentActions.onPinDmForEdit
    val onEditOwnMessage = contentActions.onEditOwnMessage
    val onDeleteOwnMessage = contentActions.onDeleteOwnMessage
    val onToggleVolumeAdjustMode = contentActions.onToggleVolumeAdjustMode
    val onStepPhoneVolume = contentActions.onStepPhoneVolume
    val onSetPhoneVolumePercent = contentActions.onSetPhoneVolumePercent
    val onConnectPttLive = contentActions.onConnectPttLive
    val onDisconnectPttLive = contentActions.onDisconnectPttLive
    val onToggleVoiceCall = contentActions.onToggleVoiceCall
    val onTogglePlayVoiceNote = contentActions.onTogglePlayVoiceNote
    val onOpenPhoto = contentActions.onOpenPhoto
    val onOpenViewOnceSnap = contentActions.onOpenViewOnceSnap
    val onOpenVideo = contentActions.onOpenVideo
    val onStartVoiceNote = contentActions.onStartVoiceNote
    val onStopVoiceNote = contentActions.onStopVoiceNote
    val onCancelVoiceNote = contentActions.onCancelVoiceNote
    val onSelectAudioOutputRoute = contentActions.onSelectAudioOutputRoute
    val onCycleAudioOutputRoute = contentActions.onCycleAudioOutputRoute
    val onSendPingKnock = contentActions.onSendPingKnock
    val onReplyToPingKnock = contentActions.onReplyToPingKnock
    val onClose = contentActions.onClose

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        AudioOutputRouteManager.ensureInitialized(context)
        AudioOutputRouteManager.refreshAvailableDevices(context)
    }
    val audioOutputRoute by AudioOutputRouteManager.currentRoute.collectAsStateWithLifecycle()
    val isBluetoothAvailable by AudioOutputRouteManager.isBluetoothAvailable.collectAsStateWithLifecycle()
    val activeThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val peerName by LivePttSessionManager.activePeerName.collectAsStateWithLifecycle()
    val isConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val isConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val isPttReconnectingAudio by LivePttSessionManager.isReconnectingAudio.collectAsStateWithLifecycle()
    val isVoiceCallActive by PrivateVoiceCallSessionManager.isVoiceCallActive.collectAsStateWithLifecycle()
    val isVoiceCallConnectingFlow by PrivateVoiceCallSessionManager.isConnecting.collectAsStateWithLifecycle()
    val isVoiceCallReconnectingAudio by PrivateVoiceCallSessionManager.isReconnectingAudio.collectAsStateWithLifecycle()
    val isAnyAudioReconnecting by LiveKitRoomManager.isAnyAudioReconnectingFlow.collectAsStateWithLifecycle()
    val activeVoiceCallThreadId by PrivateVoiceCallSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val activeVoiceCallPeerName by PrivateVoiceCallSessionManager.activePeerName.collectAsStateWithLifecycle()
    val isVoiceCallConnecting = isVoiceCallBusy || isVoiceCallConnectingFlow
    val isLockScreenPttEnabled by LivePttSessionManager.isLockScreenPttEnabled.collectAsStateWithLifecycle()
    val isTransmitting by LivePttSessionManager.isTransmitting.collectAsStateWithLifecycle()
    val remoteSpeakingName by LivePttSessionManager.remoteSpeakingName.collectAsStateWithLifecycle()
    val remoteSpeakingUserId by LivePttSessionManager.remoteSpeakingUserId.collectAsStateWithLifecycle()
    val remoteSpeakingTier by LivePttSessionManager.remoteSpeakingTier.collectAsStateWithLifecycle()
    val activeThreadIsGroup by LivePttSessionManager.activeThreadIsGroup.collectAsStateWithLifecycle()
    val elapsedSec by LivePttSessionManager.transmittingElapsedSec.collectAsStateWithLifecycle()
    val maxSec by LivePttSessionManager.maxPttSeconds.collectAsStateWithLifecycle()
    val activeTheme by LivePttSessionManager.activePttTheme.collectAsStateWithLifecycle()
    val isLoudspeakerEnabled by LivePttSessionManager.isLoudspeakerEnabled.collectAsStateWithLifecycle()
    val isPttSilentMode by LivePttSessionManager.isPttSilentMode.collectAsStateWithLifecycle()
    val isBeepSilenced by LivePttSessionManager.isBeepSilenced.collectAsStateWithLifecycle()
    val isPttVoiceToTextEnabled by LivePttSessionManager.isPttVoiceToTextEnabled.collectAsStateWithLifecycle()
    val isLockScreenDndEnabled by LivePttSessionManager.isLockScreenDndEnabled.collectAsStateWithLifecycle()
    val isVolumeDownPttEnabled by LivePttSessionManager.isVolumeDownPttEnabled.collectAsStateWithLifecycle()
    val threadRequiresVoiceToText by LivePttSessionManager.threadRequiresVoiceToText.collectAsStateWithLifecycle()
    val threadDndActiveForMe by LivePttSessionManager.threadDndActiveForMe.collectAsStateWithLifecycle()
    val activeThreadHasLiveListener by LivePttSessionManager.activeThreadHasLiveListener.collectAsStateWithLifecycle()
    val activeThreadSenderSelfVttOn by LivePttSessionManager.activeThreadSenderSelfVttOn.collectAsStateWithLifecycle()
    val isVttFinalizing by LivePttSessionManager.isVttFinalizing.collectAsStateWithLifecycle()
    val isSpeechRecognizerReady by LivePttSessionManager.isSpeechRecognizerReady.collectAsStateWithLifecycle()
    val livePttTranscript by LivePttSessionManager.livePttTranscript.collectAsStateWithLifecycle()
    val lastPttTranscriptFeedback by LivePttSessionManager.lastPttTranscriptFeedback.collectAsStateWithLifecycle()
    val lastIncomingBeep by LivePttSessionManager.lastIncomingBeep.collectAsStateWithLifecycle()
    val beepLimitVersion by LivePttSessionManager.beepLimitVersion.collectAsStateWithLifecycle()
    val cachedRecentDm by DirectMessageNotificationHelper.recentDmForLockScreen.collectAsStateWithLifecycle()
    val isRecordingVoiceNote by LivePttSessionManager.isRecordingVolVoiceNote.collectAsStateWithLifecycle()
    val isSendingVoiceNote by LivePttSessionManager.isSendingVolVoiceNote.collectAsStateWithLifecycle()
    val voiceNoteElapsedSec by LivePttSessionManager.volVoiceNoteElapsedSec.collectAsStateWithLifecycle()
    val isVolumeDownVoiceNoteEnabled by LivePttSessionManager.isVolumeDownVoiceNoteEnabled.collectAsStateWithLifecycle()
    val pinnedVoiceNoteThreadId by LivePttSessionManager.volumeDownVoiceNoteTargetThreadId.collectAsStateWithLifecycle()
    val pinnedVoiceNotePeerName by LivePttSessionManager.volumeDownVoiceNoteTargetPeerName.collectAsStateWithLifecycle()
    val isAutoPlayVoiceNotesEnabled by VoiceNoteAutoPlayManager.isMasterEnabled.collectAsStateWithLifecycle()
    val autoPlayEnabledThreadIds by VoiceNoteAutoPlayManager.enabledThreadIds.collectAsStateWithLifecycle()
    val autoPlayingVoiceNoteSender by VoiceNoteAutoPlayManager.playingSenderName.collectAsStateWithLifecycle()
    LaunchedEffect(currentUserId) {
        VoiceNoteAutoPlayManager.ensureLoaded(context, currentUserId)
    }

    val effectiveDmList = remember(recentDms, cachedRecentDm, typingReplyTargetDm, selectedDmThreadId) {
        val base = if (recentDms.isNotEmpty()) {
            recentDms
        } else {
            listOfNotNull(cachedRecentDm)
        }
        val withTyping = if (typingReplyTargetDm != null && base.none { it.threadId == typingReplyTargetDm.threadId }) {
            listOf(typingReplyTargetDm) + base
        } else {
            base
        }
        val topThree = withTyping.take(3)
        val pinnedId = selectedDmThreadId ?: typingReplyTargetDm?.threadId
        if (!pinnedId.isNullOrBlank() && topThree.none { it.threadId == pinnedId }) {
            val pinned = withTyping.firstOrNull { it.threadId == pinnedId }
            if (pinned != null) topThree.take(2) + pinned else topThree
        } else {
            topThree
        }
    }
    val recentDm = remember(effectiveDmList, selectedDmThreadId, typingReplyTargetDm) {
        val targetId = selectedDmThreadId ?: typingReplyTargetDm?.threadId
        effectiveDmList.firstOrNull { it.threadId == targetId }
            ?: typingReplyTargetDm
            ?: effectiveDmList.firstOrNull()
    }

    // Whenever a genuinely new incoming DM message arrives while on the lock screen, refresh live names & roles.
    // If the user currently has a DM selected/typing/dictating, onRefreshRecentDms keeps them locked on that user.
    LaunchedEffect(cachedRecentDm?.threadId, cachedRecentDm?.senderId, cachedRecentDm?.messageText) {
        val incoming = cachedRecentDm ?: return@LaunchedEffect
        val alreadyDisplayed = recentDms.any {
            it.threadId == incoming.threadId &&
                it.senderId == incoming.senderId &&
                it.messageText == incoming.messageText
        }
        if (!alreadyDisplayed) {
            onRefreshRecentDms(incoming.threadId)
        }
    }

    // Mark the displayed lock-screen DM as read once per message content.
    val isDndEffectivelyOn = isLockScreenDndEnabled || threadDndActiveForMe
    val isVttEffectivelyOn = isPttVoiceToTextEnabled || threadRequiresVoiceToText

    LaunchedEffect(
        showRecentDm,
        isControlsLocked,
        isDndEffectivelyOn,
        recentDm?.threadId,
        recentDm?.senderId,
        recentDm?.messageText,
        recentDm?.timestampMillis
    ) {
        val visibleDm = recentDm
        if ((showRecentDm || isControlsLocked) && !isDndEffectivelyOn && visibleDm != null) {
            onMarkDmViewed(visibleDm)
        }
    }

    val effectivePttThreadId = activeThreadId?.takeIf { it.isNotBlank() }
        ?: remember(activeThreadId) {
            LivePttSessionManager.getSavedLastThreadId(context).takeIf { it.isNotBlank() }
        }
    val effectivePeerName = peerName.ifBlank {
        remember(activeThreadId) { LivePttSessionManager.getSavedLastPeerName(context) }
    }

    var remainingBeeps by remember {
        mutableIntStateOf(LivePttSessionManager.getRemainingPttBeeps(context, effectivePttThreadId))
    }
    var beepCooldownSec by remember {
        mutableIntStateOf(LivePttSessionManager.getPttBeepCooldownSeconds(context, effectivePttThreadId))
    }

    LaunchedEffect(beepLimitVersion, effectivePttThreadId) {
        while (true) {
            remainingBeeps = LivePttSessionManager.getRemainingPttBeeps(context, effectivePttThreadId)
            beepCooldownSec = LivePttSessionManager.getPttBeepCooldownSeconds(context, effectivePttThreadId)
            if (beepCooldownSec <= 0) break
            delay(1_000L)
        }
    }

    var beepFeedbackText by remember { mutableStateOf<String?>(null) }
    var beepFeedbackIsError by remember { mutableStateOf(false) }

    LaunchedEffect(beepFeedbackText) {
        if (!beepFeedbackText.isNullOrBlank()) {
            delay(3_200L)
            beepFeedbackText = null
        }
    }

    LaunchedEffect(lastPttTranscriptFeedback) {
        if (!lastPttTranscriptFeedback.isNullOrBlank()) {
            delay(4_000L)
            LivePttSessionManager.clearPttTranscriptFeedback()
        }
    }

    LaunchedEffect(lastIncomingBeep?.timestampMillis, isDndEffectivelyOn) {
        if (isDndEffectivelyOn) return@LaunchedEffect
        val beep = lastIncomingBeep ?: return@LaunchedEffect
        val ageMs = System.currentTimeMillis() - beep.timestampMillis
        if (ageMs <= 20_000L) {
            beepFeedbackIsError = false
            beepFeedbackText = if (isBeepSilenced) {
                "Silent beep from ${beep.senderName} (${beep.channelName})"
            } else {
                "Beep from ${beep.senderName} (${beep.channelName})!"
            }
        }
    }

    LaunchedEffect(Unit) {
        LivePttSessionManager.limitReachedEvents.collect { msg ->
            if (msg.isNotBlank()) {
                beepFeedbackIsError = false
                beepFeedbackText = msg
            }
        }
    }

    LaunchedEffect(isLockScreenPttEnabled, isPreviewLaunch) {
        if (!isLockScreenPttEnabled && !isPreviewLaunch) {
            onClose()
        }
    }

    val hasLivePttConnection = (isConnected || isConnecting || isPttReconnectingAudio) && !activeThreadId.isNullOrBlank()
    val autoRecentDmVttMode = !isDndEffectivelyOn && !hasLivePttConnection && recentDm != null && recentDm?.voxOfficial != true
    val voiceReplyModeActive = !isDndEffectivelyOn && (
        (showRecentDm && isDmReplySelected && recentDm != null && recentDm?.voxOfficial != true) ||
            autoRecentDmVttMode
        )
    val isLocalPttVttOnlyMode = !voiceReplyModeActive && (
        isPttVoiceToTextEnabled ||
            isPttSilentMode ||
            activeThreadSenderSelfVttOn ||
            !activeThreadHasLiveListener
        )
    val standbyColor = when {
        voiceReplyModeActive -> Color(0xFF0EA5E9)
        isPttSilentMode -> Color(0xFFF97316)
        isLocalPttVttOnlyMode -> Color(0xFF0EA5E9)
        else -> parseHexOrFallback(activeTheme.standbyColorHex, Color(0xFF10B981))
    }
    val liveColor = when {
        voiceReplyModeActive -> Color(0xFF6366F1)
        isLocalPttVttOnlyMode -> Color(0xFF0EA5E9)
        else -> parseHexOrFallback(activeTheme.liveColorHex, Color(0xFFEF4444))
    }
    val ringColor = when {
        voiceReplyModeActive -> Color(0xFF38BDF8)
        isPttSilentMode -> Color(0xFFFB923C)
        isLocalPttVttOnlyMode -> Color(0xFF38BDF8)
        else -> parseHexOrFallback(activeTheme.ringGlowHex, Color(0xFF34D399))
    }
    val isActiveAction = if (voiceReplyModeActive) isDictating else isTransmitting
    val activeCoreColor = if (isActiveAction) liveColor else standbyColor

    val infiniteTransition = rememberInfiniteTransition(label = "lock_ptt_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActiveAction || remoteSpeakingName != null) 1.10f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActiveAction) 550 else 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lock_ptt_scale"
    )

    val requestedBgPreset = remember(lockScreenBgPresetId) {
        LockScreenBackgroundPreset.fromId(lockScreenBgPresetId)
    }
    val effectiveBgPreset = remember(requestedBgPreset, isLockScreenCustomBgUnlocked) {
        if (requestedBgPreset.requiresPro && !isLockScreenCustomBgUnlocked) {
            LockScreenBackgroundPreset.MIDNIGHT_NAVY
        } else {
            requestedBgPreset
        }
    }
    val customBgBitmap = remember(effectiveBgPreset, lockScreenBgPhotoBase64) {
        if (effectiveBgPreset != LockScreenBackgroundPreset.CUSTOM_PHOTO || lockScreenBgPhotoBase64.isBlank()) {
            null
        } else {
            runCatching {
                val bytes = Base64.decode(lockScreenBgPhotoBase64, Base64.DEFAULT)
                if (bytes.isEmpty()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                if (maxDim <= 0) return@runCatching null
                var sampleSize = 1
                while (maxDim / sampleSize > 1440) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    val (bgTopColor, bgMidColor, bgBottomColor) = remember(effectiveBgPreset, matchedAppTheme) {
        if (effectiveBgPreset == LockScreenBackgroundPreset.MATCH_APP_THEME) {
            matchedAppTheme.lockScreenGradientColors()
        } else {
            Triple(
                parseHexOrFallback(effectiveBgPreset.topHex, Color(0xFF060B18)),
                parseHexOrFallback(effectiveBgPreset.midHex, Color(0xFF0B162C)),
                parseHexOrFallback(effectiveBgPreset.bottomHex, Color(0xFF050A14))
            )
        }
    }

    val isDarkLockCanvas = remember(effectiveBgPreset, customBgBitmap, matchedAppTheme) {
        customBgBitmap != null ||
            effectiveBgPreset != LockScreenBackgroundPreset.MATCH_APP_THEME ||
            matchedAppTheme.isDark
    }
    val lockPalette = rememberLockScreenPalette(isDarkCanvas = isDarkLockCanvas)
    val vox = VoxTheme.colors

    var isControlsExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(isControlsLocked) {
        if (isControlsLocked) {
            isControlsExpanded = false
        }
    }
    BackHandler(enabled = isControlsExpanded) {
        isControlsExpanded = false
    }
    var overlayStageUiState: LockScreenStageUiState? = null
    var overlayStageActions: LockScreenStageActions? = null

    CompositionLocalProvider(
        LocalLockScreenPalette provides lockPalette,
        LocalBadgeOnDarkSurface provides isDarkLockCanvas
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed lock screen background (custom VOX Pro photo or gradient theme)
        if (customBgBitmap != null) {
            Image(
                bitmap = customBgBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.56f),
                                Color.Black.copy(alpha = 0.36f),
                                Color.Black.copy(alpha = 0.68f)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(bgTopColor, bgMidColor, bgBottomColor)
                        )
                    )
            )
        }

        com.example.ui.components.ReconnectingAudioPill(
            visible = isAnyAudioReconnecting || isPttReconnectingAudio || isVoiceCallReconnectingAudio,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp)
                .zIndex(20f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        val requestedLayout = remember(lockScreenLayoutId) {
            LockScreenLayoutOption.fromId(lockScreenLayoutId)
        }
        val selectedLayoutOption = remember(requestedLayout, isLockScreenLayoutsUnlocked) {
            if (requestedLayout.requiresVipProOrStaff && !isLockScreenLayoutsUnlocked) {
                LockScreenLayoutOption.CLASSIC_WALKIE
            } else {
                requestedLayout
            }
        }
        val effectiveLayout = remember(requestedLayout, matchedAppLayout, isLockScreenLayoutsUnlocked) {
            LockScreenLayoutOption.resolve(
                requested = requestedLayout,
                matchedAppLayout = matchedAppLayout,
                isLayoutsUnlocked = isLockScreenLayoutsUnlocked
            )
        }

        // Recent DM Preview, Multi-DM Switcher, Double-Tap Keyboard Reply & Voice-to-Text Reply Selector Area
        var reactionPickerTargetDm by remember { mutableStateOf<LockScreenRecentDm?>(null) }
        var reactionPickerTargetMessageId by remember { mutableStateOf<String?>(null) }
        var ownActionTargetDm by remember { mutableStateOf<LockScreenRecentDm?>(null) }
        var ownActionTargetItem by remember { mutableStateOf<LockScreenDmMessageItem?>(null) }
        var isConfirmingDeleteOwn by remember { mutableStateOf(false) }
        var isEditingOwnMessage by remember { mutableStateOf(false) }
        var editOwnDraftText by remember { mutableStateOf("") }
        val editFocusRequester = remember { FocusRequester() }
        var typedReplyText by remember { mutableStateOf("") }
        val replyFocusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current
        val activeDmReactions = recentDm?.let { reactionsByThreadId[it.threadId].orEmpty() }.orEmpty()
        val activeDmHistory = recentDm?.let { messageHistoryByThreadId[it.threadId].orEmpty() }.orEmpty()

        fun clearOwnMessageMode() {
            ownActionTargetDm = null
            ownActionTargetItem = null
            isConfirmingDeleteOwn = false
            isEditingOwnMessage = false
            editOwnDraftText = ""
            keyboardController?.hide()
        }

        BackHandler(enabled = isEditingOwnMessage) {
            isEditingOwnMessage = false
            editOwnDraftText = ""
            keyboardController?.hide()
        }
        BackHandler(enabled = !isEditingOwnMessage && ownActionTargetDm != null) {
            clearOwnMessageMode()
        }
        BackHandler(enabled = typingReplyTargetDm != null) {
            keyboardController?.hide()
            onSetTypingReplyTarget(null)
            typedReplyText = ""
        }
        BackHandler(enabled = reactionPickerTargetDm != null) {
            reactionPickerTargetDm = null
            reactionPickerTargetMessageId = null
        }
        BackHandler(enabled = isControlsLocked) {
            // Controls locked — ignore accidental back presses until unlocked
        }

        LaunchedEffect(typingReplyTargetDm?.threadId) {
            if (typingReplyTargetDm != null) {
                delay(60L)
                runCatching { replyFocusRequester.requestFocus() }
                keyboardController?.show()
            }
        }
        LaunchedEffect(isEditingOwnMessage) {
            if (isEditingOwnMessage) {
                delay(60L)
                runCatching { editFocusRequester.requestFocus() }
                keyboardController?.show()
            }
        }

        LaunchedEffect(isControlsLocked) {
            if (isControlsLocked) {
                clearOwnMessageMode()
                reactionPickerTargetDm = null
                reactionPickerTargetMessageId = null
            }
        }

        val recentDmSection: @Composable () -> Unit = {
        if ((showRecentDm || isControlsLocked) && !isDndEffectivelyOn) {
            val isReactionPickerOpen = reactionPickerTargetDm != null &&
                recentDm != null &&
                reactionPickerTargetDm?.threadId == recentDm.threadId
            val isOwnMessageActionsOpen = ownActionTargetDm != null &&
                recentDm != null &&
                ownActionTargetDm?.threadId == recentDm.threadId &&
                !isEditingOwnMessage
            val isEditingOwnMessageOpen = ownActionTargetDm != null &&
                recentDm != null &&
                ownActionTargetDm?.threadId == recentDm.threadId &&
                isEditingOwnMessage
            val isTypingReplyOpen = typingReplyTargetDm != null &&
                recentDm != null &&
                typingReplyTargetDm.threadId == recentDm.threadId &&
                !recentDm.voxOfficial &&
                !isEditingOwnMessageOpen &&
                !isOwnMessageActionsOpen
            val sendTypedReplyAction = {
                val target = typingReplyTargetDm ?: recentDm
                val trimmed = typedReplyText.trim()
                if (target != null && !target.voxOfficial && trimmed.isNotBlank() && !isSendingReply) {
                    onSendQuickTextReply(target, trimmed)
                    typedReplyText = ""
                    onSetTypingReplyTarget(null)
                    keyboardController?.hide()
                }
            }
            LockScreenRecentDmCard(
                recentDms = effectiveDmList,
                recentDm = recentDm,
                isControlsLocked = isControlsLocked,
                isSelected = !isControlsLocked && isDmReplySelected && recentDm != null,
                isPinned = !isControlsLocked && (isUserPinnedDm || isDmReplySelected) && recentDm != null,
                isReactionPickerOpen = isReactionPickerOpen,
                isReactingToDm = isReactingToDm,
                isOwnMessageActionsOpen = isOwnMessageActionsOpen,
                isConfirmingDeleteOwn = isConfirmingDeleteOwn,
                isEditingOwnMessageOpen = isEditingOwnMessageOpen,
                isTypingReplyOpen = isTypingReplyOpen,
                typedReplyText = typedReplyText,
                replyFocusRequester = replyFocusRequester,
                canEditOwnTargetMessage = ownActionTargetItem == null ||
                    (ownActionTargetItem?.messageType == DirectMessage.TYPE_TEXT &&
                        (ownActionTargetItem?.rawText?.isNotBlank() == true ||
                            ownActionTargetItem?.messageText?.removePrefix("You: ")?.trim()?.isNotBlank() == true)),
                editOwnDraftText = editOwnDraftText,
                editFocusRequester = editFocusRequester,
                isModifyingOwnMessage = isModifyingOwnMessage,
                newMsgThreadIds = newMsgWhileLockedThreadIds,
                isDictating = isDictating,
                isSendingReply = isSendingReply,
                liveTranscript = liveTranscript,
                currentUserId = currentUserId,
                latestReactions = activeDmReactions,
                threadHistory = activeDmHistory,
                layoutOption = effectiveLayout,
                onToggleSelect = {
                    if (isEditingOwnMessage || isTypingReplyOpen) return@LockScreenRecentDmCard
                    if (ownActionTargetDm != null) {
                        clearOwnMessageMode()
                    } else if (reactionPickerTargetDm != null) {
                        reactionPickerTargetDm = null
                        reactionPickerTargetMessageId = null
                    } else {
                        onToggleSelectRecentDm(recentDm)
                    }
                },
                onDoubleTapTypeReply = { target ->
                    if (target.voxOfficial) {
                        onShowReadOnlyNotice()
                    } else {
                        onCancelDictation()
                        clearOwnMessageMode()
                        reactionPickerTargetDm = null
                        reactionPickerTargetMessageId = null
                        onSetTypingReplyTarget(target)
                        LivePttSessionManager.triggerPttHaptic(context)
                    }
                },
                onLongPressReact = { target, msgItem ->
                    LivePttSessionManager.triggerPttHaptic(context)
                    onSetTypingReplyTarget(null)
                    keyboardController?.hide()
                    val isOwnMsg = !target.voxOfficial &&
                        msgItem != null &&
                        currentUserId.isNotBlank() &&
                        (msgItem.senderId == currentUserId || msgItem.messageText.startsWith("You: "))
                    if (isOwnMsg) {
                        reactionPickerTargetDm = null
                        reactionPickerTargetMessageId = null
                        onPinDmForEdit(target)
                        ownActionTargetDm = target
                        ownActionTargetItem = msgItem
                        isConfirmingDeleteOwn = false
                        isEditingOwnMessage = false
                    } else {
                        clearOwnMessageMode()
                        reactionPickerTargetDm = target
                        reactionPickerTargetMessageId = msgItem?.id
                    }
                },
                onSelectReactionEmoji = { emoji ->
                    val target = reactionPickerTargetDm ?: recentDm
                    if (target != null && !isReactingToDm) {
                        onReactToDm(target, emoji, reactionPickerTargetMessageId)
                        reactionPickerTargetDm = null
                        reactionPickerTargetMessageId = null
                    }
                },
                onDismissReactionPicker = {
                    reactionPickerTargetDm = null
                    reactionPickerTargetMessageId = null
                },
                onStartEditOwn = {
                    val target = ownActionTargetDm ?: recentDm
                    if (target != null && !target.voxOfficial) {
                        val initialText = ownActionTargetItem?.rawText?.takeIf { it.isNotBlank() }
                            ?: ownActionTargetItem?.messageText?.removePrefix("You: ")?.trim()
                            ?: target.messageText.removePrefix("You: ").trim()
                        editOwnDraftText = initialText
                        isConfirmingDeleteOwn = false
                        isEditingOwnMessage = true
                        onPinDmForEdit(target)
                    }
                },
                onEditOwnDraftChange = { editOwnDraftText = it },
                onSaveEditOwn = {
                    val target = ownActionTargetDm ?: recentDm
                    if (target != null && !isModifyingOwnMessage) {
                        onEditOwnMessage(target, ownActionTargetItem, editOwnDraftText) {
                            clearOwnMessageMode()
                        }
                    }
                },
                onCancelEditOwn = {
                    isEditingOwnMessage = false
                    editOwnDraftText = ""
                    keyboardController?.hide()
                },
                onRequestDeleteOwn = {
                    isConfirmingDeleteOwn = true
                },
                onCancelDeleteOwn = {
                    isConfirmingDeleteOwn = false
                },
                onConfirmDeleteOwn = {
                    val target = ownActionTargetDm ?: recentDm
                    if (target != null && !isModifyingOwnMessage) {
                        onDeleteOwnMessage(target, ownActionTargetItem) {
                            clearOwnMessageMode()
                        }
                    }
                },
                onOpenReactFromOwnActions = {
                    val target = ownActionTargetDm ?: recentDm
                    val msgId = ownActionTargetItem?.id
                    clearOwnMessageMode()
                    if (target != null) {
                        reactionPickerTargetDm = target
                        reactionPickerTargetMessageId = msgId
                    }
                },
                onDismissOwnActions = {
                    clearOwnMessageMode()
                },
                onSelectDm = { dm ->
                    clearOwnMessageMode()
                    reactionPickerTargetDm = null
                    reactionPickerTargetMessageId = null
                    if (typingReplyTargetDm != null && !dm.voxOfficial) {
                        onSetTypingReplyTarget(dm)
                    }
                    onSelectDmThread(dm)
                },
                onCycleDm = { delta ->
                    clearOwnMessageMode()
                    reactionPickerTargetDm = null
                    reactionPickerTargetMessageId = null
                    onCycleDm(delta)
                },
                onTypedReplyChange = { typedReplyText = it.take(500) },
                onSendTypedReply = sendTypedReplyAction,
                onDismissTypedReply = {
                    keyboardController?.hide()
                    onSetTypingReplyTarget(null)
                    typedReplyText = ""
                },
                onSendQuickTextReply = { quickText ->
                    recentDm?.let { onSendQuickTextReply(it, quickText) }
                },
                playingVoiceMessageId = playingVoiceMessageId,
                voicePlaybackProgress = voicePlaybackProgress,
                onTogglePlayVoiceNote = onTogglePlayVoiceNote,
                onOpenPhoto = onOpenPhoto,
                onOpenViewOnceSnap = onOpenViewOnceSnap,
                onOpenVideo = onOpenVideo,
                onReplyToPingKnock = { isGoAhead ->
                    recentDm?.let { onReplyToPingKnock(it, isGoAhead) }
                }
            )
        } else {
            val isHiddenByDnd = isDndEffectivelyOn
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isHiddenByDnd) vox.dangerBadge.container else lockPalette.cardSurface,
                shadowElevation = if (isHiddenByDnd) 0.dp else lockPalette.cardShadowElevation,
                border = BorderStroke(
                    1.dp,
                    if (isHiddenByDnd) vox.dangerBadge.border else lockPalette.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isHiddenByDnd) Modifier else Modifier.clickable(onClick = onShowRecentDm)
                    )
                    .testTag(
                        if (isHiddenByDnd) "lock_screen_dnd_hidden_dm_banner"
                        else "lock_screen_recent_dm_hidden_banner"
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isHiddenByDnd) Icons.Filled.DoNotDisturbOn else Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = if (isHiddenByDnd) vox.dangerBadge.content else lockPalette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isHiddenByDnd) {
                            "Do Not Disturb is ON • DMs, voice & video calls are hidden"
                        } else {
                            "Recent DM preview hidden • Tap to show on lock screen"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isHiddenByDnd) vox.dangerBadge.content else lockPalette.secondaryText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        } // end recentDmSection

        LaunchedEffect(Unit) {
            FriendCustomizationPrefs.ensureLoaded(context)
        }
        val stageLiveNamesMap = LocalLiveDisplayNamesByUserId.current
        val stageFriendNicknames by FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
        val sanitizedEffectivePeerName = remember(
            effectivePeerName,
            activeThreadIsGroup,
            currentUserId,
            stageLiveNamesMap
        ) {
            if (activeThreadIsGroup && effectivePeerName.isNotBlank()) {
                sanitizeLockScreenGroupTitle(
                    rawTitle = effectivePeerName,
                    currentUserId = currentUserId,
                    liveNamesMap = stageLiveNamesMap
                )
            } else {
                effectivePeerName
            }
        }
        val activeHeaderDm = if (voiceReplyModeActive) {
            recentDm
        } else {
            effectiveDmList.firstOrNull { it.threadId == effectivePttThreadId }
                ?: recentDm?.takeIf { !it.voxOfficial && !DirectThread.isGiftReceivedThreadId(it.threadId) }
                ?: effectiveDmList.firstOrNull { !it.voxOfficial && !DirectThread.isGiftReceivedThreadId(it.threadId) }
        }
        val activeAudioRouteLabel = when (audioOutputRoute) {
            AudioOutputRoute.SPEAKER -> "Loudspeaker"
            AudioOutputRoute.EARPIECE -> "Phone Speaker"
            AudioOutputRoute.BLUETOOTH -> "Bluetooth · BT Mic"
        }
        val statusText = when {
            isPttReconnectingAudio || isVoiceCallReconnectingAudio -> "Reconnecting audio…"
            isVoiceCallActive -> "On Voice Call · ${activeVoiceCallPeerName.ifBlank { "Private Chat" }}"
            isOutgoingVoiceCallRinging -> "Calling ${outgoingVoiceCallPeerName.ifBlank { "Private Chat" }}…"
            isVoiceCallConnecting -> "Connecting voice call…"
            voiceReplyModeActive && isSendingReply -> "Sending your reply…"
            voiceReplyModeActive && isDictating -> "Listening · Release to send"
            voiceReplyModeActive -> "Voice reply · Hold or tap button"
            !hasLivePttConnection && recentDm?.let { DirectThread.isGiftReceivedThreadId(it.threadId) } == true -> "Gift Received · Read-only"
            !hasLivePttConnection && recentDm?.voxOfficial == true -> "Official VOX notice · Read-only"
            !hasLivePttConnection -> "Tap Live PTT below to talk live"
            isLocalPttVttOnlyMode && isVttFinalizing -> "Sending voice-to-text…"
            isTransmitting && isPttSilentMode -> "Quiet Mode · Listening ${elapsedSec}s"
            isTransmitting && isLocalPttVttOnlyMode -> "Voice to Text · Listening ${elapsedSec}s"
            isTransmitting && isVttEffectivelyOn -> "Talking & Captions · ${elapsedSec}s / ${maxSec}s"
            isTransmitting -> "Talking · ${elapsedSec}s / ${maxSec}s"
            !remoteSpeakingName.isNullOrBlank() && !isPttSilentMode && !isDndEffectivelyOn ->
                "🎙️ $remoteSpeakingName is talking…"
            isPttSilentMode -> "Quiet Mode · Audio off, sends text"
            !activeThreadHasLiveListener && !effectivePttThreadId.isNullOrBlank() ->
                "${sanitizedEffectivePeerName.ifBlank { "Contact" }} is offline · Sends text"
            isPttVoiceToTextEnabled || activeThreadSenderSelfVttOn -> "Voice to Text · No live audio"
            isDndEffectivelyOn -> "Do Not Disturb is on"
            !remoteSpeakingName.isNullOrBlank() -> "🎙️ $remoteSpeakingName is talking…"
            isConnected && isVttEffectivelyOn -> "Live + Text · $activeAudioRouteLabel"
            isConnected -> "Ready to talk · $activeAudioRouteLabel"
            !effectivePttThreadId.isNullOrBlank() -> "Ready · Hold to talk"
            else -> "Select a message above to reply"
        }

        // Flexible Middle Stage — centers the Channel Header, Status Pill, and dynamically-sized
        // PTT button to fill any phone screen while guaranteeing it NEVER clips under bottom controls.
        val connectPttCandidate = remember(
            recentDm,
            effectiveDmList,
            effectivePttThreadId,
            sanitizedEffectivePeerName,
            currentUserId,
            stageLiveNamesMap,
            stageFriendNicknames
        ) {
            val dmTarget = recentDm?.takeIf { !it.voxOfficial && it.threadId.isNotBlank() }
                ?: effectiveDmList.firstOrNull { !it.voxOfficial && it.threadId.isNotBlank() }
            when {
                dmTarget != null -> dmTarget.threadId to resolveLockScreenDmTitle(
                    dm = dmTarget,
                    currentUserId = currentUserId,
                    liveNamesMap = stageLiveNamesMap,
                    friendNicknames = stageFriendNicknames,
                    fallbackLabel = if (dmTarget.isGroupConversation()) "Group DM" else "Private Chat"
                )
                !effectivePttThreadId.isNullOrBlank() -> effectivePttThreadId to sanitizedEffectivePeerName.ifBlank { "Last Chat" }
                else -> null
            }
        }
        val stageUiState = LockScreenStageUiState(
            effectiveLayout = effectiveLayout,
            selectedLayoutOption = selectedLayoutOption,
            matchedAppLayoutLabel = matchedAppLayout.label,
            selectedBgPreset = effectiveBgPreset,
            matchedAppThemeLabel = matchedAppTheme.label,
            isCustomBgUnlocked = isLockScreenCustomBgUnlocked,
            isLayoutsUnlocked = isLockScreenLayoutsUnlocked,
            showRecentDm = showRecentDm,
            isControlsLocked = isControlsLocked,
            isControlsExpanded = isControlsExpanded,
            voiceReplyModeActive = voiceReplyModeActive,
            hasLivePttConnection = hasLivePttConnection,
            isLocalPttVttOnlyMode = isLocalPttVttOnlyMode,
            isConnected = isConnected,
            isConnecting = isConnecting,
            isTransmitting = isTransmitting,
            isDictating = isDictating,
            isSendingReply = isSendingReply,
            isVttFinalizing = isVttFinalizing,
            isSpeechRecognizerReady = isSpeechRecognizerReady,
            isLoudspeakerEnabled = isLoudspeakerEnabled,
            audioOutputRoute = audioOutputRoute,
            isBluetoothAvailable = isBluetoothAvailable,
            isPttSilentMode = isPttSilentMode,
            isBeepSilenced = isBeepSilenced,
            isPttVoiceToTextEnabled = isPttVoiceToTextEnabled,
            isDndEffectivelyOn = isDndEffectivelyOn,
            isVolumeDownPttEnabled = isVolumeDownPttEnabled,
            isVolumeAdjustMode = isVolumeAdjustMode,
            phoneVolumePercent = phoneVolumePercent,
            elapsedSec = elapsedSec,
            maxSec = maxSec,
            remainingBeeps = remainingBeeps,
            beepCooldownSec = beepCooldownSec,
            remoteSpeakingName = remoteSpeakingName,
            remoteSpeakingUserId = remoteSpeakingUserId,
            remoteSpeakingTier = remoteSpeakingTier,
            isActiveThreadGroup = activeThreadIsGroup,
            effectivePttThreadId = effectivePttThreadId,
            effectivePeerName = sanitizedEffectivePeerName,
            currentUserId = currentUserId,
            recentDm = recentDm,
            activeHeaderDm = activeHeaderDm,
            connectPttCandidate = connectPttCandidate,
            statusText = statusText,
            activeCoreColor = activeCoreColor,
            liveColor = liveColor,
            ringColor = ringColor,
            pulseScale = pulseScale,
            replyFeedbackMessage = replyFeedbackMessage,
            replyFeedbackIsError = replyFeedbackIsError,
            livePttTranscript = livePttTranscript,
            lastPttTranscriptFeedback = lastPttTranscriptFeedback,
            beepFeedbackText = beepFeedbackText,
            beepFeedbackIsError = beepFeedbackIsError,
            isVoiceCallActive = isVoiceCallActive,
            isVoiceCallRinging = isOutgoingVoiceCallRinging,
            isVoiceCallConnecting = isVoiceCallConnecting,
            activeVoiceCallThreadId = activeVoiceCallThreadId,
            activeVoiceCallPeerName = activeVoiceCallPeerName.ifBlank { outgoingVoiceCallPeerName },
            isRecordingVoiceNote = isRecordingVoiceNote,
            isSendingVoiceNote = isSendingVoiceNote,
            voiceNoteElapsedSec = voiceNoteElapsedSec,
            isVolumeDownVoiceNoteEnabled = isVolumeDownVoiceNoteEnabled,
            voiceNoteTargetName = when {
                !pinnedVoiceNoteThreadId.isNullOrBlank() -> pinnedVoiceNotePeerName.ifBlank { "Pinned DM" }
                recentDm != null && !recentDm.voxOfficial -> resolveLockScreenDmTitle(
                    dm = recentDm,
                    currentUserId = currentUserId,
                    liveNamesMap = stageLiveNamesMap,
                    friendNicknames = stageFriendNicknames,
                    fallbackLabel = if (recentDm.isGroupConversation()) "Group DM" else "Private Chat"
                )
                else -> sanitizedEffectivePeerName
            },
            isAutoPlayVoiceNotesEnabled = isAutoPlayVoiceNotesEnabled,
            autoPlayEnabledDmCount = autoPlayEnabledThreadIds.size,
            autoPlayingVoiceNoteSender = autoPlayingVoiceNoteSender,
            canSendPingKnock = run {
                val dmTarget = recentDm?.takeIf { !it.voxOfficial && !it.isGroupConversation() && it.threadId.isNotBlank() }
                    ?: effectiveDmList.firstOrNull { !it.voxOfficial && !it.isGroupConversation() && it.threadId.isNotBlank() }
                dmTarget != null || (!activeThreadIsGroup && !effectivePttThreadId.isNullOrBlank())
            },
            pingTargetName = run {
                val dmTarget = recentDm?.takeIf { !it.voxOfficial && !it.isGroupConversation() && it.threadId.isNotBlank() }
                    ?: effectiveDmList.firstOrNull { !it.voxOfficial && !it.isGroupConversation() && it.threadId.isNotBlank() }
                when {
                    dmTarget != null -> resolveLockScreenDmTitle(
                        dm = dmTarget,
                        currentUserId = currentUserId,
                        liveNamesMap = stageLiveNamesMap,
                        friendNicknames = stageFriendNicknames,
                        fallbackLabel = "Private Chat"
                    )
                    !activeThreadIsGroup && !effectivePttThreadId.isNullOrBlank() -> sanitizedEffectivePeerName
                    else -> ""
                }
            }
        )
        val stageActions = LockScreenStageActions(
            onSelectLayout = onSelectLockScreenLayout,
            onSelectBgPreset = onSelectLockScreenBgPreset,
            onToggleShowRecentDm = onToggleShowRecentDm,
            onClose = onClose,
            onConnectPttLive = onConnectPttLive,
            onDisconnectPttLive = { onDisconnectPttLive(effectivePttThreadId) },
            onToggleVoiceCall = onToggleVoiceCall,
            onSendBeep = {
                LivePttSessionManager.sendPttBeep(
                    context = context,
                    threadId = effectivePttThreadId
                ) { result ->
                    result.onSuccess { msg ->
                        beepFeedbackIsError = false
                        beepFeedbackText = msg
                    }.onFailure { err ->
                        beepFeedbackIsError = true
                        beepFeedbackText = err.message ?: "Unable to send beep right now."
                    }
                }
            },
            onToggleVolumeAdjustMode = onToggleVolumeAdjustMode,
            onStepPhoneVolume = onStepPhoneVolume,
            onSetPhoneVolumePercent = onSetPhoneVolumePercent,
            onStartVoiceToTextReply = onStartVoiceToTextReply,
            onStopVoiceToTextReply = onStopVoiceToTextReply,
            onStartVoiceNote = onStartVoiceNote,
            onStopVoiceNote = onStopVoiceNote,
            onCancelVoiceNote = onCancelVoiceNote,
            onSelectAudioOutputRoute = onSelectAudioOutputRoute,
            onCycleAudioOutputRoute = onCycleAudioOutputRoute,
            onShowReadOnlyNotice = onShowReadOnlyNotice,
            onSetControlsExpanded = { expanded -> isControlsExpanded = expanded },
            onToggleAutoPlayVoiceNotes = {
                LivePttSessionManager.triggerPttHaptic(context)
                VoiceNoteAutoPlayManager.toggleMasterEnabled(context, currentUserId)
            },
            onSendPingKnock = {
                val dmTarget = recentDm?.takeIf { !it.voxOfficial && !it.isGroupConversation() && it.threadId.isNotBlank() }
                    ?: effectiveDmList.firstOrNull { !it.voxOfficial && !it.isGroupConversation() && it.threadId.isNotBlank() }
                onSendPingKnock(dmTarget)
            }
        )
        overlayStageUiState = stageUiState
        overlayStageActions = stageActions

        LaunchedEffect(Unit) {
            DirectMessageNotificationHelper.loadActiveUrgentBannerForLockScreen(context)
        }
        val activeLockScreenUrgentBanner by DirectMessageNotificationHelper.activeUrgentBannerForLockScreen
            .collectAsStateWithLifecycle()
        val visibleUrgentBanner = activeLockScreenUrgentBanner?.takeIf { !it.isExpired() }
        if (visibleUrgentBanner != null) {
            LockScreenUrgentBannerCard(
                alert = visibleUrgentBanner,
                onDismiss = {
                    DirectMessageNotificationHelper.dismissActiveUrgentBannerForLockScreen(
                        context = context,
                        threadId = visibleUrgentBanner.threadId
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
        }

        when (effectiveLayout) {
            LockScreenLayoutOption.CLEAN_STUDIO_GLASS -> {
                CleanStudioGlassLockScreenStage(
                    context = context,
                    state = stageUiState,
                    actions = stageActions,
                    recentDmSection = recentDmSection
                )
            }

            LockScreenLayoutOption.EXECUTIVE_DECK -> {
                ExecutiveCompactLockScreenStage(
                    context = context,
                    state = stageUiState,
                    actions = stageActions,
                    recentDmSection = recentDmSection
                )
            }

            LockScreenLayoutOption.COMMAND_CONSOLE -> {
                CommandConsoleLockScreenStage(
                    context = context,
                    state = stageUiState,
                    actions = stageActions,
                    recentDmSection = recentDmSection
                )
            }

            LockScreenLayoutOption.MINIMAL_DRIVE -> {
                MinimalDriveLockScreenStage(
                    context = context,
                    state = stageUiState,
                    actions = stageActions,
                    recentDmSection = recentDmSection
                )
            }

            LockScreenLayoutOption.TACTICAL_SPLIT -> {
                BroadcastProLockScreenStage(
                    context = context,
                    state = stageUiState,
                    actions = stageActions,
                    recentDmSection = recentDmSection
                )
            }

            LockScreenLayoutOption.MATCH_APP_LAYOUT,
            LockScreenLayoutOption.CLASSIC_WALKIE -> {
                LockScreenProHeaderBar(
                    state = stageUiState,
                    actions = stageActions,
                    glassStyle = false,
                    modifier = Modifier.testTag("lock_screen_layout_classic_walkie")
                )

                Spacer(Modifier.height(8.dp))

                recentDmSection()

                val hasStageFeedbackBanner = !replyFeedbackMessage.isNullOrBlank() ||
                    (!voiceReplyModeActive && (livePttTranscript.isNotBlank() || !lastPttTranscriptFeedback.isNullOrBlank())) ||
                    !beepFeedbackText.isNullOrBlank()

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val isTallStage = maxHeight >= 240.dp
                    val titleToPillGap = if (isTallStage) 6.dp else 4.dp
                    val pillToPttGap = if (isTallStage) 14.dp else 8.dp
                    val reservedForHeaderAndBanners = (if (hasStageFeedbackBanner) 104.dp else 64.dp) +
                        titleToPillGap + pillToPttGap
                    val pttOuterSize = (maxHeight - reservedForHeaderAndBanners).coerceIn(88.dp, 168.dp)

                    // Subtle atmospheric radial spotlight behind the primary PTT dial
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        (if (isActiveAction) ringColor else vox.signatureGradientMid).copy(
                                            alpha = if (lockPalette.isDarkCanvas) {
                                                if (isActiveAction) 0.18f else 0.10f
                                            } else {
                                                if (isActiveAction) 0.16f else 0.10f
                                            }
                                        ),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val activeHeaderIsGroup = (activeHeaderDm?.isGroupConversation() == true) ||
                            (!voiceReplyModeActive && activeThreadIsGroup)
                        val activeHeaderTier = activeHeaderDm?.peerTierEnum() ?: StaffTier.USER
                        val activeHeaderUid = resolveLockScreenDmTargetUserId(activeHeaderDm, currentUserId)
                        val activeHeaderSpecial = isSpecialLockScreenDm(activeHeaderDm, treatGroupAsSpecial = true) ||
                            activeHeaderIsGroup
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            if (activeHeaderIsGroup) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = "Group conversation",
                                    tint = lockPalette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = if (voiceReplyModeActive && recentDm != null) {
                                    "Replying to ${
                                        resolveLockScreenDmTitle(
                                            dm = recentDm,
                                            currentUserId = currentUserId,
                                            liveNamesMap = stageLiveNamesMap,
                                            friendNicknames = stageFriendNicknames,
                                            fallbackLabel = if (recentDm.isGroupConversation()) "Group DM" else "Private Chat"
                                        )
                                    }"
                                } else if (!hasLivePttConnection) {
                                    connectPttCandidate?.second?.takeIf { it.isNotBlank() } ?: "VOX Walkie"
                                } else {
                                    activeHeaderDm?.let {
                                        resolveLockScreenDmTitle(
                                            dm = it,
                                            currentUserId = currentUserId,
                                            liveNamesMap = stageLiveNamesMap,
                                            friendNicknames = stageFriendNicknames,
                                            fallbackLabel = sanitizedEffectivePeerName.ifBlank {
                                                if (activeHeaderIsGroup) "Group Channel" else "Private Channel"
                                            }
                                        )
                                    } ?: sanitizedEffectivePeerName.ifBlank {
                                        if (activeHeaderIsGroup) "Group Channel" else "Private Channel"
                                    }
                                },
                                style = if (isTallStage) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = resolveLockScreenUsernameColor(
                                    tier = activeHeaderTier,
                                    userId = activeHeaderUid,
                                    isSpecialThread = activeHeaderSpecial,
                                    defaultColor = lockPalette.primaryText
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (activeHeaderIsGroup) {
                                LockScreenGroupBadge(onDarkSurface = lockPalette.isDarkCanvas)
                            } else {
                                LockScreenUserBadges(
                                    tier = activeHeaderTier,
                                    userId = activeHeaderUid,
                                    isSpecialThread = activeHeaderSpecial
                                )
                            }
                        }

                        Spacer(Modifier.height(titleToPillGap))

                        LockScreenStatusPill(state = stageUiState, glassStyle = false)

                        Spacer(Modifier.height(pillToPttGap))

                        LockScreenHeroPttDial(
                            context = context,
                            state = stageUiState,
                            actions = stageActions,
                            outerSize = pttOuterSize,
                            glassBezel = false
                        )

                        LockScreenStageFeedbackBanners(state = stageUiState)
                    }
                }

                Spacer(Modifier.height(6.dp))

                LockScreenAudioRouteBar(
                    state = stageUiState,
                    actions = stageActions,
                    glassStyle = false
                )

                Spacer(Modifier.height(6.dp))

                LockScreenActionDock(
                    context = context,
                    state = stageUiState,
                    actions = stageActions,
                    glassStyle = false
                )

                Spacer(Modifier.height(6.dp))

                LockScreenControlsDrawer(
                    context = context,
                    state = stageUiState,
                    actions = stageActions,
                    glassStyle = false
                )
            }
        }
        }

        // Lifted Lock-Screen Controls Sheet overlay (positioned higher above the bottom edge so buttons never squish)
        val sheetState = overlayStageUiState
        val sheetActions = overlayStageActions
        if (sheetState != null && sheetActions != null) {
            LockScreenControlsOverlaySheet(
                visible = isControlsExpanded && !isControlsLocked,
                context = context,
                state = sheetState,
                actions = sheetActions,
                onDismiss = { isControlsExpanded = false }
            )
        }
    }
    }
}

internal fun formatBeepCooldown(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}

@Composable
internal fun LockScreenQuickControlButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalLockScreenPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) {
            accentColor.copy(alpha = if (palette.isDarkCanvas) 0.22f else 0.14f)
        } else {
            palette.subtleSurface
        },
        border = BorderStroke(
            width = if (isActive) 1.25.dp else 1.dp,
            color = if (isActive) {
                accentColor.copy(alpha = if (palette.isDarkCanvas) 0.78f else 0.56f)
            } else {
                palette.subtleBorder
            }
        ),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) accentColor.copy(alpha = if (palette.isDarkCanvas) 0.30f else 0.20f)
                        else accentColor.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isActive && palette.isDarkCanvas) Color.White else accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

internal fun isSpecialLockScreenDm(
    dm: LockScreenRecentDm?,
    treatGroupAsSpecial: Boolean = true
): Boolean {
    if (dm == null) return true
    return dm.voxOfficial ||
        DirectThread.isGiftReceivedThreadId(dm.threadId) ||
        (treatGroupAsSpecial && dm.isGroupConversation())
}

internal fun resolveLockScreenDmTargetUserId(
    dm: LockScreenRecentDm?,
    currentUserId: String = ""
): String {
    if (dm == null) return ""
    if (dm.voxOfficial || DirectThread.isGiftReceivedThreadId(dm.threadId)) return ""
    val explicitPeer = dm.peerUserId.trim()
    if (explicitPeer.isNotBlank() && explicitPeer != currentUserId) return explicitPeer
    val fallbackSender = dm.senderId.trim()
    return if (fallbackSender.isNotBlank() && fallbackSender != currentUserId) fallbackSender else ""
}

private val LOCK_SCREEN_GROUP_SPLIT_REGEX = Regex("\\s*(?:,|&|\\band\\b)\\s*", RegexOption.IGNORE_CASE)

internal fun isGenericLockScreenPlaceholderName(name: String?): Boolean {
    val clean = name?.trim().orEmpty()
    if (clean.isBlank()) return true
    return clean.equals("You", ignoreCase = true) ||
        clean.equals("Member", ignoreCase = true) ||
        clean.equals("Private Message", ignoreCase = true) ||
        clean.equals("Private Chat", ignoreCase = true) ||
        clean.equals("Private Channel", ignoreCase = true) ||
        clean.equals("Direct Message", ignoreCase = true) ||
        clean.equals("Contact", ignoreCase = true) ||
        clean.equals("Friend", ignoreCase = true) ||
        clean.equals("User", ignoreCase = true) ||
        clean.equals("Unknown", ignoreCase = true) ||
        clean.equals("Group DM", ignoreCase = true) ||
        clean.equals("Group Chat", ignoreCase = true) ||
        clean.equals("Group Channel", ignoreCase = true)
}

/**
 * Defensively removes the signed-in user's own username from legacy cached/saved auto-generated
 * group DM titles like `"MyName, Sarah & Mike"` so the lockscreen never says
 * `"Replying to MyName, Sarah & Mike"`. Custom group names (e.g. `"Weekend Squad"`) are preserved.
 */
internal fun sanitizeLockScreenGroupTitle(
    rawTitle: String,
    currentUserId: String,
    liveNamesMap: Map<String, String> = emptyMap(),
    explicitSelfNames: List<String> = emptyList()
): String {
    val clean = rawTitle.trim()
    if (clean.isBlank()) return "Group DM"
    val looksLikeList = clean.contains(",") ||
        clean.contains(" & ") ||
        clean.contains(" and ", ignoreCase = true)
    if (!looksLikeList) return clean

    val selfNames = buildSet {
        if (currentUserId.isNotBlank()) {
            liveNamesMap[currentUserId]?.trim()?.takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
        }
        explicitSelfNames.forEach { n ->
            n.trim().takeIf { it.isNotBlank() }?.let { add(it.lowercase()) }
        }
        runCatching {
            Firebase.auth.currentUser?.displayName?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()?.let { add(it.lowercase()) }
        add("you")
    }
    if (selfNames.isEmpty()) return clean

    val tokens = clean.split(LOCK_SCREEN_GROUP_SPLIT_REGEX)
        .map { it.trim() }
        .filter { it.isNotBlank() }
    if (tokens.size < 2) return clean

    val hasSelfToken = tokens.any { it.lowercase() in selfNames }
    if (!hasSelfToken) return clean

    val others = tokens.filterNot { it.lowercase() in selfNames }
    return when {
        others.isEmpty() -> "Group DM"
        others.size == 1 -> others.first()
        others.size == 2 -> "${others[0]} & ${others[1]}"
        else -> "${others[0]} +${others.size - 1}"
    }
}

/**
 * Resolves the display title for a [LockScreenRecentDm] (used for stage headers, "Replying to …",
 * DM switcher chips, and group pills). Always prioritizes custom friend nicknames and live
 * directory names for 1-on-1 DMs, never falls back to `"You"`, and strips self-names from
 * legacy auto-generated Group DM titles.
 */
internal fun resolveLockScreenDmTitle(
    dm: LockScreenRecentDm?,
    currentUserId: String,
    liveNamesMap: Map<String, String> = emptyMap(),
    friendNicknames: Map<String, String> = emptyMap(),
    fallbackLabel: String = "Private Chat",
    explicitSelfNames: List<String> = emptyList()
): String {
    if (dm == null) return fallbackLabel
    if (DirectThread.isGiftReceivedThreadId(dm.threadId)) return DirectThread.GIFT_RECEIVED_TITLE
    if (dm.voxOfficial) return "VOX"
    if (dm.isGroupConversation()) {
        val raw = dm.threadTitle.trim()
        if (raw.isBlank() || raw.equals("Group DM", ignoreCase = true)) return "Group DM"
        return sanitizeLockScreenGroupTitle(
            rawTitle = raw,
            currentUserId = currentUserId,
            liveNamesMap = liveNamesMap,
            explicitSelfNames = explicitSelfNames
        )
    }
    val peerUid = resolveLockScreenDmTargetUserId(dm, currentUserId)
    val nickname = peerUid.takeIf { it.isNotBlank() }
        ?.let { friendNicknames[it]?.trim() }
        ?.takeIf { it.isNotBlank() }
    if (!nickname.isNullOrBlank()) return nickname

    val liveName = peerUid.takeIf { it.isNotBlank() }
        ?.let { liveNamesMap[it]?.trim() }
        ?.takeIf { !isGenericLockScreenPlaceholderName(it) }
    if (!liveName.isNullOrBlank()) return liveName

    val storedTitle = dm.threadTitle.trim()
    if (!isGenericLockScreenPlaceholderName(storedTitle)) return storedTitle

    val senderFallback = dm.senderName.trim()
    val isSenderOther = currentUserId.isBlank() || dm.senderId != currentUserId
    if (isSenderOther && !isGenericLockScreenPlaceholderName(senderFallback)) return senderFallback

    return storedTitle.takeIf { it.isNotBlank() && !it.equals("You", ignoreCase = true) } ?: fallbackLabel
}

/**
 * Resolves the actual sender display name for a message shown inside the LockScreen Recent DM box.
 * Prioritizes custom friend nicknames and live [LocalLiveDisplayNamesByUserId] entries over
 * potentially stale denormalized message/thread sender strings.
 */
internal fun resolveLockScreenMessageSenderName(
    recentDm: LockScreenRecentDm,
    viewedMessageItem: LockScreenDmMessageItem?,
    currentUserId: String,
    liveNamesMap: Map<String, String> = emptyMap(),
    friendNicknames: Map<String, String> = emptyMap(),
    explicitSelfNames: List<String> = emptyList()
): String {
    val isGiftThread = DirectThread.isGiftReceivedThreadId(recentDm.threadId)
    if (isGiftThread) return DirectThread.GIFT_RECEIVED_TITLE
    if (recentDm.voxOfficial) return "VOX"

    val isGroupDm = recentDm.isGroupConversation()
    val viewedSenderId = viewedMessageItem?.senderId?.trim()?.takeIf { it.isNotBlank() }
        ?: recentDm.senderId.trim()
    val isOwnViewedMsg = currentUserId.isNotBlank() && viewedSenderId == currentUserId
    if (isOwnViewedMsg) return "You"

    val isHiddenSender = viewedMessageItem?.senderName.equals("Hidden Member", ignoreCase = true) ||
        recentDm.senderName.equals("Hidden Member", ignoreCase = true)
    if (isHiddenSender) return "Hidden Member"

    val effectiveSenderUid = viewedSenderId.ifBlank {
        if (!isGroupDm) resolveLockScreenDmTargetUserId(recentDm, currentUserId) else ""
    }
    val nickname = effectiveSenderUid.takeIf { it.isNotBlank() }
        ?.let { friendNicknames[it]?.trim() }
        ?.takeIf { it.isNotBlank() }
    if (!nickname.isNullOrBlank()) return nickname

    val liveResolved = effectiveSenderUid.takeIf { it.isNotBlank() }
        ?.let { liveNamesMap[it]?.trim() }
        ?.takeIf { !isGenericLockScreenPlaceholderName(it) }
    val rawFromItem = viewedMessageItem?.senderName?.trim()
        ?.takeIf { !isGenericLockScreenPlaceholderName(it) }
    val rawFromRecentSender = recentDm.senderName.trim()
        .takeIf { !isGenericLockScreenPlaceholderName(it) }
    val fallback = if (isGroupDm) {
        rawFromRecentSender ?: "Member"
    } else {
        resolveLockScreenDmTitle(
            dm = recentDm,
            currentUserId = currentUserId,
            liveNamesMap = liveNamesMap,
            friendNicknames = friendNicknames,
            fallbackLabel = "Private Message",
            explicitSelfNames = explicitSelfNames
        )
    }
    val base = liveResolved ?: rawFromItem ?: fallback
    return if (effectiveSenderUid.isNotBlank()) {
        FriendCustomizationPrefs.resolveDisplayName(friendNicknames, effectiveSenderUid, base)
    } else {
        base
    }
}

@Composable
internal fun resolveLockScreenEffectiveTier(
    fallbackTier: StaffTier,
    userId: String?
): StaffTier {
    val cleanUid = userId?.trim().orEmpty()
    if (cleanUid.isBlank()) return fallbackTier
    val disguised = LocalDisguisedAdminUserIds.current
    val tiersByUid = LocalEffectiveStaffTiersByUserId.current
    return when {
        cleanUid in disguised -> tiersByUid[cleanUid] ?: StaffTier.USER
        fallbackTier == StaffTier.USER -> tiersByUid[cleanUid] ?: StaffTier.USER
        else -> fallbackTier
    }
}

@Composable
internal fun resolveLockScreenUsernameColor(
    tier: StaffTier,
    userId: String?,
    isSpecialThread: Boolean = false,
    defaultColor: Color = LocalLockScreenPalette.current.primaryText
): Color {
    if (isSpecialThread) return defaultColor
    val cleanUid = userId?.trim().orEmpty()
    val effectiveTier = resolveLockScreenEffectiveTier(tier, cleanUid)
    val hasCustomColor = cleanUid.isNotBlank() && !LocalCustomNameColors.current[cleanUid].isNullOrBlank()
    val isPro = cleanUid.isNotBlank() && cleanUid in LocalProUserIds.current
    return if (effectiveTier.isStaff() || hasCustomColor || isPro) {
        usernameColor(
            tier = effectiveTier,
            isPro = isPro,
            userId = cleanUid.ifBlank { null }
        )
    } else {
        defaultColor
    }
}

@Composable
internal fun LockScreenUserBadges(
    tier: StaffTier,
    userId: String?,
    isSpecialThread: Boolean = false
) {
    if (isSpecialThread) return
    val cleanUid = userId?.trim().orEmpty()
    val effectiveTier = resolveLockScreenEffectiveTier(tier, cleanUid)
    if (effectiveTier.isStaff() || cleanUid.isNotBlank()) {
        StaffTierBadge(tier = effectiveTier, userId = cleanUid.ifBlank { null })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LockScreenRecentDmCard(
    recentDms: List<LockScreenRecentDm>,
    recentDm: LockScreenRecentDm?,
    isControlsLocked: Boolean = false,
    isSelected: Boolean,
    isPinned: Boolean,
    isReactionPickerOpen: Boolean,
    isReactingToDm: Boolean,
    isOwnMessageActionsOpen: Boolean,
    isConfirmingDeleteOwn: Boolean,
    isEditingOwnMessageOpen: Boolean,
    isTypingReplyOpen: Boolean,
    typedReplyText: String,
    replyFocusRequester: FocusRequester,
    canEditOwnTargetMessage: Boolean,
    editOwnDraftText: String,
    editFocusRequester: FocusRequester,
    isModifyingOwnMessage: Boolean,
    newMsgThreadIds: Set<String>,
    isDictating: Boolean,
    isSendingReply: Boolean,
    liveTranscript: String,
    currentUserId: String,
    latestReactions: Map<String, String>,
    threadHistory: List<LockScreenDmMessageItem>,
    layoutOption: LockScreenLayoutOption = LockScreenLayoutOption.CLASSIC_WALKIE,
    onToggleSelect: () -> Unit,
    onDoubleTapTypeReply: (LockScreenRecentDm) -> Unit,
    onLongPressReact: (LockScreenRecentDm, LockScreenDmMessageItem?) -> Unit,
    onSelectReactionEmoji: (String) -> Unit,
    onDismissReactionPicker: () -> Unit,
    onStartEditOwn: () -> Unit,
    onEditOwnDraftChange: (String) -> Unit,
    onSaveEditOwn: () -> Unit,
    onCancelEditOwn: () -> Unit,
    onRequestDeleteOwn: () -> Unit,
    onCancelDeleteOwn: () -> Unit,
    onConfirmDeleteOwn: () -> Unit,
    onOpenReactFromOwnActions: () -> Unit,
    onDismissOwnActions: () -> Unit,
    onSelectDm: (LockScreenRecentDm) -> Unit,
    onCycleDm: (Int) -> Unit,
    onTypedReplyChange: (String) -> Unit,
    onSendTypedReply: () -> Unit,
    onDismissTypedReply: () -> Unit,
    onSendQuickTextReply: (String) -> Unit,
    playingVoiceMessageId: String? = null,
    voicePlaybackProgress: Float = 0f,
    onTogglePlayVoiceNote: (LockScreenDmMessageItem) -> Unit = {},
    onOpenPhoto: (LockScreenDmMessageItem) -> Unit = {},
    onOpenViewOnceSnap: (LockScreenDmMessageItem) -> Unit = {},
    onOpenVideo: (LockScreenDmMessageItem) -> Unit = {},
    onReplyToPingKnock: (Boolean) -> Unit = {}
) {
    val palette = LocalLockScreenPalette.current
    val vox = VoxTheme.colors
    val accentBlue = palette.accent
    val isHighlighted = isSelected || isReactionPickerOpen || isOwnMessageActionsOpen || isEditingOwnMessageOpen || isTypingReplyOpen
    val isGlass = layoutOption == LockScreenLayoutOption.CLEAN_STUDIO_GLASS ||
        layoutOption == LockScreenLayoutOption.MINIMAL_DRIVE
    val isExec = layoutOption == LockScreenLayoutOption.EXECUTIVE_DECK ||
        layoutOption == LockScreenLayoutOption.COMMAND_CONSOLE ||
        layoutOption == LockScreenLayoutOption.TACTICAL_SPLIT
    val cardShape = RoundedCornerShape(
        when {
            isGlass -> 24.dp
            isExec -> 20.dp
            else -> 22.dp
        }
    )
    val cardBorderBrush = when {
        isHighlighted -> Brush.verticalGradient(listOf(accentBlue.copy(alpha = 0.88f), accentBlue.copy(alpha = 0.45f)))
        isControlsLocked -> Brush.verticalGradient(
            listOf(vox.streakBadge.border, palette.cardBorder)
        )
        isGlass -> Brush.verticalGradient(
            listOf(palette.glassCardBorder, palette.cardBorder)
        )
        else -> Brush.verticalGradient(
            listOf(palette.cardBorder, palette.cardBorder.copy(alpha = 0.72f))
        )
    }
    val containerColor = when {
        isGlass -> palette.glassCardSurface
        isHighlighted -> palette.cardElevatedSurface
        else -> palette.cardSurface
    }
    val currentIndex = remember(recentDms, recentDm) {
        recentDms.indexOfFirst { it.threadId == recentDm?.threadId }.takeIf { it >= 0 } ?: 0
    }
    val quickReplies = remember {
        listOf("On my way", "Call you soon", "Got it 👍", "Busy right now", "Sounds good!")
    }

    val effectiveHistory = remember(recentDm, threadHistory, latestReactions) {
        if (recentDm == null) {
            emptyList()
        } else {
            val topHistory = threadHistory.firstOrNull()
            val senderMatchesTop = topHistory != null && (
                topHistory.senderId.isBlank() ||
                    recentDm.senderId.isBlank() ||
                    topHistory.senderId == recentDm.senderId
                )
            val matchesTop = topHistory != null && senderMatchesTop && (
                topHistory.messageText == recentDm.messageText ||
                    (recentDm.timestampMillis > 0L &&
                        topHistory.timestampMillis > 0L &&
                        kotlin.math.abs(topHistory.timestampMillis - recentDm.timestampMillis) <= 5_000L)
                )
            val currentItem = LockScreenDmMessageItem(
                id = if (matchesTop) topHistory?.id.orEmpty() else "",
                threadId = recentDm.threadId,
                senderId = if (matchesTop && !topHistory?.senderId.isNullOrBlank()) topHistory!!.senderId else recentDm.senderId,
                senderName = if (matchesTop && !topHistory?.senderName.isNullOrBlank()) topHistory!!.senderName else recentDm.senderName,
                senderTier = if (matchesTop && !topHistory?.senderTier.isNullOrBlank()) topHistory!!.senderTier else recentDm.senderTier,
                messageText = if (matchesTop && !topHistory?.messageText.isNullOrBlank()) {
                    topHistory?.messageText.orEmpty()
                } else {
                    recentDm.messageText
                },
                timestampMillis = recentDm.timestampMillis,
                reactionsByUserId = latestReactions,
                rawText = if (matchesTop) {
                    topHistory?.rawText.orEmpty()
                } else {
                    recentDm.messageText.removePrefix("You: ").trim()
                },
                messageType = if (matchesTop) topHistory?.messageType ?: DirectMessage.TYPE_TEXT else DirectMessage.TYPE_TEXT,
                isEdited = if (matchesTop) topHistory?.isEdited == true else false,
                audioBase64 = if (matchesTop) topHistory?.audioBase64.orEmpty() else "",
                audioDurationSec = if (matchesTop) topHistory?.audioDurationSec ?: 0L else 0L,
                imageBase64 = if (matchesTop) topHistory?.imageBase64.orEmpty() else "",
                isQuickVideo = if (matchesTop) topHistory?.isQuickVideo == true else false,
                isViewOnceSnap = if (matchesTop) topHistory?.isViewOnceSnap == true else false,
                viewOnceCaption = if (matchesTop) topHistory?.viewOnceCaption.orEmpty() else "",
                expiresAtMillis = if (matchesTop) topHistory?.expiresAtMillis ?: 0L else 0L
            )
            val olderItems = if (matchesTop) threadHistory.drop(1) else threadHistory
            listOf(currentItem) + olderItems
        }
    }
    val historyCount = effectiveHistory.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { historyCount }
    )
    val historyScope = rememberCoroutineScope()
    LaunchedEffect(recentDm?.threadId) {
        pagerState.scrollToPage(0)
    }
    LaunchedEffect(historyCount) {
        if (pagerState.currentPage >= historyCount) {
            pagerState.scrollToPage((historyCount - 1).coerceAtLeast(0))
        }
    }
    val safeHistoryIndex = pagerState.currentPage.coerceIn(0, (effectiveHistory.size - 1).coerceAtLeast(0))
    val viewedMessageItem = effectiveHistory.getOrNull(safeHistoryIndex)
    val isViewingOlderMessage = safeHistoryIndex > 0
    val displayedTimestampMillis = viewedMessageItem?.timestampMillis ?: recentDm?.timestampMillis ?: 0L
    val displayedReactions = viewedMessageItem?.reactionsByUserId ?: latestReactions

    val groupedReactions = remember(displayedReactions) {
        displayedReactions.values
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }
    val myReactionEmoji = displayedReactions[currentUserId]

    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.8f),
        label = "lock_screen_dm_swipe_offset"
    )
    val latestCanSwipe by rememberUpdatedState(!isControlsLocked && recentDms.size > 1 && !(isSelected || isPinned))
    val latestOnCycleDm by rememberUpdatedState(onCycleDm)

    Surface(
        shape = cardShape,
        color = containerColor,
        shadowElevation = palette.cardShadowElevation,
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, cardBorderBrush),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = animatedOffsetX * 0.42f }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        if (latestCanSwipe) {
                            change.consume()
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-96f, 96f)
                        }
                    },
                    onDragEnd = {
                        if (latestCanSwipe) {
                            when {
                                dragOffsetPx <= -42f -> latestOnCycleDm(1)
                                dragOffsetPx >= 42f -> latestOnCycleDm(-1)
                            }
                        }
                        dragOffsetPx = 0f
                    },
                    onDragCancel = {
                        dragOffsetPx = 0f
                    }
                )
            }
            .then(
                if (!isControlsLocked && recentDm != null && !isEditingOwnMessageOpen && !isTypingReplyOpen) {
                    Modifier.combinedClickable(
                        onClick = onToggleSelect,
                        onDoubleClick = { onDoubleTapTypeReply(recentDm) },
                        onLongClick = { onLongPressReact(recentDm, viewedMessageItem) }
                    )
                } else {
                    Modifier
                }
            )
            .testTag("lock_screen_recent_dm_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MarkChatUnread,
                        contentDescription = null,
                        tint = if (isHighlighted) accentBlue else palette.secondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when {
                            isTypingReplyOpen -> "Type Reply"
                            isEditingOwnMessageOpen -> "Edit Message"
                            isOwnMessageActionsOpen -> "Message Options"
                            isReactionPickerOpen -> "React to Message"
                            isSelected -> "Quick Reply Active"
                            else -> "Recent Messages"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isHighlighted) accentBlue else palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isControlsLocked) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = vox.streakBadge.container,
                        border = BorderStroke(1.dp, vox.streakBadge.border),
                        modifier = Modifier.testTag("lock_screen_recent_dm_locked_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Buttons locked",
                                tint = vox.streakBadge.content,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Locked",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = vox.streakBadge.content,
                                maxLines = 1
                            )
                        }
                    }
                } else if (recentDms.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            onClick = { onCycleDm(-1) },
                            shape = CircleShape,
                            color = palette.subtleSurface,
                            border = BorderStroke(1.dp, palette.subtleBorder),
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("lock_screen_dm_prev_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronLeft,
                                    contentDescription = "Previous DM",
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.testTag("lock_screen_dm_page_dots")
                        ) {
                            recentDms.forEachIndexed { idx, dmItem ->
                                val isCurrentDot = idx == currentIndex
                                val hasUnreadDot = !isCurrentDot && dmItem.threadId in newMsgThreadIds
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (isCurrentDot) 16.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCurrentDot -> accentBlue
                                                hasUnreadDot -> SafetyEmerald
                                                else -> palette.mutedText.copy(alpha = 0.40f)
                                            }
                                        )
                                )
                            }
                        }
                        Surface(
                            onClick = { onCycleDm(1) },
                            shape = CircleShape,
                            color = palette.subtleSurface,
                            border = BorderStroke(1.dp, palette.subtleBorder),
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("lock_screen_dm_next_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Next DM",
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else if (recentDm != null) {
                    val pillContext = LocalContext.current
                    LaunchedEffect(Unit) { FriendCustomizationPrefs.ensureLoaded(pillContext) }
                    val pillLiveNames = LocalLiveDisplayNamesByUserId.current
                    val pillFriendNicknames by FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()
                    val pillIsGroup = recentDm.isGroupConversation()
                    val pillViewedSenderId = viewedMessageItem?.senderId?.takeIf { it.isNotBlank() } ?: recentDm.senderId
                    val pillShowContactPill = pillIsGroup || (
                        !recentDm.voxOfficial &&
                            !DirectThread.isGiftReceivedThreadId(recentDm.threadId) &&
                            currentUserId.isNotBlank() &&
                            pillViewedSenderId == currentUserId
                        )
                    if (pillShowContactPill) {
                        val pillTitle = resolveLockScreenDmTitle(
                            dm = recentDm,
                            currentUserId = currentUserId,
                            liveNamesMap = pillLiveNames,
                            friendNicknames = pillFriendNicknames,
                            fallbackLabel = if (pillIsGroup) "Group DM" else "Private Chat"
                        )
                        val pillPeerUid = resolveLockScreenDmTargetUserId(recentDm, currentUserId)
                        val pillPeerTier = recentDm.peerTierEnum()
                        val pillSpecial = isSpecialLockScreenDm(recentDm, treatGroupAsSpecial = true)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accentSoftBg,
                            border = BorderStroke(1.dp, accentBlue.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag(
                                if (pillIsGroup) "lock_screen_group_thread_pill" else "lock_screen_single_contact_pill"
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                if (pillIsGroup) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = "Group conversation",
                                        tint = accentBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = pillTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = resolveLockScreenUsernameColor(
                                        tier = pillPeerTier,
                                        userId = pillPeerUid,
                                        isSpecialThread = pillSpecial,
                                        defaultColor = palette.primaryText
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 136.dp)
                                )
                            }
                        }
                    }
                }
            }

            val cardContext = LocalContext.current
            LaunchedEffect(Unit) {
                FriendCustomizationPrefs.ensureLoaded(cardContext)
            }
            val liveNamesMap = LocalLiveDisplayNamesByUserId.current
            val friendNicknames by FriendCustomizationPrefs.nicknames.collectAsStateWithLifecycle()

            // Easy horizontal toggle chips to switch between recent DMs with 1 tap
            if (recentDms.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("lock_screen_dm_switcher_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    recentDms.forEach { dmItem ->
                        val chipSelected = dmItem.threadId == recentDm?.threadId
                        val chipHasNewMsg = !chipSelected && dmItem.threadId in newMsgThreadIds
                        val chipIsGroup = dmItem.isGroupConversation()
                        val chipTier = dmItem.peerTierEnum()
                        val chipUserId = resolveLockScreenDmTargetUserId(dmItem, currentUserId)
                        val chipSpecial = isSpecialLockScreenDm(dmItem, treatGroupAsSpecial = true)
                        val chipLabel = resolveLockScreenDmTitle(
                            dm = dmItem,
                            currentUserId = currentUserId,
                            liveNamesMap = liveNamesMap,
                            friendNicknames = friendNicknames,
                            fallbackLabel = if (chipIsGroup) "Group DM" else "Private Chat"
                        )
                        Surface(
                            onClick = { onSelectDm(dmItem) },
                            enabled = !isControlsLocked,
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                chipSelected -> if (palette.isDarkCanvas) palette.accentSoftBg else palette.subtleSurface
                                chipHasNewMsg -> vox.onlineBadge.container
                                else -> palette.pillSurface
                            },
                            border = BorderStroke(
                                width = if (chipSelected || chipHasNewMsg) 1.5.dp else 1.dp,
                                color = when {
                                    chipSelected -> accentBlue
                                    chipHasNewMsg -> vox.onlineBadge.border
                                    else -> palette.pillBorder
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 32.dp)
                                .alpha(if (isControlsLocked && !chipSelected) 0.50f else 1f)
                                .testTag("lock_screen_dm_chip_${dmItem.threadId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            ) {
                                if (chipHasNewMsg) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(SafetyEmerald)
                                    )
                                }
                                if (chipIsGroup) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = "Group DM",
                                        tint = if (chipSelected) accentBlue else palette.secondaryText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (chipSelected || chipHasNewMsg) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = resolveLockScreenUsernameColor(
                                        tier = chipTier,
                                        userId = chipUserId,
                                        isSpecialThread = chipSpecial,
                                        defaultColor = if (chipSelected || chipHasNewMsg) {
                                            palette.primaryText
                                        } else {
                                            palette.secondaryText
                                        }
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 148.dp)
                                )
                                if (!chipIsGroup) {
                                    LockScreenUserBadges(
                                        tier = chipTier,
                                        userId = chipUserId,
                                        isSpecialThread = chipSpecial
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (recentDm == null) {
                Text(
                    text = "New messages will appear here so you can read and reply without unlocking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val isGroupDm = recentDm.isGroupConversation()
                val viewedSenderId = viewedMessageItem?.senderId?.takeIf { it.isNotBlank() } ?: recentDm.senderId
                val isGiftThread = DirectThread.isGiftReceivedThreadId(recentDm.threadId)
                val isHiddenSender = viewedMessageItem?.senderName.equals("Hidden Member", ignoreCase = true) ||
                    recentDm.senderName.equals("Hidden Member", ignoreCase = true)
                val actualSenderName = resolveLockScreenMessageSenderName(
                    recentDm = recentDm,
                    viewedMessageItem = viewedMessageItem,
                    currentUserId = currentUserId,
                    liveNamesMap = liveNamesMap,
                    friendNicknames = friendNicknames
                )
                val resolvedRecentDmTitle = resolveLockScreenDmTitle(
                    dm = recentDm,
                    currentUserId = currentUserId,
                    liveNamesMap = liveNamesMap,
                    friendNicknames = friendNicknames,
                    fallbackLabel = if (isGroupDm) "Group DM" else "Private Chat"
                )
                val actualSenderUid = when {
                    recentDm.voxOfficial || isGiftThread || isHiddenSender -> ""
                    viewedSenderId.isNotBlank() -> viewedSenderId
                    !isGroupDm -> resolveLockScreenDmTargetUserId(recentDm, currentUserId)
                    else -> ""
                }
                val actualSenderTier = when {
                    recentDm.voxOfficial || isGiftThread || isHiddenSender -> StaffTier.USER
                    viewedMessageItem != null && viewedMessageItem.senderId.isNotBlank() -> viewedMessageItem.senderTierEnum()
                    else -> recentDm.senderTierEnum()
                }
                val actualSenderSpecial = isSpecialLockScreenDm(recentDm, treatGroupAsSpecial = false) ||
                    isHiddenSender ||
                    (isGroupDm && actualSenderUid.isBlank())
                val avatarInitial = actualSenderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Clean personal initial avatar badge bound to the actual message sender
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(vox.primaryButtonBrush)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = avatarInitial,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = actualSenderName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = resolveLockScreenUsernameColor(
                                tier = actualSenderTier,
                                userId = actualSenderUid,
                                isSpecialThread = actualSenderSpecial,
                                defaultColor = palette.primaryText
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("lock_screen_message_sender_name")
                        )
                        LockScreenUserBadges(
                            tier = actualSenderTier,
                            userId = actualSenderUid,
                            isSpecialThread = actualSenderSpecial
                        )
                    }
                    if (displayedTimestampMillis > 0L) {
                        Text(
                            text = formatLockScreenTime(displayedTimestampMillis),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = palette.mutedText,
                            modifier = Modifier.testTag("lock_screen_recent_dm_timestamp")
                        )
                    }
                    if (isViewingOlderMessage || recentDm.voxOfficial || isSelected) {
                        Surface(
                            onClick = {
                                if (isViewingOlderMessage) {
                                    historyScope.launch { pagerState.animateScrollToPage(0) }
                                } else {
                                    onToggleSelect()
                                }
                            },
                            enabled = !isControlsLocked,
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                recentDm.voxOfficial -> vox.streakBadge.container
                                isViewingOlderMessage -> vox.proBadge.container
                                else -> palette.accentSoftBg
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    recentDm.voxOfficial -> vox.streakBadge.border
                                    isViewingOlderMessage -> vox.proBadge.border
                                    else -> palette.accentBorder
                                }
                            ),
                            modifier = Modifier.testTag("lock_screen_recent_dm_status_badge")
                        ) {
                            Text(
                                text = when {
                                    isViewingOlderMessage -> "${safeHistoryIndex + 1}/${effectiveHistory.size} · Latest"
                                    DirectThread.isGiftReceivedThreadId(recentDm.threadId) -> "Gift"
                                    recentDm.voxOfficial -> "Official"
                                    else -> "Replying"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isViewingOlderMessage -> vox.proBadge.content
                                    recentDm.voxOfficial -> vox.streakBadge.content
                                    else -> accentBlue
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                var activePageCanScrollDown by remember(recentDm.threadId) { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isTypingReplyOpen || isEditingOwnMessageOpen || isOwnMessageActionsOpen || isReactionPickerOpen ->
                            if (palette.isDarkCanvas) palette.cardElevatedSurface else palette.subtleSurface
                        else -> palette.subtleSurface
                    },
                    border = BorderStroke(
                        width = if (isTypingReplyOpen) 1.5.dp else 1.dp,
                        color = when {
                            isTypingReplyOpen -> accentBlue.copy(alpha = 0.84f)
                            isEditingOwnMessageOpen || isOwnMessageActionsOpen || isReactionPickerOpen ->
                                palette.accentBorder
                            isViewingOlderMessage -> vox.proBadge.border
                            else -> palette.subtleBorder
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            when {
                                isTypingReplyOpen -> Modifier.testTag("lock_screen_typed_reply_box")
                                isEditingOwnMessageOpen -> Modifier.testTag("lock_screen_edit_own_message_box")
                                isOwnMessageActionsOpen -> Modifier.testTag("lock_screen_own_message_actions_box")
                                isReactionPickerOpen -> Modifier.testTag("lock_screen_reaction_picker")
                                else -> Modifier.testTag("lock_screen_recent_dm_message_box")
                            }
                        )
                ) {
                    when {
                        isTypingReplyOpen -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = typedReplyText,
                                    onValueChange = onTypedReplyChange,
                                    enabled = !isSendingReply,
                                    placeholder = {
                                        Text(
                                            text = "Reply to $resolvedRecentDmTitle…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = palette.primaryText,
                                        lineHeight = 19.sp
                                    ),
                                    minLines = 1,
                                    maxLines = 3,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Send
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (typedReplyText.isNotBlank() && !isSendingReply) {
                                                onSendTypedReply()
                                            }
                                        }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.primaryText,
                                        unfocusedTextColor = palette.primaryText,
                                        cursorColor = accentBlue,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .focusRequester(replyFocusRequester)
                                        .testTag("lock_screen_typed_reply_input")
                                )
                                FilledTonalIconButton(
                                    onClick = onSendTypedReply,
                                    enabled = typedReplyText.isNotBlank() && !isSendingReply,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("lock_screen_typed_reply_send_button"),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = vox.primaryButtonStart,
                                        contentColor = vox.primaryButtonContent,
                                        disabledContainerColor = palette.subtleBorder,
                                        disabledContentColor = palette.mutedText
                                    )
                                ) {
                                    if (isSendingReply) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = vox.primaryButtonContent,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send typed message",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        isEditingOwnMessageOpen -> {
                            OutlinedTextField(
                                value = editOwnDraftText,
                                onValueChange = onEditOwnDraftChange,
                                enabled = !isModifyingOwnMessage,
                                placeholder = {
                                    Text(
                                        text = "Edit your message…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedText
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = palette.primaryText,
                                    lineHeight = 19.sp
                                ),
                                minLines = 1,
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (editOwnDraftText.trim().isNotEmpty() && !isModifyingOwnMessage) {
                                            onSaveEditOwn()
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = palette.primaryText,
                                    unfocusedTextColor = palette.primaryText,
                                    cursorColor = accentBlue,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .focusRequester(editFocusRequester)
                                    .testTag("lock_screen_edit_own_message_input")
                            )
                        }

                        isOwnMessageActionsOpen -> {
                            if (isConfirmingDeleteOwn) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Delete for everyone?",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = vox.dangerBadge.content,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = onCancelDeleteOwn,
                                        enabled = !isModifyingOwnMessage,
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.pillSurface,
                                        border = BorderStroke(1.dp, palette.pillBorder),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("lock_screen_delete_own_cancel")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = "Cancel",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.primaryText
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onConfirmDeleteOwn,
                                        enabled = !isModifyingOwnMessage,
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .height(34.dp)
                                            .testTag("lock_screen_delete_own_confirm")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            if (isModifyingOwnMessage) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(13.dp),
                                                    color = Color.White,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Confirm delete for everyone",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            Text(
                                                text = "Delete",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                                ) {
                                    if (canEditOwnTargetMessage) {
                                        Surface(
                                            onClick = onStartEditOwn,
                                            enabled = !isModifyingOwnMessage,
                                            shape = RoundedCornerShape(999.dp),
                                            color = palette.accentSoftBg,
                                            border = BorderStroke(1.dp, palette.accentBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                                .testTag("lock_screen_own_msg_edit_button")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Edit message",
                                                    tint = accentBlue,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Edit",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.primaryText,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = onRequestDeleteOwn,
                                        enabled = !isModifyingOwnMessage,
                                        shape = RoundedCornerShape(999.dp),
                                        color = vox.dangerBadge.container,
                                        border = BorderStroke(1.dp, vox.dangerBadge.border),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .testTag("lock_screen_own_msg_delete_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete message for everyone",
                                                tint = vox.dangerBadge.content,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Delete",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = vox.dangerBadge.content,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onOpenReactFromOwnActions,
                                        enabled = !isModifyingOwnMessage,
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.pillSurface,
                                        border = BorderStroke(1.dp, palette.pillBorder),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("lock_screen_own_msg_react_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.EmojiEmotions,
                                                contentDescription = "React to message",
                                                tint = vox.streakBadge.content,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "React",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.primaryText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        isReactionPickerOpen -> {
                            // Inline reaction picker inside the exact same 54.dp message slot — zero height shift!
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DirectMessage.ALLOWED_REACTIONS.forEachIndexed { idx, emoji ->
                                    val selectedEmoji = myReactionEmoji == emoji
                                    Surface(
                                        onClick = { onSelectReactionEmoji(emoji) },
                                        enabled = !isReactingToDm,
                                        shape = CircleShape,
                                        color = if (selectedEmoji) {
                                            palette.accentSoftBg
                                        } else {
                                            palette.pillSurface
                                        },
                                        border = BorderStroke(
                                            width = if (selectedEmoji) 2.dp else 1.dp,
                                            color = if (selectedEmoji) accentBlue else palette.pillBorder
                                        ),
                                        modifier = Modifier
                                            .size(42.dp)
                                            .testTag("lock_screen_react_emoji_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = emoji, fontSize = 20.sp)
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // reverseLayout = true lays older messages to the left of page 0,
                            // so scrolling/swiping right reveals older messages and scrolling left returns to page 0 (current).
                            HorizontalPager(
                                state = pagerState,
                                reverseLayout = true,
                                userScrollEnabled = !isControlsLocked && effectiveHistory.size > 1,
                                key = { page ->
                                    effectiveHistory.getOrNull(page)?.let { item ->
                                        "${recentDm.threadId}_${page}_${item.id}_${item.timestampMillis}"
                                    } ?: "${recentDm.threadId}_empty_$page"
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!isControlsLocked) {
                                            Modifier.combinedClickable(
                                                onClick = onToggleSelect,
                                                onDoubleClick = { onDoubleTapTypeReply(recentDm) },
                                                onLongClick = { onLongPressReact(recentDm, viewedMessageItem) }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) { page ->
                                val item = effectiveHistory.getOrNull(page)
                                val baseText = item?.messageText ?: recentDm.messageText
                                val pageText = if (item?.isEdited == true && !baseText.endsWith("(edited)")) {
                                    "$baseText (edited)"
                                } else {
                                    baseText
                                }
                                val pageScrollState = rememberScrollState()
                                LaunchedEffect(recentDm.threadId, page, pageText) {
                                    pageScrollState.scrollTo(0)
                                }
                                LaunchedEffect(
                                    page,
                                    safeHistoryIndex,
                                    pageScrollState.value,
                                    pageScrollState.maxValue
                                ) {
                                    if (page == safeHistoryIndex) {
                                        activePageCanScrollDown =
                                            pageScrollState.maxValue > 0 &&
                                                pageScrollState.value < pageScrollState.maxValue
                                    }
                                }
                                val hasMedia = item?.hasAnyMedia() == true
                                val showCaptionText = !hasMedia ||
                                    (item != null && item.rawText.isNotBlank())
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp, max = if (hasMedia) 128.dp else 96.dp)
                                        .verticalScroll(pageScrollState)
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (item != null && hasMedia) {
                                        val itemVoiceKey = item.id.ifBlank { "ls_voice_${item.timestampMillis}" }
                                        val isPlayingThisVoice = !playingVoiceMessageId.isNullOrBlank() &&
                                            playingVoiceMessageId == itemVoiceKey
                                        val pageGroupVoiceSender = if (isGroupDm) {
                                            resolveLockScreenMessageSenderName(
                                                recentDm = recentDm,
                                                viewedMessageItem = item,
                                                currentUserId = currentUserId,
                                                liveNamesMap = liveNamesMap,
                                                friendNicknames = friendNicknames
                                            )
                                        } else {
                                            null
                                        }
                                        LockScreenInlineMediaRow(
                                            item = item,
                                            isPlayingVoice = isPlayingThisVoice,
                                            voicePlaybackProgress = if (isPlayingThisVoice) voicePlaybackProgress else 0f,
                                            accentBlue = accentBlue,
                                            onTogglePlayVoice = onTogglePlayVoiceNote,
                                            onOpenPhoto = onOpenPhoto,
                                            onOpenViewOnceSnap = onOpenViewOnceSnap,
                                            onOpenVideo = onOpenVideo,
                                            enabled = !isControlsLocked,
                                            groupVoiceNoteSenderLabel = pageGroupVoiceSender
                                        )
                                    }
                                    if (showCaptionText) {
                                        val rawPageText = item?.rawText?.ifBlank { baseText } ?: baseText
                                        val isOwnPageMessage = !recentDm.voxOfficial &&
                                            currentUserId.isNotBlank() &&
                                            ((item?.senderId == currentUserId) || baseText.startsWith("You: "))
                                        val isIncomingPingPage = !recentDm.voxOfficial &&
                                            !isOwnPageMessage &&
                                            PingKnockManager.isPingKnockMessage(
                                                text = rawPageText,
                                                messageType = item?.messageType.orEmpty()
                                            )
                                        val renderedMessageText = when {
                                            isIncomingPingPage -> PingKnockManager.formatIncomingPingDisplay(
                                                resolveLockScreenMessageSenderName(
                                                    recentDm = recentDm,
                                                    viewedMessageItem = item,
                                                    currentUserId = currentUserId,
                                                    liveNamesMap = liveNamesMap,
                                                    friendNicknames = friendNicknames
                                                )
                                            )
                                            hasMedia && item != null -> item.rawText
                                            else -> pageText
                                        }
                                        Text(
                                            text = renderedMessageText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                lineHeight = 19.sp,
                                                fontWeight = if (isIncomingPingPage) FontWeight.SemiBold else FontWeight.Normal
                                            ),
                                            color = palette.primaryText,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("lock_screen_recent_dm_message_text")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Single permanent footer slot so actions swap in-place smoothly.
                // When viewing an incoming Ping/Knock, surface prominent one-tap "10-4, Go Ahead"
                // and "Busy — Talk Later" pills directly below the ping card.
                val showLiveDictationBar = isDictating || (isSendingReply && liveTranscript.isNotBlank())
                val viewedRawTextForPing = viewedMessageItem?.rawText?.ifBlank { viewedMessageItem.messageText }
                    ?: recentDm.messageText
                val isOwnViewedForPing = !recentDm.voxOfficial &&
                    currentUserId.isNotBlank() &&
                    ((viewedMessageItem?.senderId == currentUserId) ||
                        viewedRawTextForPing.startsWith("You: ") ||
                        (viewedMessageItem?.messageText?.startsWith("You: ") == true))
                val isIncomingPingViewed = !recentDm.voxOfficial &&
                    !isOwnViewedForPing &&
                    PingKnockManager.isPingKnockMessage(
                        text = viewedRawTextForPing,
                        messageType = viewedMessageItem?.messageType.orEmpty()
                    )
                val showIncomingPingReplyRow = isIncomingPingViewed &&
                    !isControlsLocked &&
                    !isTypingReplyOpen &&
                    !isEditingOwnMessageOpen &&
                    !isOwnMessageActionsOpen &&
                    !isReactionPickerOpen &&
                    !showLiveDictationBar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (showIncomingPingReplyRow) 38.dp else 32.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    when {
                        showIncomingPingReplyRow -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_screen_ping_reply_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val goAheadShape = RoundedCornerShape(999.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(36.dp)
                                        .clip(goAheadShape)
                                        .background(vox.primaryButtonBrush, goAheadShape)
                                        .clickable(enabled = !isSendingReply) {
                                            onReplyToPingKnock(true)
                                        }
                                        .padding(horizontal = 12.dp)
                                        .testTag("lock_screen_ping_go_ahead_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "10-4, Go Ahead",
                                            tint = vox.primaryButtonContent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "10-4, Go Ahead",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = vox.primaryButtonContent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onReplyToPingKnock(false) },
                                    enabled = !isSendingReply,
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.pillSurface,
                                    border = BorderStroke(1.dp, palette.pillBorder),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .height(36.dp)
                                        .testTag("lock_screen_ping_busy_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = "Busy, talk later",
                                            tint = palette.secondaryText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Busy — Talk Later",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        isTypingReplyOpen -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Replying to: ${viewedMessageItem?.messageText ?: recentDm.messageText}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = onDismissTypedReply,
                                    enabled = !isSendingReply,
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.pillSurface,
                                    border = BorderStroke(1.dp, palette.pillBorder),
                                    modifier = Modifier
                                        .height(26.dp)
                                        .testTag("lock_screen_typed_reply_close")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close keyboard reply",
                                            tint = palette.primaryText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Cancel",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primaryText
                                        )
                                    }
                                }
                            }
                        }

                        isEditingOwnMessageOpen -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Editing your message",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = onCancelEditOwn,
                                        enabled = !isModifyingOwnMessage,
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.pillSurface,
                                        border = BorderStroke(1.dp, palette.pillBorder),
                                        modifier = Modifier
                                            .height(26.dp)
                                            .testTag("lock_screen_edit_own_cancel")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = "Cancel",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.primaryText
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = onSaveEditOwn,
                                        enabled = editOwnDraftText.trim().isNotEmpty() && !isModifyingOwnMessage,
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (editOwnDraftText.trim().isNotEmpty()) vox.primaryButtonStart else palette.subtleSurface,
                                        modifier = Modifier
                                            .height(26.dp)
                                            .testTag("lock_screen_edit_own_save")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isModifyingOwnMessage) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(12.dp),
                                                    color = vox.primaryButtonContent,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Save edited message",
                                                    tint = if (editOwnDraftText.trim().isNotEmpty()) vox.primaryButtonContent else palette.mutedText,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = "Save",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (editOwnDraftText.trim().isNotEmpty()) vox.primaryButtonContent else palette.mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        isOwnMessageActionsOpen -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isConfirmingDeleteOwn) {
                                        "Removes for you and everyone in chat"
                                    } else {
                                        "Your message · Edit or delete for everyone"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isConfirmingDeleteOwn) vox.dangerBadge.content else accentBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = onDismissOwnActions,
                                    enabled = !isModifyingOwnMessage,
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.pillSurface,
                                    border = BorderStroke(1.dp, palette.pillBorder),
                                    modifier = Modifier
                                        .height(26.dp)
                                        .testTag("lock_screen_own_actions_close")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close message options",
                                            tint = palette.primaryText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Close",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primaryText
                                        )
                                    }
                                }
                            }
                        }

                        isReactionPickerOpen -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tap an emoji to react to $resolvedRecentDmTitle",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = onDismissReactionPicker,
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.pillSurface,
                                    border = BorderStroke(1.dp, palette.pillBorder),
                                    modifier = Modifier
                                        .height(26.dp)
                                        .testTag("lock_screen_reaction_picker_close")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close reaction picker",
                                            tint = palette.primaryText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Close",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.primaryText
                                        )
                                    }
                                }
                            }
                        }

                        showLiveDictationBar && !recentDm.voxOfficial -> {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.accentSoftBg,
                                border = BorderStroke(1.dp, palette.accentBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = liveTranscript.ifBlank { "Listening… speak your message now" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontStyle = if (liveTranscript.isBlank()) FontStyle.Italic else FontStyle.Normal,
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        isControlsLocked -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_screen_recent_dm_locked_notice"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = vox.streakBadge.content,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Buttons locked · Only PTT, Call & Connect active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = vox.streakBadge.content,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (groupedReactions.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.testTag("lock_screen_recent_dm_reactions_row")
                                    ) {
                                        groupedReactions.take(3).forEach { (emoji, count) ->
                                            val isMine = myReactionEmoji == emoji
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isMine) palette.accentSoftBg else palette.pillSurface,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (isMine) accentBlue else palette.pillBorder
                                                )
                                            ) {
                                                Text(
                                                    text = if (count > 1) "$emoji $count" else emoji,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.primaryText,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        isSelected && !recentDm.voxOfficial -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("lock_screen_quick_replies_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                quickReplies.forEachIndexed { idx, preset ->
                                    Surface(
                                        onClick = { onSendQuickTextReply(preset) },
                                        enabled = !isSendingReply,
                                        shape = RoundedCornerShape(999.dp),
                                        color = vox.onlineBadge.container,
                                        border = BorderStroke(1.dp, vox.onlineBadge.border),
                                        modifier = Modifier
                                            .height(28.dp)
                                            .testTag("lock_screen_quick_reply_$idx")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = preset,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = vox.onlineBadge.content
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // Clear 1-tap action chips (Quick · Type · React/Options) + any existing reactions
                            // so nobody has to guess double-tap or long-press gestures!
                            val isOwnViewedMessage = !recentDm.voxOfficial &&
                                viewedMessageItem != null &&
                                currentUserId.isNotBlank() &&
                                (viewedMessageItem.senderId == currentUserId || viewedMessageItem.messageText.startsWith("You: "))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!recentDm.voxOfficial) {
                                    Surface(
                                        onClick = onToggleSelect,
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.pillSurface,
                                        border = BorderStroke(1.dp, palette.pillBorder),
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("lock_screen_dm_action_quick_reply")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Quick reply",
                                                tint = palette.secondaryText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Quick Reply",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.primaryText
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onDoubleTapTypeReply(recentDm) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.pillSurface,
                                        border = BorderStroke(1.dp, palette.pillBorder),
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("lock_screen_dm_action_type_reply")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Type a reply",
                                                tint = palette.secondaryText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Type",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.primaryText
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    onClick = { onLongPressReact(recentDm, viewedMessageItem) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.pillSurface,
                                    border = BorderStroke(1.dp, palette.pillBorder),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("lock_screen_dm_action_react")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEmotions,
                                            contentDescription = if (isOwnViewedMessage) "Message options" else "React to message",
                                            tint = palette.secondaryText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        if (isOwnViewedMessage) {
                                            Text(
                                                text = "Options",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.primaryText
                                            )
                                        }
                                    }
                                }
                                if (groupedReactions.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.testTag("lock_screen_recent_dm_reactions_row")
                                    ) {
                                        groupedReactions.forEach { (emoji, count) ->
                                            val isMine = myReactionEmoji == emoji
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isMine) palette.accentSoftBg else palette.pillSurface,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (isMine) accentBlue else palette.pillBorder
                                                ),
                                                onClick = { onLongPressReact(recentDm, viewedMessageItem) }
                                            ) {
                                                Text(
                                                    text = if (count > 1) "$emoji $count" else emoji,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.primaryText,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (activePageCanScrollDown) {
                                    Text(
                                        text = "Scroll ↓",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = accentBlue,
                                        modifier = Modifier.padding(start = 4.dp)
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

/**
 * Waits until the active PTT pointer is physically lifted, consuming move events
 * along the way so parent scrollable containers cannot steal the gesture and
 * prematurely un-press the PTT button.
 */
internal suspend fun AwaitPointerEventScope.awaitPttPointerRelease(pointerId: PointerId) {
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

private fun formatLockScreenTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    val nowCal = java.util.Calendar.getInstance()
    val msgCal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val sameDay = nowCal.get(java.util.Calendar.YEAR) == msgCal.get(java.util.Calendar.YEAR) &&
        nowCal.get(java.util.Calendar.DAY_OF_YEAR) == msgCal.get(java.util.Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "h:mm a" else "MMM d, h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestampMillis))
}

private fun parseHexOrFallback(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { fallback }
}

internal data class LockScreenDmMessageItem(
    val id: String,
    val senderId: String,
    val senderName: String,
    val messageText: String,
    val timestampMillis: Long,
    val reactionsByUserId: Map<String, String> = emptyMap(),
    val rawText: String = "",
    val messageType: String = DirectMessage.TYPE_TEXT,
    val isEdited: Boolean = false,
    val threadId: String = "",
    val audioBase64: String = "",
    val audioDurationSec: Long = 0L,
    val imageBase64: String = "",
    val isQuickVideo: Boolean = false,
    val isViewOnceSnap: Boolean = false,
    val viewOnceCaption: String = "",
    val expiresAtMillis: Long = 0L,
    val senderTier: String = StaffTier.USER.name
) {
    fun senderTierEnum(): StaffTier = StaffTier.fromRaw(senderTier)
    fun hasVoiceNote(): Boolean = audioBase64.isNotBlank() && !isQuickVideo
    fun hasPhoto(): Boolean = imageBase64.isNotBlank() && !isQuickVideo && !isViewOnceSnap
    fun hasAnyMedia(): Boolean = hasVoiceNote() || hasPhoto() || isQuickVideo || isViewOnceSnap

    fun toDirectMessage(): DirectMessage = DirectMessage(
        id = id,
        threadId = threadId,
        senderId = senderId,
        senderName = senderName,
        text = when {
            isQuickVideo -> DirectMessage.QUICK_VIDEO_MARKER
            isViewOnceSnap -> if (viewOnceCaption.isNotBlank()) {
                "${DirectMessage.VIEW_ONCE_SNAP_MARKER} $viewOnceCaption"
            } else {
                DirectMessage.VIEW_ONCE_SNAP_MARKER
            }
            else -> rawText
        },
        imageBase64 = imageBase64,
        audioBase64 = audioBase64,
        audioDurationSec = audioDurationSec,
        expiresAtMillis = expiresAtMillis,
        messageType = messageType,
        reactionsByUserId = reactionsByUserId,
        edited = isEdited
    )
}

@Composable
private fun LockScreenUrgentBannerCard(
    alert: UrgentDmBannerAlert,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = remember(alert.colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(alert.colorHex)) }
            .getOrDefault(Color(0xFFFF3B5C))
    }
    val dateTimeLine = remember(alert.createdAtMillis) { alert.dateTimeLine() }
    val author = alert.authorName.ifBlank { "Member" }
    val threadHeader = alert.threadTitle.ifBlank { if (alert.isGroup) "Group DM" else author }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xEB111827),
        border = BorderStroke(1.5.dp, accent),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("lockscreen_urgent_banner_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, end = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = "Urgent banner",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "URGENT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = threadHeader,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("lockscreen_urgent_banner_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss urgent banner alert",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = dateTimeLine,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = Color(0xFFCBD5E1),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .testTag("lockscreen_urgent_banner_datetime")
            )

            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.ExtraBold,
                            color = accent
                        )
                    ) {
                        append("$author: ")
                    }
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    ) {
                        append(alert.message)
                    }
                },
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .testTag("lockscreen_urgent_banner_message")
            )
        }
    }
}

