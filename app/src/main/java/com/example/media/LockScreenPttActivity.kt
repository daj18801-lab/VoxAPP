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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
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
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DirectMessage
import com.example.data.DirectThread
import com.example.data.DirectoryEntry
import com.example.data.StaffTier
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.FriendCustomizationPrefs
import com.example.notifications.LockScreenBackgroundPreset
import com.example.notifications.LockScreenRecentDm
import com.example.ui.components.StaffTierBadge
import com.example.ui.components.usernameColor
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.AppThemePreferences
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
    private var dictationTargetDm: LockScreenRecentDm? = null
    private var fallbackCommitRunnable: Runnable? = null
    private var stopGraceRunnable: Runnable? = null
    private var isDictationReady = false
    private var dictationReadyAtMs = 0L
    private val markedReadDmKeys = mutableSetOf<String>()
    private val localSentOverridesByThreadId = mutableMapOf<String, LockScreenRecentDm>()
    private var dictationLastEndedCleanly = true
    private var dictationRetriedBusy = false
    private var volumeDownDictationPressedAtMs = 0L
    private var volumeDownDictationStoppedOnDown = false

    private var isPreviewLaunch by mutableStateOf(false)
    private var showRecentDm by mutableStateOf(true)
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
    private var lockScreenBgPresetId by mutableStateOf(LockScreenBackgroundPreset.MIDNIGHT_NAVY.id)
    private var lockScreenBgPhotoBase64 by mutableStateOf("")
    private var isLockScreenCustomBgUnlocked by mutableStateOf(false)
    private var matchedAppTheme by mutableStateOf(AppThemeOption.MIDNIGHT_DARK)
    private var reactionsByThreadId by mutableStateOf<Map<String, Map<String, String>>>(emptyMap())
    private var isReactingToDm by mutableStateOf(false)
    private var pttSpamAlertDialog by mutableStateOf<LivePttSessionManager.PttSpamAlertEvent?>(null)
    private var pendingLockScreenPttConnect: Pair<String, String>? = null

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
        }
    }

    private fun refreshLockScreenBackgroundPrefs() {
        lockScreenBgPresetId = DirectMessageNotificationPrefs.getLockScreenBgPresetId(this)
        lockScreenBgPhotoBase64 = DirectMessageNotificationPrefs.getLockScreenBgPhotoBase64(this)
        isLockScreenCustomBgUnlocked = DirectMessageNotificationPrefs.isLockScreenCustomBgUnlocked(this)
        matchedAppTheme = AppThemePreferences.getLastResolvedTheme(this)
    }

    private fun isInCommunicationOrPtt(): Boolean {
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager
        val inComm = am?.mode == AudioManager.MODE_IN_COMMUNICATION ||
            am?.mode == AudioManager.MODE_IN_CALL
        val pttActive = LivePttSessionManager.isConnected.value ||
            LivePttSessionManager.isConnecting.value
        return inComm || pttActive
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
        fallbackDm: LockScreenRecentDm? = null
    ) {
        val cleanText = spokenText.trim().take(480)
        if (threadId.isBlank() || cleanText.isBlank()) return
        val uid = Firebase.auth.currentUser?.uid.orEmpty()
        val nowMs = System.currentTimeMillis()
        val formattedText = if (cleanText.startsWith("You: ")) cleanText else "You: $cleanText"

        val existing = recentDms.firstOrNull { it.threadId == threadId }
            ?: fallbackDm?.takeIf { it.threadId == threadId }
            ?: DirectMessageNotificationHelper.recentDmForLockScreen.value?.takeIf { it.threadId == threadId }

        val updatedDm = if (existing != null) {
            existing.copy(
                senderId = uid.ifBlank { existing.senderId },
                messageText = formattedText.take(500),
                timestampMillis = nowMs
            )
        } else {
            val peerTitle = LivePttSessionManager.activePeerName.value
                .ifBlank { LivePttSessionManager.getSavedLastPeerName(this) }
                .ifBlank { "Private Message" }
            LockScreenRecentDm(
                threadId = threadId,
                senderId = uid,
                senderName = peerTitle,
                threadTitle = peerTitle,
                messageText = formattedText.take(500),
                timestampMillis = nowMs
            )
        }

        localSentOverridesByThreadId[threadId] = updatedDm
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
        activeInstanceRef = java.lang.ref.WeakReference(this)
        isPreviewLaunch = intent?.getBooleanExtra(EXTRA_PREVIEW_MODE, false) == true
        val isManualLaunch = intent?.getBooleanExtra(EXTRA_MANUAL_LAUNCH, false) == true
        if (isPreviewLaunch || isManualLaunch) {
            dismissedUntilNextScreenOff = false
        } else if (dismissedUntilNextScreenOff) {
            finish()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        enableEdgeToEdge()

        showRecentDm = DirectMessageNotificationPrefs.isLockScreenRecentDmEnabled(this)
        refreshLockScreenBackgroundPrefs()
        DirectMessageNotificationHelper.ensureRecentDmLoaded(this)
        DirectMessageNotificationHelper.recentDmForLockScreen.value?.let { cached ->
            if (recentDms.isEmpty()) {
                recentDms = listOf(cached)
                selectedDmThreadId = cached.threadId
            }
        }
        refreshRecentDmFromFirestoreIfNeeded()
        LivePttSessionManager.syncAudioPrefs(this)
        warmUpSpeechRecognizers()

        // Ensure voice-to-text messages sent through the main lock-screen PTT button also appear
        // immediately on the Recent DM box.
        activityScope.launch {
            LivePttSessionManager.vttMessageSentEvents.collect { (sentThreadId, sentText) ->
                applySentMessageToRecentDm(threadId = sentThreadId, spokenText = sentText)
            }
        }

        activityScope.launch {
            LivePttSessionManager.pttSpamAlertEvents.collect { event ->
                pttSpamAlertDialog = event
                replyFeedbackIsError = true
                replyFeedbackMessage = event.message
            }
        }

        setContent {
            VoxStageTheme(darkTheme = true) {
                LockScreenPttContent(
                    isPreviewLaunch = isPreviewLaunch,
                    showRecentDm = showRecentDm,
                    lockScreenBgPresetId = lockScreenBgPresetId,
                    lockScreenBgPhotoBase64 = lockScreenBgPhotoBase64,
                    isLockScreenCustomBgUnlocked = isLockScreenCustomBgUnlocked,
                    matchedAppTheme = matchedAppTheme,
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
                    onToggleShowRecentDm = {
                        val next = !showRecentDm
                        showRecentDm = next
                        DirectMessageNotificationPrefs.setLockScreenRecentDmEnabled(this, next)
                        if (!next) {
                            cancelDictation()
                            isUserPinnedDm = false
                            isDmReplySelected = false
                            typingReplyTargetDm = null
                        }
                    },
                    onToggleSelectRecentDm = { dm ->
                        if (dm?.voxOfficial == true) {
                            isDmReplySelected = false
                            replyFeedbackIsError = false
                            replyFeedbackMessage = "Official VOX update messages are read-only."
                            return@LockScreenPttContent
                        }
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
                            LivePttSessionManager.triggerPttHaptic(this)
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
                        loadLatestMessageReactionsForThread(dm.threadId)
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
                    currentUserId = Firebase.auth.currentUser?.uid.orEmpty(),
                    reactionsByThreadId = reactionsByThreadId,
                    isReactingToDm = isReactingToDm,
                    onReactToDm = { dm, emoji ->
                        reactToLockScreenDm(dm, emoji)
                    },
                    isVolumeAdjustMode = isVolumeAdjustMode,
                    phoneVolumePercent = phoneVolumePercent,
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
                    onClose = { dismissLockScreenUntilNextScreenOff() }
                )
                val observedLoudspeaker by LivePttSessionManager.isLoudspeakerEnabled.collectAsStateWithLifecycle()
                val observedPttConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
                LaunchedEffect(observedLoudspeaker, observedPttConnected) {
                    refreshPhoneVolumePercent()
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
                BackHandler {
                    dismissLockScreenUntilNextScreenOff()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.notifications.VoxStageNotificationState.isLockScreenOpen = true
        refreshLockScreenBackgroundPrefs()
        refreshPhoneVolumePercent()
        warmUpSpeechRecognizers()
    }

    private fun warmUpSpeechRecognizers() {
        LivePttSessionManager.warmUpPttSpeechRecognizer(this)
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic && !isDictating && SpeechRecognizer.isRecognitionAvailable(this)) {
            runCatching { ensureSpeechRecognizer() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isPreviewLaunch = intent.getBooleanExtra(EXTRA_PREVIEW_MODE, false) == true
        val isManualLaunch = intent.getBooleanExtra(EXTRA_MANUAL_LAUNCH, false) == true
        if (isPreviewLaunch || isManualLaunch) {
            dismissedUntilNextScreenOff = false
        } else if (dismissedUntilNextScreenOff) {
            dismissLockScreenUntilNextScreenOff()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        showRecentDm = DirectMessageNotificationPrefs.isLockScreenRecentDmEnabled(this)
        refreshLockScreenBackgroundPrefs()
        DirectMessageNotificationHelper.ensureRecentDmLoaded(this)
        refreshRecentDmFromFirestoreIfNeeded()
        LivePttSessionManager.syncAudioPrefs(this)
        warmUpSpeechRecognizers()
    }

    private fun refreshRecentDmFromFirestoreIfNeeded(preferIncomingThreadId: String? = null) {
        val appContext = applicationContext
        val pinnedThreadIdSnapshot = selectedDmThreadId ?: typingReplyTargetDm?.threadId ?: dictationTargetDm?.threadId
        activityScope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val snap = db.collection("directThreads")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val eligibleThreads = snap.documents
                    .mapNotNull { it.toObject(DirectThread::class.java) }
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
                val peerIdsToLookup = topThreads
                    .mapNotNull { thread ->
                        when {
                            thread.voxOfficial -> null
                            thread.isGroup -> thread.lastMessageSenderId.takeIf { it.isNotBlank() && it != uid }
                            else -> thread.otherUserId(uid).takeIf { it.isNotBlank() }
                        }
                    }
                    .distinct()

                val directoryByUid: Map<String, DirectoryEntry> = coroutineScope {
                    peerIdsToLookup.map { peerId ->
                        async(Dispatchers.IO) {
                            val entry = runCatching {
                                db.collection("userDirectory").document(peerId).get().await()
                                    .toObject(DirectoryEntry::class.java)
                            }.getOrNull()
                            if (entry != null) peerId to entry else null
                        }
                    }.awaitAll().filterNotNull().toMap()
                }

                val nowMs = System.currentTimeMillis()
                val latestIncoming = eligibleThreads.firstOrNull { thread ->
                    val ts = thread.updatedAt?.toDate()?.time ?: 0L
                    val notExpired = ts == 0L || (nowMs - ts) < DirectMessage.DEFAULT_SELF_DELETE_MILLIS
                    notExpired &&
                        thread.lastMessageSenderId.isNotBlank() &&
                        thread.lastMessageSenderId != uid &&
                        thread.lastMessageText.isNotBlank()
                }
                if (latestIncoming != null && DirectMessageNotificationHelper.recentDmForLockScreen.value == null) {
                    val latestPeerId = if (latestIncoming.isGroup) {
                        latestIncoming.lastMessageSenderId
                    } else {
                        latestIncoming.otherUserId(uid)
                    }
                    val latestDir = directoryByUid[latestPeerId]
                    val resolvedLatestName = latestDir?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
                    val resolvedLatestTier = latestDir?.tierEnum()
                        ?: if (!latestIncoming.isGroup) latestIncoming.otherTier(uid) else StaffTier.USER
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
                        val ts = thread.updatedAt?.toDate()?.time ?: 0L
                        val isPreviewExpired = !thread.voxOfficial &&
                            ts > 0L &&
                            (nowMs - ts) >= DirectMessage.DEFAULT_SELF_DELETE_MILLIS
                        val rawLast = if (isPreviewExpired) "" else thread.lastMessageText.trim()
                        val formattedPreview = when {
                            rawLast.isBlank() -> "Tap to send a quick reply"
                            thread.lastMessageSenderId == uid -> "You: $rawLast"
                            else -> rawLast
                        }
                        val peerUid = when {
                            thread.voxOfficial -> ""
                            thread.isGroup -> thread.lastMessageSenderId.takeIf { it.isNotBlank() && it != uid }.orEmpty()
                            else -> thread.otherUserId(uid)
                        }
                        val peerDir = directoryByUid[peerUid]
                        val resolvedPeerName = peerDir?.effectiveDisplayName()?.trim()?.takeIf { it.isNotBlank() }
                        val resolvedPeerTier = when {
                            thread.voxOfficial -> StaffTier.USER
                            peerDir != null -> peerDir.tierEnum()
                            !thread.isGroup -> thread.otherTier(uid)
                            else -> StaffTier.USER
                        }
                        val rawContactTitle = when {
                            thread.voxOfficial -> "VOX"
                            thread.isGroup -> thread.displayTitle(uid).ifBlank { "Group DM" }
                            !resolvedPeerName.isNullOrBlank() -> resolvedPeerName
                            else -> thread.otherName(uid).ifBlank { "Private Message" }
                        }
                        val contactTitle = if (!thread.voxOfficial && !thread.isGroup && peerUid.isNotBlank()) {
                            FriendCustomizationPrefs.resolveDisplayName(appContext, peerUid, rawContactTitle)
                        } else {
                            rawContactTitle
                        }
                        val rawDisplaySender = when {
                            thread.voxOfficial -> "VOX"
                            thread.isGroup && thread.lastMessageSenderId.isNotBlank() && thread.lastMessageSenderId != uid ->
                                resolvedPeerName
                                    ?: thread.participantNamesById[thread.lastMessageSenderId].orEmpty().ifBlank { contactTitle }
                            else -> contactTitle
                        }
                        val displaySender = if (!thread.voxOfficial && peerUid.isNotBlank()) {
                            FriendCustomizationPrefs.resolveDisplayName(appContext, peerUid, rawDisplaySender)
                        } else {
                            rawDisplaySender
                        }
                        LockScreenRecentDm(
                            threadId = thread.id,
                            senderId = thread.lastMessageSenderId,
                            senderName = displaySender,
                            threadTitle = contactTitle,
                            messageText = formattedPreview.take(500),
                            timestampMillis = ts,
                            isGroup = thread.isGroup,
                            voxOfficial = thread.voxOfficial,
                            senderTier = resolvedPeerTier.name,
                            peerUserId = peerUid
                        )
                    }

                if (mappedDms.isNotEmpty() || localSentOverridesByThreadId.isNotEmpty()) {
                    launch(Dispatchers.Main.immediate) {
                        val mergeNowMs = System.currentTimeMillis()
                        // Prune stale local sent overrides older than 60s
                        val iter = localSentOverridesByThreadId.entries.iterator()
                        while (iter.hasNext()) {
                            if (mergeNowMs - iter.next().value.timestampMillis > 60_000L) {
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
                                    serverDm
                                } else {
                                    // Preserve fresh local sent VTT message against stale Firestore cache/lag,
                                    // while still picking up resolved display names & staff badges from serverDm.
                                    serverDm.copy(
                                        senderId = localSent.senderId,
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

    private fun loadLatestMessageReactionsForThread(threadId: String) {
        if (threadId.isBlank()) return
        val appContext = applicationContext
        activityScope.launch(Dispatchers.IO) {
            runCatching {
                val uid = Firebase.auth.currentUser?.uid ?: return@runCatching
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val snap = db.collection("directThreads").document(threadId)
                    .collection("messages")
                    .whereArrayContains("participantIds", uid)
                    .get()
                    .await()
                val latest = snap.documents
                    .mapNotNull { it.toObject(DirectMessage::class.java) }
                    .filter { msg ->
                        msg.id.isNotBlank() && !msg.isHiddenFor(uid) && !msg.isSystemNotice()
                    }
                    .maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                val map = latest?.reactionsByUserId.orEmpty()
                launch(Dispatchers.Main.immediate) {
                    reactionsByThreadId = reactionsByThreadId + (threadId to map)
                }
            }
        }
    }

    private fun reactToLockScreenDm(dm: LockScreenRecentDm, emoji: String) {
        if (dm.threadId.isBlank() || emoji !in DirectMessage.ALLOWED_REACTIONS || isReactingToDm) return
        isReactingToDm = true
        val appContext = applicationContext
        val targetLabel = dm.threadTitle.ifBlank { dm.senderName }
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
                val targetMsg = candidates.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                    ?: throw IllegalStateException("No message found to react to.")
                val next = targetMsg.reactionsByUserId.toMutableMap()
                val removed = next[uid] == emoji
                if (removed) {
                    next.remove(uid)
                } else {
                    next[uid] = emoji
                }
                threadRef.collection("messages").document(targetMsg.id)
                    .update("reactionsByUserId", next)
                    .await()
                Pair(next.toMap(), removed)
            }
            launch(Dispatchers.Main.immediate) {
                isReactingToDm = false
                outcome.onSuccess { (updatedReactions, removed) ->
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                    reactionsByThreadId = reactionsByThreadId + (dm.threadId to updatedReactions)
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val volumeDownPttOn = DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)
        val isVolumeUp = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
        val isVolumeDown = event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        // Route Volume Up always (and Volume Down whenever Volume Mode is ON or Vol-Down PTT is OFF)
        // directly to activeVolumeStream() so Loudspeaker volume turns up/down immediately.
        if (isVolumeUp || (isVolumeDown && (isVolumeAdjustMode || !volumeDownPttOn))) {
            if (event.action == KeyEvent.ACTION_DOWN) {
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
                                LivePttSessionManager.triggerPttHaptic(this)
                                startVoiceToTextDictation(activeDm)
                            }
                        }
                        return true
                    }
                    KeyEvent.ACTION_UP -> {
                        if (volumeDownDictationStoppedOnDown) {
                            volumeDownDictationStoppedOnDown = false
                        } else {
                            val heldMs = SystemClock.elapsedRealtime() - volumeDownDictationPressedAtMs
                            if (heldMs >= 400L) {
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
        com.example.notifications.VoxStageNotificationState.isLockScreenOpen = false
        // Release transmission, dictation, and temporary volume adjust mode safely when leaving lock screen
        if (isVolumeAdjustMode) {
            isVolumeAdjustMode = false
            LivePttSessionManager.setLockScreenVolumeAdjustActive(false)
        }
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.setTransmitting(this, false)
        }
        cancelDictation()
    }

    override fun onDestroy() {
        if (activeInstanceRef?.get() === this) {
            activeInstanceRef = null
        }
        com.example.notifications.VoxStageNotificationState.isLockScreenOpen = false
        isVolumeAdjustMode = false
        LivePttSessionManager.setLockScreenVolumeAdjustActive(false)
        cancelStopGrace()
        cancelFallbackCommit()
        destroySpeechRecognizer()
        activityScope.cancel()
        super.onDestroy()
    }

    private fun buildDictationSpeechIntent(): Intent {
        val langTag = Locale.getDefault().toLanguageTag().ifBlank { "en-US" }
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1_500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1_300L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1_000L)
        }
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
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            replyFeedbackIsError = true
            replyFeedbackMessage = "On-device voice-to-text recognition is unavailable on this device."
            return
        }

        // Only pause walkie audio / PTT speech capture if actively running so we avoid extra audio routing hops
        if (LivePttSessionManager.isSpeechCaptureActive()) {
            LivePttSessionManager.cancelPttSpeechCapture()
        }
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.setTransmitting(this, false)
        }
        runCatching {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager != null && audioManager.mode != AudioManager.MODE_NORMAL) {
                audioManager.mode = AudioManager.MODE_NORMAL
            }
        }

        cancelStopGrace()
        cancelFallbackCommit()
        dictationTargetDm = targetDm
        liveTranscript = ""
        replyFeedbackMessage = null
        replyFeedbackIsError = false
        isDictationReady = false
        dictationReadyAtMs = 0L
        dictationRetriedBusy = false
        isDictating = true

        try {
            val recognizer = ensureSpeechRecognizer(forceRecreate = !dictationLastEndedCleanly)
            dictationLastEndedCleanly = false
            recognizer.startListening(buildDictationSpeechIntent())
        } catch (err: Exception) {
            Log.w(TAG, "Failed to start lock-screen SpeechRecognizer", err)
            isDictating = false
            isDictationReady = false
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
        if (keepListeningIfNotReady &&
            (!isDictationReady || readyElapsedMs < 350L) &&
            liveTranscript.isBlank()
        ) {
            // Mic was still starting up or had just opened — stay hands-free so we don't drop the user's words
            return
        }
        cancelStopGrace()
        // Keep mic capture open 240ms after finger/key release to capture the final syllable cleanly
        val grace = Runnable {
            stopGraceRunnable = null
            if (!isDictating) return@Runnable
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
                    dictationReadyAtMs = 0L
                    dictationTargetDm = null
                    destroySpeechRecognizer()
                    mainHandler.postDelayed({ warmUpSpeechRecognizers() }, 250L)
                    if (target != null && captured.isNotBlank()) {
                        sendVoiceToTextDmReply(target, captured)
                    } else {
                        replyFeedbackIsError = true
                        replyFeedbackMessage = "Didn't catch any speech — tap or hold PTT and speak clearly."
                    }
                }
            }
            fallbackCommitRunnable = runnable
            mainHandler.postDelayed(runnable, 1_800L)
        }
        stopGraceRunnable = grace
        mainHandler.postDelayed(grace, 240L)
    }

    private fun cancelDictation() {
        cancelStopGrace()
        cancelFallbackCommit()
        isDictating = false
        isDictationReady = false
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
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
            // Ignored
        }
        speechRecognizer = null
        dictationLastEndedCleanly = true
    }

    private fun ensureSpeechRecognizer(forceRecreate: Boolean = false): SpeechRecognizer {
        if (!forceRecreate) {
            speechRecognizer?.let { return it }
        } else {
            destroySpeechRecognizer()
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        dictationLastEndedCleanly = true
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (!isDictating) return
                if (!isDictationReady) {
                    isDictationReady = true
                    dictationReadyAtMs = SystemClock.elapsedRealtime()
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                }
            }

            override fun onBeginningOfSpeech() {
                if (!isDictating) return
                isDictationReady = true
                if (dictationReadyAtMs == 0L) {
                    dictationReadyAtMs = SystemClock.elapsedRealtime()
                }
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onPartialResults(partialResults: Bundle?) {
                if (!isDictating) return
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
                val target = dictationTargetDm
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                    .ifBlank { liveTranscript.trim() }
                isDictating = false
                isDictationReady = false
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
                if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY &&
                    !dictationRetriedBusy &&
                    liveTranscript.isBlank()
                ) {
                    dictationRetriedBusy = true
                    runCatching {
                        val fresh = ensureSpeechRecognizer(forceRecreate = true)
                        dictationLastEndedCleanly = false
                        fresh.startListening(buildDictationSpeechIntent())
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
                dictationReadyAtMs = 0L
                dictationTargetDm = null
                if (isSilenceError) {
                    dictationLastEndedCleanly = true
                } else {
                    destroySpeechRecognizer()
                    mainHandler.postDelayed({ warmUpSpeechRecognizers() }, 250L)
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
        isQuickText: Boolean = false
    ) {
        val cleanText = spokenText.trim().take(500)
        if (cleanText.isBlank()) return

        isSendingReply = true
        replyFeedbackIsError = false
        val targetLabel = targetDm.threadTitle.ifBlank { targetDm.senderName }
        replyFeedbackMessage = if (isQuickText) {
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

                val batch = db.batch()
                batch.set(msgRef, msgPayload)
                batch.update(threadRef, threadUpdates)
                batch.commit().await()
                DirectMessageNotificationHelper.cancelThreadNotification(appContext, targetDm.threadId)
                formattedReplyText
            }

            launch(Dispatchers.Main.immediate) {
                isSendingReply = false
                outcome.onSuccess { sentDisplayText ->
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                    replyFeedbackIsError = false
                    replyFeedbackMessage = "Sent to $targetLabel: \"$sentDisplayText\""
                    liveTranscript = ""
                    applySentMessageToRecentDm(
                        threadId = targetDm.threadId,
                        spokenText = sentDisplayText,
                        fallbackDm = targetDm
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Failed to send lock-screen voice-to-text DM reply", err)
                    replyFeedbackIsError = true
                    replyFeedbackMessage = err.message ?: "Unable to send reply right now."
                }
            }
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

        fun createPreviewIntent(context: Context): Intent =
            Intent(context, LockScreenPttActivity::class.java).apply {
                putExtra(EXTRA_PREVIEW_MODE, true)
                putExtra(EXTRA_MANUAL_LAUNCH, true)
            }
    }
}

@Composable
private fun LockScreenPttContent(
    isPreviewLaunch: Boolean,
    showRecentDm: Boolean,
    lockScreenBgPresetId: String,
    lockScreenBgPhotoBase64: String,
    isLockScreenCustomBgUnlocked: Boolean,
    matchedAppTheme: AppThemeOption,
    recentDms: List<LockScreenRecentDm>,
    selectedDmThreadId: String?,
    isUserPinnedDm: Boolean,
    isDmReplySelected: Boolean,
    typingReplyTargetDm: LockScreenRecentDm?,
    newMsgWhileLockedThreadIds: Set<String>,
    isDictating: Boolean,
    isSendingReply: Boolean,
    liveTranscript: String,
    replyFeedbackMessage: String?,
    replyFeedbackIsError: Boolean,
    onToggleShowRecentDm: () -> Unit,
    onToggleSelectRecentDm: (LockScreenRecentDm?) -> Unit,
    onSetTypingReplyTarget: (LockScreenRecentDm?) -> Unit,
    onSelectDmThread: (LockScreenRecentDm) -> Unit,
    onCycleDm: (Int) -> Unit,
    onSendQuickTextReply: (LockScreenRecentDm, String) -> Unit,
    onStartVoiceToTextReply: (LockScreenRecentDm) -> Unit,
    onStopVoiceToTextReply: (keepListeningIfNotReady: Boolean) -> Unit,
    onCancelDictation: () -> Unit,
    onShowReadOnlyNotice: () -> Unit,
    onMarkDmViewed: (LockScreenRecentDm) -> Unit,
    onRefreshRecentDms: (incomingThreadId: String?) -> Unit,
    currentUserId: String,
    reactionsByThreadId: Map<String, Map<String, String>>,
    isReactingToDm: Boolean,
    onReactToDm: (LockScreenRecentDm, String) -> Unit,
    isVolumeAdjustMode: Boolean,
    phoneVolumePercent: Int,
    onToggleVolumeAdjustMode: () -> Unit,
    onStepPhoneVolume: (Int) -> Unit,
    onSetPhoneVolumePercent: (Int) -> Unit,
    onConnectPttLive: (threadId: String, peerName: String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activeThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val peerName by LivePttSessionManager.activePeerName.collectAsStateWithLifecycle()
    val isConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
    val isConnecting by LivePttSessionManager.isConnecting.collectAsStateWithLifecycle()
    val isLockScreenPttEnabled by LivePttSessionManager.isLockScreenPttEnabled.collectAsStateWithLifecycle()
    val isTransmitting by LivePttSessionManager.isTransmitting.collectAsStateWithLifecycle()
    val remoteSpeakingName by LivePttSessionManager.remoteSpeakingName.collectAsStateWithLifecycle()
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
    LaunchedEffect(showRecentDm, recentDm?.threadId, recentDm?.senderId, recentDm?.messageText) {
        val visibleDm = recentDm
        if (showRecentDm && visibleDm != null) {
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

    val isDndEffectivelyOn = isLockScreenDndEnabled || threadDndActiveForMe
    val isVttEffectivelyOn = isPttVoiceToTextEnabled || threadRequiresVoiceToText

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

    LaunchedEffect(lastIncomingBeep?.timestampMillis) {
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

    LaunchedEffect(isLockScreenPttEnabled, isPreviewLaunch) {
        if (!isLockScreenPttEnabled && !isPreviewLaunch) {
            onClose()
        }
    }

    val hasLivePttConnection = (isConnected || isConnecting) && !activeThreadId.isNullOrBlank()
    val autoRecentDmVttMode = !hasLivePttConnection && recentDm != null && recentDm?.voxOfficial != true
    val voiceReplyModeActive = (showRecentDm && isDmReplySelected && recentDm != null && recentDm?.voxOfficial != true) ||
        autoRecentDmVttMode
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
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Top Header with Privacy Toggle (Show/Hide Recent DM) & Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Lock screen PTT",
                        tint = ringColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "VOX • LOCK SCREEN",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onToggleShowRecentDm,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("lock_screen_toggle_recent_dm"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (showRecentDm) {
                            Color(0xFF0EA5E9).copy(alpha = 0.28f)
                        } else {
                            Color.Black.copy(alpha = 0.36f)
                        },
                        contentColor = if (showRecentDm) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.80f)
                    )
                ) {
                    Icon(
                        imageVector = if (showRecentDm) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (showRecentDm) {
                            "Hide recent DM on lock screen"
                        } else {
                            "Show recent DM on lock screen"
                        }
                    )
                }

                FilledTonalIconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("lock_screen_ptt_close_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.36f),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close lock-screen PTT"
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Recent DM Preview, Multi-DM Switcher, Double-Tap Keyboard Reply & Voice-to-Text Reply Selector Area (Pinned at Top)
        var reactionPickerTargetDm by remember { mutableStateOf<LockScreenRecentDm?>(null) }
        var typedReplyText by remember { mutableStateOf("") }
        val replyFocusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current
        val activeDmReactions = recentDm?.let { reactionsByThreadId[it.threadId].orEmpty() }.orEmpty()

        BackHandler(enabled = typingReplyTargetDm != null) {
            keyboardController?.hide()
            onSetTypingReplyTarget(null)
            typedReplyText = ""
        }
        BackHandler(enabled = reactionPickerTargetDm != null) {
            reactionPickerTargetDm = null
        }

        LaunchedEffect(typingReplyTargetDm?.threadId) {
            if (typingReplyTargetDm != null) {
                delay(60L)
                runCatching { replyFocusRequester.requestFocus() }
                keyboardController?.show()
            }
        }

        if (showRecentDm) {
            val isReactionPickerOpen = reactionPickerTargetDm != null &&
                recentDm != null &&
                reactionPickerTargetDm?.threadId == recentDm.threadId
            LockScreenRecentDmCard(
                recentDms = effectiveDmList,
                recentDm = recentDm,
                isSelected = isDmReplySelected && recentDm != null,
                isPinned = (isUserPinnedDm || isDmReplySelected) && recentDm != null,
                isReactionPickerOpen = isReactionPickerOpen,
                isReactingToDm = isReactingToDm,
                newMsgThreadIds = newMsgWhileLockedThreadIds,
                isDictating = isDictating,
                isSendingReply = isSendingReply,
                liveTranscript = liveTranscript,
                currentUserId = currentUserId,
                latestReactions = activeDmReactions,
                onToggleSelect = {
                    if (reactionPickerTargetDm != null) {
                        reactionPickerTargetDm = null
                    } else {
                        onToggleSelectRecentDm(recentDm)
                    }
                },
                onDoubleTapTypeReply = { target ->
                    if (target.voxOfficial) {
                        onShowReadOnlyNotice()
                    } else {
                        onCancelDictation()
                        reactionPickerTargetDm = null
                        onSetTypingReplyTarget(target)
                        LivePttSessionManager.triggerPttHaptic(context)
                    }
                },
                onLongPressReact = { target ->
                    LivePttSessionManager.triggerPttHaptic(context)
                    onSetTypingReplyTarget(null)
                    keyboardController?.hide()
                    reactionPickerTargetDm = target
                },
                onSelectReactionEmoji = { emoji ->
                    val target = reactionPickerTargetDm ?: recentDm
                    if (target != null && !isReactingToDm) {
                        onReactToDm(target, emoji)
                        reactionPickerTargetDm = null
                    }
                },
                onDismissReactionPicker = { reactionPickerTargetDm = null },
                onSelectDm = { dm ->
                    reactionPickerTargetDm = null
                    if (typingReplyTargetDm != null && !dm.voxOfficial) {
                        onSetTypingReplyTarget(dm)
                    }
                    onSelectDmThread(dm)
                },
                onCycleDm = { delta ->
                    reactionPickerTargetDm = null
                    onCycleDm(delta)
                },
                onSendQuickTextReply = { quickText ->
                    recentDm?.let { onSendQuickTextReply(it, quickText) }
                }
            )
            AnimatedVisibility(visible = typingReplyTargetDm != null) {
                val target = typingReplyTargetDm
                if (target != null) {
                    val sendTypedReplyAction = {
                        val trimmed = typedReplyText.trim()
                        if (trimmed.isNotBlank() && !isSendingReply) {
                            onSendQuickTextReply(target, trimmed)
                            typedReplyText = ""
                            onSetTypingReplyTarget(null)
                            keyboardController?.hide()
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0F172A).copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("lock_screen_typed_reply_box")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Type reply to ${target.threadTitle.ifBlank { target.senderName }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF38BDF8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = {
                                        keyboardController?.hide()
                                        onSetTypingReplyTarget(null)
                                        typedReplyText = ""
                                    },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("lock_screen_typed_reply_close")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close keyboard reply",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = typedReplyText,
                                    onValueChange = { typedReplyText = it.take(500) },
                                    placeholder = {
                                        Text(
                                            text = "Type your message…",
                                            color = Color.White.copy(alpha = 0.55f),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    },
                                    singleLine = false,
                                    maxLines = 3,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Send
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onSend = { sendTypedReplyAction() }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        cursorColor = Color(0xFF38BDF8),
                                        focusedBorderColor = Color(0xFF38BDF8),
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                        focusedContainerColor = Color.Black.copy(alpha = 0.35f),
                                        unfocusedContainerColor = Color.Black.copy(alpha = 0.28f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(replyFocusRequester)
                                        .testTag("lock_screen_typed_reply_input")
                                )
                                FilledTonalIconButton(
                                    onClick = sendTypedReplyAction,
                                    enabled = typedReplyText.isNotBlank() && !isSendingReply,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("lock_screen_typed_reply_send_button"),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = Color(0xFF0EA5E9),
                                        contentColor = Color.White,
                                        disabledContainerColor = Color.White.copy(alpha = 0.12f),
                                        disabledContentColor = Color.White.copy(alpha = 0.40f)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send typed message"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleShowRecentDm)
                    .testTag("lock_screen_recent_dm_hidden_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Recent DM preview hidden • Tap to show on lock screen",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Flexible Middle Stage — centers the Channel Header, Status Pill, and dynamically-sized
        // PTT button to fill any phone screen while guaranteeing it NEVER clips under bottom controls.
        val connectPttCandidate = remember(recentDm, effectiveDmList, effectivePttThreadId, effectivePeerName) {
            val dmTarget = recentDm?.takeIf { !it.voxOfficial && it.threadId.isNotBlank() }
                ?: effectiveDmList.firstOrNull { !it.voxOfficial && it.threadId.isNotBlank() }
            when {
                dmTarget != null -> dmTarget.threadId to dmTarget.threadTitle.ifBlank { dmTarget.senderName }.ifBlank { "Private Chat" }
                !effectivePttThreadId.isNullOrBlank() -> effectivePttThreadId to effectivePeerName.ifBlank { "Last Chat" }
                else -> null
            }
        }
        val showQuickConnectPttButton = !hasLivePttConnection
        val hasStageFeedbackBanner = !replyFeedbackMessage.isNullOrBlank() ||
            (!voiceReplyModeActive && (livePttTranscript.isNotBlank() || !lastPttTranscriptFeedback.isNullOrBlank())) ||
            !beepFeedbackText.isNullOrBlank()
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val isTallStage = maxHeight >= 250.dp
            val titleToPillGap = if (maxHeight >= 220.dp) 5.dp else 2.dp
            val pillToPttGap = if (maxHeight >= 220.dp) 10.dp else 5.dp
            val quickConnectReserve = if (showQuickConnectPttButton) 40.dp else 0.dp
            val reservedForHeaderAndBanners = (if (hasStageFeedbackBanner) 106.dp else 68.dp) +
                quickConnectReserve +
                titleToPillGap + pillToPttGap
            val pttOuterSize = (maxHeight - reservedForHeaderAndBanners).coerceIn(74.dp, 144.dp)
            val pttHaloSize = (pttOuterSize - 8.dp).coerceAtLeast(66.dp)
            val pttCoreSize = (pttOuterSize - 18.dp).coerceAtLeast(58.dp)
            val pttIconSize = (pttCoreSize * 0.27f).coerceIn(18.dp, 34.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
        // Active Channel / Reply Target Header
        val activeHeaderDm = if (voiceReplyModeActive) recentDm else effectiveDmList.firstOrNull { it.threadId == effectivePttThreadId }
        val activeHeaderTier = activeHeaderDm?.senderTierEnum() ?: StaffTier.USER
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Text(
                text = if (voiceReplyModeActive && recentDm != null) {
                    "Reply to ${recentDm.threadTitle.ifBlank { recentDm.senderName }}"
                } else if (!hasLivePttConnection) {
                    "VOX Lock Screen"
                } else {
                    activeHeaderDm?.threadTitle?.ifBlank { null }
                        ?: effectivePeerName.ifBlank { "Private Walkie Channel" }
                },
                style = if (isTallStage) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (activeHeaderTier.isStaff()) {
                    usernameColor(activeHeaderTier, userId = activeHeaderDm?.peerUserId.orEmpty())
                } else {
                    Color.White
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (activeHeaderTier.isStaff()) {
                StaffTierBadge(tier = activeHeaderTier)
            }
        }
        Spacer(Modifier.height(titleToPillGap))

        val statusText = when {
            voiceReplyModeActive && isSendingReply -> "SENDING VOICE-TO-TEXT REPLY…"
            voiceReplyModeActive && isDictating -> "LISTENING • Release or tap PTT to send"
            voiceReplyModeActive -> "VOICE-TO-TEXT • Press or hold PTT"
            !hasLivePttConnection && recentDm?.voxOfficial == true -> "Official VOX update is read-only"
            !hasLivePttConnection -> "No recent DM yet • Incoming DMs appear above"
            isLocalPttVttOnlyMode && isVttFinalizing -> "SENDING VOICE-TO-TEXT…"
            isTransmitting && isPttSilentMode -> "PTT SILENT • Voice-to-Text ${elapsedSec}s"
            isTransmitting && isLocalPttVttOnlyMode -> "VOICE-TO-TEXT • Listening ${elapsedSec}s"
            isTransmitting && isVttEffectivelyOn -> "ON AIR + VTT • ${elapsedSec}s / ${maxSec}s"
            isTransmitting -> "ON AIR • ${elapsedSec}s / ${maxSec}s"
            isPttSilentMode -> "PTT SILENT • No audio, PTT → Text"
            !activeThreadHasLiveListener && !effectivePttThreadId.isNullOrBlank() ->
                "${effectivePeerName.ifBlank { "Peer" }} PTT OFF • Voice-to-Text"
            isPttVoiceToTextEnabled || activeThreadSenderSelfVttOn -> "VOICE-TO-TEXT ONLY • No live audio"
            isDndEffectivelyOn -> "DO NOT DISTURB • Incoming PTT → Text"
            !remoteSpeakingName.isNullOrBlank() -> "$remoteSpeakingName is talking…"
            isConnected && isVttEffectivelyOn -> "LIVE + VTT • ${if (isLoudspeakerEnabled) "Loudspeaker" else "Phone Speaker"}"
            isConnected -> "LIVE STANDBY • ${if (isLoudspeakerEnabled) "Loudspeaker" else "Phone Speaker"}"
            !effectivePttThreadId.isNullOrBlank() -> "LOCK-SCREEN PTT READY"
            else -> "Select Recent DM above to reply by voice"
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = when {
                voiceReplyModeActive && isDictating -> Color(0xFF6366F1).copy(alpha = 0.36f)
                voiceReplyModeActive -> Color(0xFF0EA5E9).copy(alpha = 0.30f)
                isTransmitting -> liveColor.copy(alpha = 0.30f)
                isDndEffectivelyOn -> Color(0xFFE11D48).copy(alpha = 0.32f)
                !remoteSpeakingName.isNullOrBlank() -> Color(0xFF0EA5E9).copy(alpha = 0.30f)
                else -> Color.Black.copy(alpha = 0.34f)
            },
            modifier = Modifier.height(28.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSendingReply) {
                    CircularProgressIndicator(
                        color = Color(0xFF38BDF8),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        imageVector = when {
                            voiceReplyModeActive -> Icons.Filled.RecordVoiceOver
                            !remoteSpeakingName.isNullOrBlank() -> Icons.AutoMirrored.Filled.VolumeUp
                            else -> Icons.Filled.Radio
                        },
                        contentDescription = null,
                        tint = if (isActiveAction) liveColor else ringColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showQuickConnectPttButton) {
            Spacer(Modifier.height(6.dp))
            val targetName = connectPttCandidate?.second?.take(22)
            Surface(
                onClick = {
                    val candidate = connectPttCandidate
                    onConnectPttLive(candidate?.first.orEmpty(), candidate?.second.orEmpty())
                },
                shape = RoundedCornerShape(50),
                color = Color(0xFF10B981).copy(alpha = 0.26f),
                border = BorderStroke(1.25.dp, Color(0xFF34D399).copy(alpha = 0.85f)),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("lock_screen_connect_ptt_live_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Radio,
                        contentDescription = "Connect PTT Live",
                        tint = Color(0xFF6EE7B7),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (!targetName.isNullOrBlank()) {
                            "Connect PTT · $targetName"
                        } else {
                            "Connect PTT Live"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(pillToPttGap))

        val latestVoiceReplyMode by rememberUpdatedState(voiceReplyModeActive)
        val latestHasLivePtt by rememberUpdatedState(hasLivePttConnection)
        val latestRecentDm by rememberUpdatedState(recentDm)
        val latestIsDictating by rememberUpdatedState(isDictating)
        val latestIsLocalVttOnly by rememberUpdatedState(isLocalPttVttOnlyMode)
        val latestIsTransmitting by rememberUpdatedState(isTransmitting)
        val latestPttThreadId by rememberUpdatedState(effectivePttThreadId)
        val latestPeerName by rememberUpdatedState(effectivePeerName)

        // Responsive Lock-Screen Hold-to-Talk / Voice-to-Text Reply Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(pttOuterSize)
        ) {
            Box(
                modifier = Modifier
                    .size(pttHaloSize)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                (if (isActiveAction) liveColor else ringColor).copy(alpha = 0.44f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(pttCoreSize)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                activeCoreColor,
                                activeCoreColor.copy(alpha = 0.78f)
                            )
                        )
                    )
                    .border(
                        width = 3.dp,
                        color = if (isActiveAction) Color.White else ringColor,
                        shape = CircleShape
                    )
                    .testTag("lock_screen_ptt_hold_button")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            LivePttSessionManager.triggerPttHaptic(context)
                            val downAtMs = SystemClock.elapsedRealtime()
                            val targetDm = latestRecentDm
                            val targetPttTid = latestPttThreadId

                            if (latestVoiceReplyMode && targetDm != null) {
                                // Recent DM Voice-to-Text Reply mode (explicitly selected OR automatic when no live PTT is connected).
                                // Supports both hold-to-speak (hold >= 400ms & release) and quick tap-to-speak.
                                if (latestIsDictating) {
                                    onStopVoiceToTextReply(false)
                                    awaitPttPointerRelease(down.id)
                                } else {
                                    onStartVoiceToTextReply(targetDm)
                                    awaitPttPointerRelease(down.id)
                                    val heldMs = SystemClock.elapsedRealtime() - downAtMs
                                    if (heldMs >= 400L) {
                                        onStopVoiceToTextReply(true)
                                    }
                                }
                            } else if (!latestHasLivePtt) {
                                if (targetDm?.voxOfficial == true) {
                                    onShowReadOnlyNotice()
                                }
                                awaitPttPointerRelease(down.id)
                            } else if (latestIsLocalVttOnly && !targetPttTid.isNullOrBlank()) {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!hasMic) {
                                    (context as? android.app.Activity)?.let { act ->
                                        androidx.core.app.ActivityCompat.requestPermissions(
                                            act,
                                            arrayOf(Manifest.permission.RECORD_AUDIO),
                                            201
                                        )
                                    }
                                    awaitPttPointerRelease(down.id)
                                    return@awaitEachGesture
                                }
                                // Voice-to-Text ON or peer PTT OFF: NEVER transmit live audio — send voice-to-text to PTT peer.
                                // Supports both hold-to-speak and quick tap-to-speak.
                                if (latestIsTransmitting) {
                                    LivePttSessionManager.setTransmitting(
                                        context = context,
                                        transmitting = false,
                                        threadId = targetPttTid,
                                        peerName = latestPeerName,
                                        forceVoiceToTextOnly = true,
                                        keepListeningIfNotReady = false
                                    )
                                    awaitPttPointerRelease(down.id)
                                } else {
                                    LivePttSessionManager.setTransmitting(
                                        context = context,
                                        transmitting = true,
                                        threadId = targetPttTid,
                                        peerName = latestPeerName,
                                        forceVoiceToTextOnly = true
                                    )
                                    awaitPttPointerRelease(down.id)
                                    val heldMs = SystemClock.elapsedRealtime() - downAtMs
                                    if (heldMs >= 450L) {
                                        LivePttSessionManager.setTransmitting(
                                            context = context,
                                            transmitting = false,
                                            threadId = targetPttTid,
                                            peerName = latestPeerName,
                                            forceVoiceToTextOnly = true,
                                            keepListeningIfNotReady = true
                                        )
                                    }
                                }
                            } else if (!targetPttTid.isNullOrBlank()) {
                                // Standard Live PTT audio: strict press-and-hold
                                LivePttSessionManager.setTransmitting(
                                    context = context,
                                    transmitting = true,
                                    threadId = targetPttTid,
                                    peerName = latestPeerName
                                )
                                awaitPttPointerRelease(down.id)
                                LivePttSessionManager.setTransmitting(
                                    context = context,
                                    transmitting = false,
                                    threadId = targetPttTid,
                                    peerName = latestPeerName
                                )
                            } else {
                                awaitPttPointerRelease(down.id)
                            }
                        }
                    }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = when {
                            voiceReplyModeActive -> Icons.Filled.RecordVoiceOver
                            isLocalPttVttOnlyMode -> Icons.Filled.Subtitles
                            else -> Icons.Filled.Mic
                        },
                        contentDescription = when {
                            voiceReplyModeActive -> "Press or hold PTT to send voice-to-text DM reply"
                            isLocalPttVttOnlyMode -> "Press or hold PTT to send voice-to-text without live audio"
                            else -> "Hold to talk on lock screen"
                        },
                        tint = Color.White,
                        modifier = Modifier.size(pttIconSize)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = when {
                            voiceReplyModeActive && isSendingReply -> "SENDING…"
                            voiceReplyModeActive && isDictating -> "LISTENING"
                            voiceReplyModeActive -> "PRESS TO REPLY"
                            isLocalPttVttOnlyMode && isVttFinalizing -> "SENDING…"
                            isLocalPttVttOnlyMode && isTransmitting ->
                                if (isSpeechRecognizerReady) "LISTENING" else "STARTING…"
                            isLocalPttVttOnlyMode -> "VOICE TO TEXT"
                            isTransmitting -> "TALKING"
                            else -> "HOLD TO TALK"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isTallStage) 11.sp else 10.sp,
                            lineHeight = if (isTallStage) 13.sp else 11.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.5.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // DM Reply confirmation or error banner (rendered below PTT button so it never shifts PTT position)
        AnimatedVisibility(visible = !replyFeedbackMessage.isNullOrBlank()) {
            val feedbackColor = if (replyFeedbackIsError) Color(0xFFFCA5A5) else Color(0xFF6EE7B7)
            val feedbackBg = if (replyFeedbackIsError) {
                Color(0xFFEF4444).copy(alpha = 0.20f)
            } else {
                Color(0xFF10B981).copy(alpha = 0.20f)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = feedbackBg,
                border = BorderStroke(1.dp, feedbackColor.copy(alpha = 0.50f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("lock_screen_dm_reply_feedback")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = feedbackColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = replyFeedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = feedbackColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live PTT Voice-to-Text transcript & sent confirmation pill
        AnimatedVisibility(
            visible = !voiceReplyModeActive &&
                (livePttTranscript.isNotBlank() || !lastPttTranscriptFeedback.isNullOrBlank())
        ) {
            val showingLive = livePttTranscript.isNotBlank()
            val vttColor = if (showingLive) Color(0xFF38BDF8) else Color(0xFF10B981)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = vttColor.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, vttColor.copy(alpha = 0.60f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("lock_screen_ptt_vtt_live_transcript")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Subtitles,
                        contentDescription = null,
                        tint = vttColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (showingLive) {
                            "Transcribing: \"$livePttTranscript\""
                        } else {
                            lastPttTranscriptFeedback.orEmpty()
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Feedback pill for outgoing / incoming PTT Beep tones
        AnimatedVisibility(visible = !beepFeedbackText.isNullOrBlank()) {
            val pillColor = if (beepFeedbackIsError) Color(0xFFEF4444) else Color(0xFFF59E0B)
            Surface(
                shape = RoundedCornerShape(50),
                color = pillColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, pillColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .testTag("lock_screen_beep_feedback")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = pillColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = beepFeedbackText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Collapsible Bottom Lock-Screen Quick Controls drop-down to maximize open lockscreen space
        var controlsExpanded by remember { mutableStateOf(false) }
        val activeStatusSummary = remember(
            isLoudspeakerEnabled,
            isPttSilentMode,
            isPttVoiceToTextEnabled,
            isDndEffectivelyOn,
            isBeepSilenced,
            isVolumeAdjustMode
        ) {
            buildList {
                if (isLoudspeakerEnabled) add("Loud") else add("Earpiece")
                if (isPttSilentMode) add("Silent")
                if (isPttVoiceToTextEnabled) add("VTT")
                if (isDndEffectivelyOn) add("DND")
                if (isBeepSilenced) add("No Beep")
                if (isVolumeAdjustMode) add("Vol")
            }.joinToString(" · ")
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (controlsExpanded) {
                    Color.White.copy(alpha = 0.16f)
                } else {
                    Color.White.copy(alpha = 0.10f)
                },
                border = BorderStroke(
                    1.dp,
                    if (controlsExpanded) Color(0xFF38BDF8).copy(alpha = 0.65f)
                    else Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { controlsExpanded = !controlsExpanded }
                    .testTag("lock_screen_controls_dropdown_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (controlsExpanded) "Hide Controls" else "Controls",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = activeStatusSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = if (controlsExpanded) {
                            Icons.Filled.KeyboardArrowUp
                        } else {
                            Icons.Filled.KeyboardArrowDown
                        },
                        contentDescription = if (controlsExpanded) "Collapse controls" else "Expand controls",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (isVolumeDownPttEnabled && isVolumeAdjustMode && !controlsExpanded) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_screen_volume_slider_compact_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { onStepPhoneVolume(AudioManager.ADJUST_LOWER) },
                            modifier = Modifier.size(36.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Lower phone volume",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Slider(
                            value = phoneVolumePercent / 100f,
                            onValueChange = { fraction ->
                                onSetPhoneVolumePercent((fraction * 100f).toInt())
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFBBF24),
                                activeTrackColor = Color(0xFFF59E0B),
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = { onStepPhoneVolume(AudioManager.ADJUST_RAISE) },
                            modifier = Modifier.size(36.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Raise phone volume",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = controlsExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LockScreenQuickControlButton(
                            title = if (beepCooldownSec > 0) "Beep Limit" else "Beep",
                            subtitle = if (beepCooldownSec > 0) {
                                "Wait ${formatBeepCooldown(beepCooldownSec)} (0/5)"
                            } else {
                                "Beep & vibrate ($remainingBeeps/5)"
                            },
                            icon = Icons.Filled.NotificationsActive,
                            isActive = beepCooldownSec > 0,
                            accentColor = if (beepCooldownSec > 0) Color(0xFFEF4444) else Color(0xFFF59E0B),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_screen_ptt_beep_button"),
                            onClick = {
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
                            }
                        )
                        LockScreenQuickControlButton(
                            title = if (isLoudspeakerEnabled) "Loudspeaker" else "Phone Speaker",
                            subtitle = if (isLoudspeakerEnabled) "Tap for earpiece" else "Tap for loud",
                            icon = if (isLoudspeakerEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.Filled.PhoneInTalk
                            },
                            isActive = isLoudspeakerEnabled,
                            accentColor = Color(0xFF38BDF8),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_screen_ptt_speaker_toggle"),
                            onClick = { LivePttSessionManager.toggleLoudspeaker(context) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LockScreenQuickControlButton(
                            title = if (isPttSilentMode) "PTT Silent ON" else "PTT Silent",
                            subtitle = if (isPttSilentMode) {
                                "No audio • PTT → Text"
                            } else {
                                "Silent + PTT → Text"
                            },
                            icon = if (isPttSilentMode) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.Filled.Hearing
                            },
                            isActive = isPttSilentMode,
                            accentColor = Color(0xFFF97316),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_screen_ptt_silent_toggle"),
                            onClick = { LivePttSessionManager.togglePttSilentMode(context) }
                        )
                        LockScreenQuickControlButton(
                            title = if (isBeepSilenced) "Beeps Silenced" else "Beep Sound ON",
                            subtitle = if (isBeepSilenced) "Tap to allow beeps" else "Tap to silence beep",
                            icon = if (isBeepSilenced) {
                                Icons.Filled.NotificationsOff
                            } else {
                                Icons.Filled.Notifications
                            },
                            isActive = isBeepSilenced,
                            accentColor = Color(0xFFA855F7),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_screen_ptt_silence_beep_toggle"),
                            onClick = { LivePttSessionManager.toggleBeepSilenced(context) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LockScreenQuickControlButton(
                            title = if (isPttVoiceToTextEnabled) "Voice-to-Text ON" else "Voice-to-Text",
                            subtitle = if (isPttVoiceToTextEnabled) {
                                "No audio • Sends text"
                            } else {
                                "PTT sends text only"
                            },
                            icon = Icons.Filled.Subtitles,
                            isActive = isPttVoiceToTextEnabled,
                            accentColor = Color(0xFF10B981),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_screen_vtt_toggle_button"),
                            onClick = { LivePttSessionManager.togglePttVoiceToText(context) }
                        )
                        LockScreenQuickControlButton(
                            title = if (isDndEffectivelyOn) "Do Not Disturb ON" else "Do Not Disturb",
                            subtitle = if (isDndEffectivelyOn) {
                                "Incoming PTT → Text"
                            } else {
                                "Incoming PTT as text"
                            },
                            icon = Icons.Filled.DoNotDisturbOn,
                            isActive = isDndEffectivelyOn,
                            accentColor = Color(0xFFE11D48),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_screen_dnd_toggle_button"),
                            onClick = {
                                LivePttSessionManager.toggleLockScreenDnd(
                                    context = context,
                                    targetThreadId = effectivePttThreadId ?: recentDm?.threadId
                                )
                            }
                        )
                    }
                    if (isVolumeDownPttEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LockScreenQuickControlButton(
                                title = "Vol Down PTT: ON",
                                subtitle = if (isVolumeAdjustMode) {
                                    "Paused for volume"
                                } else {
                                    "Hold Vol Down to talk"
                                },
                                icon = Icons.AutoMirrored.Filled.VolumeDown,
                                isActive = !isVolumeAdjustMode,
                                accentColor = Color(0xFF38BDF8),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lock_screen_volume_down_ptt_toggle"),
                                onClick = {
                                    if (isVolumeAdjustMode) {
                                        onToggleVolumeAdjustMode()
                                    }
                                    LivePttSessionManager.toggleVolumeDownPtt(context)
                                }
                            )
                            LockScreenQuickControlButton(
                                title = if (isVolumeAdjustMode) "Volume Mode ON" else "Adjust Volume",
                                subtitle = if (isVolumeAdjustMode) {
                                    "Vol keys adjust ($phoneVolumePercent%)"
                                } else {
                                    "Unlock Vol keys ($phoneVolumePercent%)"
                                },
                                icon = Icons.Filled.Tune,
                                isActive = isVolumeAdjustMode,
                                accentColor = Color(0xFFF59E0B),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lock_screen_volume_adjust_toggle"),
                                onClick = onToggleVolumeAdjustMode
                            )
                        }
                        AnimatedVisibility(visible = isVolumeAdjustMode) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .testTag("lock_screen_volume_slider_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isLoudspeakerEnabled) "Loudspeaker Volume" else "Earpiece Volume",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "$phoneVolumePercent%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFFBBF24)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = { onStepPhoneVolume(AudioManager.ADJUST_LOWER) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("lock_screen_volume_minus_button"),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = Color.White.copy(alpha = 0.14f),
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Remove,
                                                contentDescription = "Lower phone volume",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Slider(
                                            value = phoneVolumePercent / 100f,
                                            onValueChange = { fraction ->
                                                onSetPhoneVolumePercent((fraction * 100f).toInt())
                                            },
                                            valueRange = 0f..1f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color(0xFFFBBF24),
                                                activeTrackColor = Color(0xFFF59E0B),
                                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("lock_screen_volume_slider")
                                        )
                                        FilledTonalIconButton(
                                            onClick = { onStepPhoneVolume(AudioManager.ADJUST_RAISE) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("lock_screen_volume_plus_button"),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = Color.White.copy(alpha = 0.14f),
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Raise phone volume",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LockScreenQuickControlButton(
                            title = "Volume Down Key PTT: OFF",
                            subtitle = "Off — Volume Down adjusts sound normally",
                            icon = Icons.AutoMirrored.Filled.VolumeOff,
                            isActive = false,
                            accentColor = Color(0xFF38BDF8),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lock_screen_volume_down_ptt_toggle"),
                            onClick = { LivePttSessionManager.toggleVolumeDownPtt(context) }
                        )
                    }
                    Text(
                        text = when {
                            isVolumeDownPttEnabled && isVolumeAdjustMode ->
                                "Volume Mode ON — Use Volume Up/Down keys or the slider to adjust phone volume. Tap Volume Mode again for PTT."
                            voiceReplyModeActive -> "Press or hold PTT to reply to the selected DM as voice-to-text (no live audio)."
                            isPttSilentMode -> "PTT Silent is ON — live audio is off; pressing PTT sends voice-to-text instead."
                            isPttVoiceToTextEnabled -> "Voice-to-Text is ON — pressing PTT sends a text message without transmitting audio."
                            !isVolumeDownPttEnabled -> "Hold PTT button to talk (Volume Down PTT is OFF). Beep pings peer (5 per 3 min)."
                            else -> "Hold PTT or Volume Down to talk. Tap Adjust Volume anytime to change phone volume."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp),
                        color = Color.White.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        }
    }
}

private fun formatBeepCooldown(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}

@Composable
private fun LockScreenQuickControlButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.09f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) accentColor else Color.White.copy(alpha = 0.16f)
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) accentColor.copy(alpha = 0.30f) else accentColor.copy(alpha = 0.16f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isActive) Color.White else accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LockScreenRecentDmCard(
    recentDms: List<LockScreenRecentDm>,
    recentDm: LockScreenRecentDm?,
    isSelected: Boolean,
    isPinned: Boolean,
    isReactionPickerOpen: Boolean,
    isReactingToDm: Boolean,
    newMsgThreadIds: Set<String>,
    isDictating: Boolean,
    isSendingReply: Boolean,
    liveTranscript: String,
    currentUserId: String,
    latestReactions: Map<String, String>,
    onToggleSelect: () -> Unit,
    onDoubleTapTypeReply: (LockScreenRecentDm) -> Unit,
    onLongPressReact: (LockScreenRecentDm) -> Unit,
    onSelectReactionEmoji: (String) -> Unit,
    onDismissReactionPicker: () -> Unit,
    onSelectDm: (LockScreenRecentDm) -> Unit,
    onCycleDm: (Int) -> Unit,
    onSendQuickTextReply: (String) -> Unit
) {
    val accentBlue = Color(0xFF38BDF8)
    val isHighlighted = isSelected || isReactionPickerOpen
    val borderColor = when {
        isHighlighted -> accentBlue
        recentDm != null -> Color.White.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val containerColor = when {
        isHighlighted -> Color(0xFF0A2438).copy(alpha = 0.78f)
        else -> Color.Black.copy(alpha = 0.42f)
    }
    val currentIndex = remember(recentDms, recentDm) {
        recentDms.indexOfFirst { it.threadId == recentDm?.threadId }.takeIf { it >= 0 } ?: 0
    }
    val quickReplies = remember {
        listOf("On my way", "Call you soon", "Got it 👍", "Busy right now", "Sounds good!")
    }
    val groupedReactions = remember(latestReactions) {
        latestReactions.values
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }
    val myReactionEmoji = latestReactions[currentUserId]

    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.8f),
        label = "lock_screen_dm_swipe_offset"
    )
    val latestCanSwipe by rememberUpdatedState(recentDms.size > 1)
    val latestOnCycleDm by rememberUpdatedState(onCycleDm)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (isHighlighted) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = animatedOffsetX * 0.42f }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        if (latestCanSwipe) {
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
                if (recentDm != null) {
                    Modifier.combinedClickable(
                        onClick = onToggleSelect,
                        onDoubleClick = { onDoubleTapTypeReply(recentDm) },
                        onLongClick = { onLongPressReact(recentDm) }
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
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        tint = if (isHighlighted) accentBlue else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            isReactionPickerOpen -> "REACT TO MESSAGE"
                            isSelected -> "QUICK DM REPLY · PINNED"
                            isPinned -> "RECENT DM · PINNED"
                            recentDms.size > 1 -> "SWIPE ↔ RECENT DMS"
                            else -> "RECENT DMS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isHighlighted) accentBlue else Color.White.copy(alpha = 0.78f),
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (recentDms.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            onClick = { onCycleDm(-1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("lock_screen_dm_prev_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronLeft,
                                    contentDescription = "Previous DM",
                                    tint = Color.White,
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
                                                hasUnreadDot -> Color(0xFF34D399)
                                                else -> Color.White.copy(alpha = 0.32f)
                                            }
                                        )
                                )
                            }
                        }
                        Surface(
                            onClick = { onCycleDm(1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("lock_screen_dm_next_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Next DM",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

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
                        val chipTier = dmItem.senderTierEnum()
                        val chipLabel = dmItem.threadTitle.ifBlank { dmItem.senderName }.take(18)
                        Surface(
                            onClick = { onSelectDm(dmItem) },
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                chipSelected -> accentBlue.copy(alpha = 0.28f)
                                chipHasNewMsg -> Color(0xFF10B981).copy(alpha = 0.20f)
                                else -> Color.White.copy(alpha = 0.10f)
                            },
                            border = BorderStroke(
                                width = if (chipSelected || chipHasNewMsg) 1.5.dp else 1.dp,
                                color = when {
                                    chipSelected -> accentBlue
                                    chipHasNewMsg -> Color(0xFF34D399)
                                    else -> Color.White.copy(alpha = 0.16f)
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 30.dp)
                                .testTag("lock_screen_dm_chip_${dmItem.threadId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                if (chipHasNewMsg) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF34D399))
                                    )
                                }
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (chipSelected || chipHasNewMsg) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = when {
                                        chipTier.isStaff() -> usernameColor(chipTier, userId = dmItem.peerUserId)
                                        chipSelected || chipHasNewMsg -> Color.White
                                        else -> Color.White.copy(alpha = 0.80f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (chipTier.isStaff()) {
                                    StaffTierBadge(tier = chipTier)
                                }
                            }
                        }
                    }
                }
            }

            if (recentDm == null) {
                Text(
                    text = "No recent DM yet. Incoming DMs appear here so you can toggle & reply quickly.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val recentTier = recentDm.senderTierEnum()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (recentDm.isGroup && recentDm.threadTitle.isNotBlank() && recentDm.threadTitle != recentDm.senderName) {
                                "${recentDm.senderName} • ${recentDm.threadTitle}"
                            } else {
                                recentDm.threadTitle.ifBlank { recentDm.senderName }
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (recentTier.isStaff()) {
                                usernameColor(recentTier, userId = recentDm.peerUserId)
                            } else {
                                Color.White
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (recentTier.isStaff()) {
                            StaffTierBadge(tier = recentTier)
                        }
                    }
                    if (recentDm.timestampMillis > 0L) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("lock_screen_recent_dm_timestamp")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = "Sent time",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = formatLockScreenTime(recentDm.timestampMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            recentDm.voxOfficial -> Color(0xFFF59E0B).copy(alpha = 0.24f)
                            isSelected -> accentBlue.copy(alpha = 0.25f)
                            else -> Color.White.copy(alpha = 0.12f)
                        }
                    ) {
                        Text(
                            text = when {
                                recentDm.voxOfficial -> "Official • Read-only"
                                isSelected -> "Selected ✓"
                                else -> "Tap to reply"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                recentDm.voxOfficial -> Color(0xFFFBBF24)
                                isSelected -> accentBlue
                                else -> Color.White.copy(alpha = 0.88f)
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                val messageScrollState = rememberScrollState()
                LaunchedEffect(recentDm.threadId, recentDm.messageText) {
                    messageScrollState.scrollTo(0)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isReactionPickerOpen) Color(0xFF0F172A).copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isReactionPickerOpen) accentBlue.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (isReactionPickerOpen) {
                                Modifier.testTag("lock_screen_reaction_picker")
                            } else {
                                Modifier
                                    .combinedClickable(
                                        onClick = onToggleSelect,
                                        onDoubleClick = { onDoubleTapTypeReply(recentDm) },
                                        onLongClick = { onLongPressReact(recentDm) }
                                    )
                                    .testTag("lock_screen_recent_dm_message_box")
                            }
                        )
                ) {
                    if (isReactionPickerOpen) {
                        // Inline reaction picker inside the exact same 54.dp message slot — zero height shift!
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DirectMessage.QUICK_REACTIONS.forEachIndexed { idx, emoji ->
                                val selectedEmoji = myReactionEmoji == emoji
                                Surface(
                                    onClick = { onSelectReactionEmoji(emoji) },
                                    enabled = !isReactingToDm,
                                    shape = CircleShape,
                                    color = if (selectedEmoji) {
                                        Color(0xFF0EA5E9).copy(alpha = 0.38f)
                                    } else {
                                        Color.White.copy(alpha = 0.10f)
                                    },
                                    border = BorderStroke(
                                        width = if (selectedEmoji) 2.dp else 1.dp,
                                        color = if (selectedEmoji) accentBlue else Color.White.copy(alpha = 0.18f)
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
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp, max = 96.dp)
                                .verticalScroll(messageScrollState)
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = recentDm.messageText,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                                color = Color.White.copy(alpha = 0.96f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lock_screen_recent_dm_message_text")
                            )
                        }
                    }
                }

                // Single permanent fixed-height footer slot (always 32.dp) so clicking or long-pressing
                // the Recent DM box swaps the hint/reactions row with Quick Replies, Live Transcript,
                // or Reaction Picker status in-place with ZERO card height change — the PTT button below
                // never shifts or clips.
                val showLiveDictationBar = isDictating || (isSendingReply && liveTranscript.isNotBlank())
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    when {
                        isReactionPickerOpen -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tap an emoji to react to ${recentDm.threadTitle.ifBlank { recentDm.senderName }}",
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
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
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
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Close",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        showLiveDictationBar && !recentDm.voxOfficial -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF6366F1).copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.6f)),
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
                                        tint = Color(0xFFA5B4FC),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = liveTranscript.ifBlank { "Listening… speak your message now" },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontStyle = if (liveTranscript.isBlank()) FontStyle.Italic else FontStyle.Normal,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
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
                                        color = Color(0xFF10B981).copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.55f)),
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
                                                color = Color(0xFFD1FAE5)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (groupedReactions.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.testTag("lock_screen_recent_dm_reactions_row")
                                    ) {
                                        groupedReactions.forEach { (emoji, count) ->
                                            val isMine = myReactionEmoji == emoji
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isMine) accentBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f),
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (isMine) accentBlue else Color.White.copy(alpha = 0.16f)
                                                ),
                                                onClick = { onLongPressReact(recentDm) }
                                            ) {
                                                Text(
                                                    text = if (count > 1) "$emoji $count" else emoji,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = if (recentDm.voxOfficial) {
                                            "Long press message to react"
                                        } else {
                                            "Tap for quick replies · Double tap to type · Long press to react"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White.copy(alpha = 0.56f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                if (messageScrollState.maxValue > 0 && messageScrollState.value < messageScrollState.maxValue) {
                                    Text(
                                        text = "Scroll ↓",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = accentBlue.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(start = 6.dp)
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
private suspend fun AwaitPointerEventScope.awaitPttPointerRelease(pointerId: PointerId) {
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
