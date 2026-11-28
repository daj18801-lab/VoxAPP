package com.example.media

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DirectThread
import com.example.data.StaffTier
import com.example.notifications.DirectMessageNotificationHelper
import com.example.notifications.DirectMessageNotificationPrefs
import com.example.notifications.LockScreenRecentDm
import com.example.ui.theme.VoxStageTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
    private var dictationLastEndedCleanly = true
    private var dictationRetriedBusy = false
    private var volumeDownDictationPressedAtMs = 0L
    private var volumeDownDictationStoppedOnDown = false

    private var isPreviewLaunch by mutableStateOf(false)
    private var showRecentDm by mutableStateOf(true)
    private var recentDms by mutableStateOf<List<LockScreenRecentDm>>(emptyList())
    private var selectedDmThreadId by mutableStateOf<String?>(null)
    private var isDmReplySelected by mutableStateOf(false)
    private var isDictating by mutableStateOf(false)
    private var isSendingReply by mutableStateOf(false)
    private var liveTranscript by mutableStateOf("")
    private var replyFeedbackMessage by mutableStateOf<String?>(null)
    private var replyFeedbackIsError by mutableStateOf(false)

    private fun resolveActiveDm(fallback: LockScreenRecentDm?): LockScreenRecentDm? {
        val list = recentDms
        if (list.isNotEmpty()) {
            return list.firstOrNull { it.threadId == selectedDmThreadId } ?: list.first()
        }
        return fallback
    }

    private fun selectDmForQuickReply(dm: LockScreenRecentDm) {
        if (isDictating) cancelDictation()
        selectedDmThreadId = dm.threadId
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        enableEdgeToEdge()

        isPreviewLaunch = intent?.getBooleanExtra(EXTRA_PREVIEW_MODE, false) == true
        showRecentDm = DirectMessageNotificationPrefs.isLockScreenRecentDmEnabled(this)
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

        setContent {
            VoxStageTheme(darkTheme = true) {
                LockScreenPttContent(
                    isPreviewLaunch = isPreviewLaunch,
                    showRecentDm = showRecentDm,
                    recentDms = recentDms,
                    selectedDmThreadId = selectedDmThreadId,
                    isDmReplySelected = isDmReplySelected,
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
                            isDmReplySelected = false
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
                            selectedDmThreadId = dm.threadId
                            LivePttSessionManager.triggerPttHaptic(this)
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
                    onClose = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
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
        showRecentDm = DirectMessageNotificationPrefs.isLockScreenRecentDmEnabled(this)
        DirectMessageNotificationHelper.ensureRecentDmLoaded(this)
        refreshRecentDmFromFirestoreIfNeeded()
        LivePttSessionManager.syncAudioPrefs(this)
        warmUpSpeechRecognizers()
    }

    private fun refreshRecentDmFromFirestoreIfNeeded() {
        val appContext = applicationContext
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

                val latestIncoming = eligibleThreads.firstOrNull { thread ->
                    thread.lastMessageSenderId.isNotBlank() &&
                        thread.lastMessageSenderId != uid &&
                        thread.lastMessageText.isNotBlank()
                }
                if (latestIncoming != null) {
                    DirectMessageNotificationHelper.updateRecentDmFromThread(
                        context = appContext,
                        thread = latestIncoming,
                        currentUserId = uid
                    )
                }

                val mappedDms = eligibleThreads
                    .take(10)
                    .map { thread ->
                        val ts = thread.updatedAt?.toDate()?.time ?: 0L
                        val rawLast = thread.lastMessageText.trim()
                        val formattedPreview = when {
                            rawLast.isBlank() -> "Tap to send a quick reply"
                            thread.lastMessageSenderId == uid -> "You: $rawLast"
                            else -> rawLast
                        }
                        val contactTitle = when {
                            thread.voxOfficial -> "VOX"
                            thread.isGroup -> thread.displayTitle(uid).ifBlank { "Group DM" }
                            else -> thread.otherName(uid).ifBlank { "Private Message" }
                        }
                        val displaySender = when {
                            thread.voxOfficial -> "VOX"
                            thread.isGroup && thread.lastMessageSenderId.isNotBlank() && thread.lastMessageSenderId != uid ->
                                thread.participantNamesById[thread.lastMessageSenderId].orEmpty().ifBlank { contactTitle }
                            else -> contactTitle
                        }
                        LockScreenRecentDm(
                            threadId = thread.id,
                            senderId = thread.lastMessageSenderId,
                            senderName = displaySender,
                            threadTitle = contactTitle,
                            messageText = formattedPreview.take(300),
                            timestampMillis = ts,
                            isGroup = thread.isGroup,
                            voxOfficial = thread.voxOfficial
                        )
                    }

                if (mappedDms.isNotEmpty()) {
                    launch(Dispatchers.Main.immediate) {
                        recentDms = mappedDms
                        val currentId = selectedDmThreadId
                        if (currentId == null || mappedDms.none { it.threadId == currentId }) {
                            selectedDmThreadId = mappedDms.firstOrNull { !it.voxOfficial }?.threadId
                                ?: mappedDms.first().threadId
                        }
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
            DirectMessageNotificationPrefs.isVolumeDownPttEnabled(this)
        ) {
            val activeDm = resolveActiveDm(DirectMessageNotificationHelper.recentDmForLockScreen.value)
            val useVoiceToTextMode = showRecentDm && isDmReplySelected && activeDm != null && !activeDm.voxOfficial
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
        // Release transmission and dictation safely if user leaves the lock-screen overlay
        if (LivePttSessionManager.isTransmitting.value) {
            LivePttSessionManager.setTransmitting(this, false)
        }
        cancelDictation()
    }

    override fun onDestroy() {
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

                val quotedSnippet = targetDm.messageText
                    .takeUnless {
                        it.startsWith("You:") || it.equals("Tap to send a quick reply", ignoreCase = true)
                    }
                    .orEmpty()
                    .replace("\n", " ")
                    .trim()
                    .let { if (it.length > 80) "${it.take(80)}…" else it }
                val formattedReplyText = when {
                    isQuickText -> cleanText.take(500)
                    quotedSnippet.isNotBlank() -> "↩️ Re: \"$quotedSnippet\"\n🎙️ $cleanText".take(500)
                    else -> "🎙️ $cleanText".take(500)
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
                val unreadRecipients = thread.participantIds.filter { it != uid }
                val batch = db.batch()
                batch.set(msgRef, msgPayload)
                batch.update(
                    threadRef,
                    mapOf(
                        "lastMessageText" to formattedReplyText.take(300),
                        "lastMessageSenderId" to uid,
                        "unreadByUserIds" to unreadRecipients,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                DirectMessageNotificationHelper.cancelThreadNotification(appContext, targetDm.threadId)
            }

            launch(Dispatchers.Main.immediate) {
                isSendingReply = false
                outcome.onSuccess {
                    LivePttSessionManager.triggerPttHaptic(this@LockScreenPttActivity)
                    replyFeedbackIsError = false
                    replyFeedbackMessage = "Sent to $targetLabel: \"$cleanText\""
                    liveTranscript = ""
                    val nowMs = System.currentTimeMillis()
                    recentDms = recentDms.map { item ->
                        if (item.threadId == targetDm.threadId) {
                            item.copy(messageText = "You: $cleanText", timestampMillis = nowMs)
                        } else {
                            item
                        }
                    }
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

        fun createPreviewIntent(context: Context): Intent =
            Intent(context, LockScreenPttActivity::class.java).apply {
                putExtra(EXTRA_PREVIEW_MODE, true)
            }
    }
}

@Composable
private fun LockScreenPttContent(
    isPreviewLaunch: Boolean,
    showRecentDm: Boolean,
    recentDms: List<LockScreenRecentDm>,
    selectedDmThreadId: String?,
    isDmReplySelected: Boolean,
    isDictating: Boolean,
    isSendingReply: Boolean,
    liveTranscript: String,
    replyFeedbackMessage: String?,
    replyFeedbackIsError: Boolean,
    onToggleShowRecentDm: () -> Unit,
    onToggleSelectRecentDm: (LockScreenRecentDm?) -> Unit,
    onSelectDmThread: (LockScreenRecentDm) -> Unit,
    onCycleDm: (Int) -> Unit,
    onSendQuickTextReply: (LockScreenRecentDm, String) -> Unit,
    onStartVoiceToTextReply: (LockScreenRecentDm) -> Unit,
    onStopVoiceToTextReply: (keepListeningIfNotReady: Boolean) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activeThreadId by LivePttSessionManager.activeThreadId.collectAsStateWithLifecycle()
    val peerName by LivePttSessionManager.activePeerName.collectAsStateWithLifecycle()
    val isConnected by LivePttSessionManager.isConnected.collectAsStateWithLifecycle()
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

    val effectiveDmList = remember(recentDms, cachedRecentDm) {
        if (recentDms.isNotEmpty()) {
            recentDms
        } else {
            listOfNotNull(cachedRecentDm)
        }
    }
    val recentDm = remember(effectiveDmList, selectedDmThreadId) {
        effectiveDmList.firstOrNull { it.threadId == selectedDmThreadId }
            ?: effectiveDmList.firstOrNull()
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

    LaunchedEffect(activeThreadId, effectivePttThreadId, isPreviewLaunch, isDmReplySelected) {
        if (effectivePttThreadId.isNullOrBlank() && !isPreviewLaunch && !isDmReplySelected) {
            onClose()
        }
    }

    val voiceReplyModeActive = showRecentDm && isDmReplySelected && recentDm != null && recentDm?.voxOfficial != true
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060B18),
                        Color(0xFF0B162C),
                        Color(0xFF050A14)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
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
                color = Color.White.copy(alpha = 0.10f)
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
                            Color(0xFF0EA5E9).copy(alpha = 0.22f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                        contentColor = if (showRecentDm) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.72f)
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
                        containerColor = Color.White.copy(alpha = 0.12f),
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

        Spacer(Modifier.height(4.dp))

        // Recent DM Preview, Multi-DM Switcher & Voice-to-Text Reply Selector Area
        if (showRecentDm) {
            LockScreenRecentDmCard(
                recentDms = effectiveDmList,
                recentDm = recentDm,
                isSelected = isDmReplySelected && recentDm != null,
                isDictating = isDictating,
                isSendingReply = isSendingReply,
                liveTranscript = liveTranscript,
                onToggleSelect = { onToggleSelectRecentDm(recentDm) },
                onSelectDm = onSelectDmThread,
                onCycleDm = onCycleDm,
                onSendQuickTextReply = { quickText ->
                    recentDm?.let { onSendQuickTextReply(it, quickText) }
                }
            )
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

        Spacer(Modifier.height(6.dp))

        // Active Channel / Reply Target Header
        Text(
            text = if (voiceReplyModeActive && recentDm != null) {
                "Reply to ${recentDm.threadTitle.ifBlank { recentDm.senderName }}"
            } else {
                effectivePeerName.ifBlank { "Private Walkie Channel" }
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))

        val statusText = when {
            voiceReplyModeActive && isSendingReply -> "SENDING VOICE-TO-TEXT REPLY…"
            voiceReplyModeActive && isDictating -> "LISTENING • Release or tap PTT to send"
            voiceReplyModeActive -> "VOICE-TO-TEXT REPLY • Press or hold PTT"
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
                voiceReplyModeActive && isDictating -> Color(0xFF6366F1).copy(alpha = 0.30f)
                voiceReplyModeActive -> Color(0xFF0EA5E9).copy(alpha = 0.24f)
                isTransmitting -> liveColor.copy(alpha = 0.25f)
                isDndEffectivelyOn -> Color(0xFFE11D48).copy(alpha = 0.28f)
                !remoteSpeakingName.isNullOrBlank() -> Color(0xFF0EA5E9).copy(alpha = 0.25f)
                else -> Color.White.copy(alpha = 0.10f)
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

        Spacer(Modifier.height(6.dp))

        val latestVoiceReplyMode by rememberUpdatedState(voiceReplyModeActive)
        val latestRecentDm by rememberUpdatedState(recentDm)
        val latestIsDictating by rememberUpdatedState(isDictating)
        val latestIsLocalVttOnly by rememberUpdatedState(isLocalPttVttOnlyMode)
        val latestIsTransmitting by rememberUpdatedState(isTransmitting)
        val latestPttThreadId by rememberUpdatedState(effectivePttThreadId)
        val latestPeerName by rememberUpdatedState(effectivePeerName)

        // Compact Lock-Screen Hold-to-Talk / Voice-to-Text Reply Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(112.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(106.dp)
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
                    .size(98.dp)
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
                                // Recent DM Tap-to-Reply mode: voice-to-text reply to THAT message (never transmits PTT audio).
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
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.height(2.dp))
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
                            fontSize = 10.sp,
                            lineHeight = 11.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.4.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 6.dp)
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

        // Lock-Screen Quick Controls: Beep, Speaker Toggle, PTT Silent Mode, Silence Beep, Voice-to-Text, DND
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                    onClick = { LivePttSessionManager.toggleLockScreenDnd(context) }
                )
            }
            LockScreenQuickControlButton(
                title = if (isVolumeDownPttEnabled) "Volume Down Key PTT: ON" else "Volume Down Key PTT: OFF",
                subtitle = if (isVolumeDownPttEnabled) {
                    "Hold Volume Down to talk • Tap to turn off"
                } else {
                    "Off — Volume Down adjusts sound normally"
                },
                icon = if (isVolumeDownPttEnabled) {
                    Icons.AutoMirrored.Filled.VolumeDown
                } else {
                    Icons.AutoMirrored.Filled.VolumeOff
                },
                isActive = isVolumeDownPttEnabled,
                accentColor = Color(0xFF38BDF8),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lock_screen_volume_down_ptt_toggle"),
                onClick = { LivePttSessionManager.toggleVolumeDownPtt(context) }
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                voiceReplyModeActive -> "Press or hold PTT to reply to the selected DM as voice-to-text (no live audio)."
                isPttSilentMode -> "PTT Silent is ON — live audio is off; pressing PTT sends voice-to-text instead."
                isPttVoiceToTextEnabled -> "Voice-to-Text is ON — pressing PTT sends a text message without transmitting audio."
                !isVolumeDownPttEnabled -> "Hold PTT button to talk (Volume Down PTT is OFF). Beep pings peer (5 per 3 min)."
                else -> "Hold PTT or Volume Down to talk. Beep pings & vibrates peer (5 per 3 min)."
            },
            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp),
            color = Color.White.copy(alpha = 0.68f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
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

@Composable
private fun LockScreenRecentDmCard(
    recentDms: List<LockScreenRecentDm>,
    recentDm: LockScreenRecentDm?,
    isSelected: Boolean,
    isDictating: Boolean,
    isSendingReply: Boolean,
    liveTranscript: String,
    onToggleSelect: () -> Unit,
    onSelectDm: (LockScreenRecentDm) -> Unit,
    onCycleDm: (Int) -> Unit,
    onSendQuickTextReply: (String) -> Unit
) {
    val accentBlue = Color(0xFF38BDF8)
    val borderColor = when {
        isSelected -> accentBlue
        recentDm != null -> Color.White.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val containerColor = when {
        isSelected -> Color(0xFF0EA5E9).copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val currentIndex = remember(recentDms, recentDm) {
        recentDms.indexOfFirst { it.threadId == recentDm?.threadId }.takeIf { it >= 0 } ?: 0
    }
    val quickReplies = remember {
        listOf("On my way", "Call you soon", "Got it 👍", "Busy right now", "Sounds good!")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (recentDm != null) {
                    Modifier.clickable(onClick = onToggleSelect)
                } else {
                    Modifier
                }
            )
            .testTag("lock_screen_recent_dm_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        tint = if (isSelected) accentBlue else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isSelected) "QUICK DM REPLY ACTIVE" else "RECENT DMS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) accentBlue else Color.White.copy(alpha = 0.78f),
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (recentDms.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = { onCycleDm(-1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(32.dp)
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
                        Text(
                            text = "${currentIndex + 1}/${recentDms.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Surface(
                            onClick = { onCycleDm(1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(32.dp)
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
                } else if (recentDm != null && recentDm.timestampMillis > 0L) {
                    Text(
                        text = formatLockScreenTime(recentDm.timestampMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.62f)
                    )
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
                        val chipLabel = dmItem.threadTitle.ifBlank { dmItem.senderName }.take(18)
                        Surface(
                            onClick = { onSelectDm(dmItem) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (chipSelected) accentBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(
                                width = if (chipSelected) 1.5.dp else 1.dp,
                                color = if (chipSelected) accentBlue else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 30.dp)
                                .testTag("lock_screen_dm_chip_${dmItem.threadId}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (chipSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (chipSelected) Color.White else Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (recentDm.isGroup && recentDm.threadTitle.isNotBlank() && recentDm.threadTitle != recentDm.senderName) {
                            "${recentDm.senderName} • ${recentDm.threadTitle}"
                        } else {
                            recentDm.threadTitle.ifBlank { recentDm.senderName }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (recentDm.timestampMillis > 0L && recentDms.size > 1) {
                        Text(
                            text = formatLockScreenTime(recentDm.timestampMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.58f)
                        )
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

                Text(
                    text = recentDm.messageText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = if (isSelected) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Fixed-height slot when DM is selected: swaps Quick Reply Pills <-> Live Transcript
                // in-place without changing card height, so the PTT button below NEVER moves.
                if (isSelected && !recentDm.voxOfficial) {
                    val showLiveDictationBar = isDictating || (isSendingReply && liveTranscript.isNotBlank())
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (showLiveDictationBar) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF6366F1).copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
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
                        } else {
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
                                            .height(30.dp)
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
    val diffMs = System.currentTimeMillis() - timestampMillis
    return when {
        diffMs < 60_000L -> "Just now"
        diffMs < 60 * 60_000L -> "${diffMs / 60_000L}m ago"
        else -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestampMillis))
    }
}

private fun parseHexOrFallback(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrElse { fallback }
}
